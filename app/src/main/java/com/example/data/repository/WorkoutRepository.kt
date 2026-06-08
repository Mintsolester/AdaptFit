package com.example.data.repository

import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GeminiApiClient
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.db.ActiveWorkoutPlanEntity
import com.example.data.db.UserProfileEntity
import com.example.data.db.WorkoutDao
import com.example.data.db.WorkoutLogEntity
import com.example.data.model.DailyWorkoutPlan
import com.example.data.model.ExercisePlan
import com.example.data.model.SimpleExercise
import com.example.data.model.UserAssessment
import com.example.data.model.WarmupCooldown
import com.example.data.model.WeeklyWorkoutPlan
import com.example.data.model.PerformanceFeedback
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WorkoutRepository(private val workoutDao: WorkoutDao) {

    private val moshi = Moshi.Builder().build()
    private val planAdapter = moshi.adapter(WeeklyWorkoutPlan::class.java)

    val userProfile: Flow<UserProfileEntity?> = workoutDao.getUserProfileFlow()
    val activeWorkoutPlan: Flow<ActiveWorkoutPlanEntity?> = workoutDao.getActiveWorkoutPlanFlow()
    val workoutLogs: Flow<List<WorkoutLogEntity>> = workoutDao.getAllWorkoutLogsFlow()

    suspend fun saveUserProfile(assessment: UserAssessment) = withContext(Dispatchers.IO) {
        workoutDao.insertUserProfile(UserProfileEntity(assessment = assessment))
    }

    suspend fun saveWorkoutPlan(plan: WeeklyWorkoutPlan) = withContext(Dispatchers.IO) {
        workoutDao.insertActiveWorkoutPlan(ActiveWorkoutPlanEntity(weeklyPlan = plan))
    }

    suspend fun clearWorkoutPlan() = withContext(Dispatchers.IO) {
        workoutDao.deleteActiveWorkoutPlan()
    }

    suspend fun logWorkoutCompletion(
        dayName: String,
        workoutName: String,
        feedback: List<PerformanceFeedback>,
        notes: String
    ) = withContext(Dispatchers.IO) {
        workoutDao.insertWorkoutLog(
            WorkoutLogEntity(
                dayName = dayName,
                workoutName = workoutName,
                feedback = feedback,
                notes = notes
            )
        )
    }

    suspend fun clearAllLogs() = withContext(Dispatchers.IO) {
        workoutDao.clearWorkoutLogs()
    }

    /**
     * Call prompt generate content on Gemini API for creating a initial workout plan.
     */
    suspend fun generateWeeklyWorkoutPlan(assessment: UserAssessment): Result<WeeklyWorkoutPlan> = withContext(Dispatchers.IO) {
        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // API Key not configured or placeholder - activate robust offline planner
            return@withContext Result.success(generateOfflinePlan(assessment))
        }

        val prompt = """
            Generate a personalized 7-day weekly fitness workout plan formatted STRICTLY as a JSON object matching the exact model classes.
            User Profile:
            - Fitness Level: ${assessment.fitnessLevel}
            - Goals: ${assessment.goals.joinToString()}
            - Injuries / Muscle Stiffness / Limitations: ${assessment.injuries.joinToString()}
            - Available Equipment: ${assessment.availableEquipment.joinToString()}
            - Preferred Workout Time per Session: ${assessment.preferredWorkoutTimeMins} minutes
            - Location Environment: ${assessment.environment}
            
            IMPORTANT SAFETY CONSTRAINTS:
            - If user lists any injuries (e.g. Knee Pain), AUTOMATICALLY filter out exercises that put excessive strain on those areas (such as high-impact jumping, deep loaded squats for knees, heavy overhead presses for shoulder pain).
            - Respect available equipment. Do NOT prescribe exercises requiring full gym barbells if user chose "Bodyweight Only" or "Dumbbells".
            - Customize workout duration to fit the preferred ${assessment.preferredWorkoutTimeMins}-minute window.
            - Ensure there are 3-5 structured workout days (e.g., Monday, Wednesday, Friday) and rest/active recovery days for remaining days.

            The returned JSON object MUST match this representation, with NO surrounding markdown or backticks (e.g., do not wrap in ```json ... ```):
            {
              "weeklyPlanName": "Plan Name Here",
              "focusDescription": "Cohesive summary of the focus and customization applied based on goals, injuries, and environment.",
              "days": [
                {
                  "dayName": "Monday",
                  "focus": "Full Body Day",
                  "warmup": {
                    "durationMins": 5,
                    "description": "Dynamic stretching sequence prepped for equipment",
                    "exercises": [
                      {"name": "Arm Circles", "durationOrReps": "1 min", "description": "Medium speed shoulder rolls"}
                    ]
                  },
                  "exercises": [
                    {
                      "name": "Bodyweight Squat",
                      "sets": 3,
                      "reps": "12 reps",
                      "restSec": 60,
                      "description": "Squat down with heels flat while keeping chest open.",
                      "muscleGroup": "Lower Body",
                      "equipmentRequired": "Bodyweight",
                      "videoSearchKeywords": "bodyweight squat form"
                    }
                  ],
                  "cooldown": {
                    "durationMins": 5,
                    "description": "Static recovery stretching",
                    "exercises": [
                      {"name": "Hamstring Stretch", "durationOrReps": "2 mins", "description": "Hold seated toe reach"}
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.4f
            ),
            systemInstruction = Content(parts = listOf(Part(text = "You are an elite, certified human personal fitness trainer. Your advice is medically safe, scientifically backed, incredibly encouraging, and tailored perfectly to client feedback. You always return standard JSON as requested.")))
        )

        try {
            val response = GeminiApiClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("No content candidates returned from Gemini.")
            
            val cleanJson = cleanMarkdownJson(jsonText)
            val plan = planAdapter.fromJson(cleanJson)
                ?: throw Exception("Failed to parse Gemini JSON payload to WeeklyWorkoutPlan.")
            
            Result.success(plan)
        } catch (e: Exception) {
            android.util.Log.e("WorkoutRepository", "Gemini API failed: ${e.message}", e)
            // Graceful fallback to offline generation block
            Result.success(generateOfflinePlan(assessment))
        }
    }

    /**
     * Ask Gemini API to refine and adapt the active plan based onlogged activity performance/feedback.
     */
    suspend fun adaptWorkoutPlan(
        currentPlan: WeeklyWorkoutPlan,
        assessment: UserAssessment,
        feedbackLogs: List<WorkoutLogEntity>
    ): Result<WeeklyWorkoutPlan> = withContext(Dispatchers.IO) {
        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || feedbackLogs.isEmpty()) {
            // Local simple adaptive scaling
            return@withContext Result.success(locallyAdaptPlan(currentPlan, feedbackLogs))
        }

        val currentPlanJson = planAdapter.toJson(currentPlan)
        val logsSummary = feedbackLogs.take(5).joinToString("\n") { log ->
            "Day: ${log.dayName}, Workout: ${log.workoutName}, Feedback: " + log.feedback.joinToString("; ") { f ->
                "Exercise: ${f.exerciseName}, Difficulty (1-5): ${f.difficultyRating}, Reps: ${f.repsCompleted}, Notes: ${f.comments}"
            }
        }

        val prompt = """
            Take the user's current 7-day WeeklyWorkoutPlan and adjust workouts intelligently based on performance logs, goals, and limitations.

            User Profile:
            - Fitness Level: ${assessment.fitnessLevel}
            - Goals: ${assessment.goals.joinToString()}
            - Injuries: ${assessment.injuries.joinToString()}
            
            Recent Workout Feedback Logs:
            $logsSummary

            ADAPTATION GOALS:
            1. If difficulty was rated high (4 or 5) for an exercise, reduce sets, reps, or swap for a gentler alternative.
            2. If difficulty was rated low (1 or 2), progress the user (increase sets, reps, load, or utilize advanced variations).
            3. If user mentions knee/shoulder/back discomfort in their feedback comments, immediately remove/swap any exercises triggering pain.
            4. Add encouragement or tips indicating how the plan adapted in the "focusDescription" field of the plan.

            Current Weekly JSON Plan to modify:
            $currentPlanJson

            Return the modified plan formatted strictly as JSON matching identical scheme. No outer markdown or backticks.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.5f
            ),
            systemInstruction = Content(parts = listOf(Part(text = "You are an elite, certified human personal fitness trainer. Adapt the training programs logically using safe progressive overload principles.")))
        )

        try {
            val response = GeminiApiClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("No adaptation text answers from Gemini.")
            
            val cleanJson = cleanMarkdownJson(jsonText)
            val adaptedPlan = planAdapter.fromJson(cleanJson)
                ?: throw Exception("Could not parse adapted Gemini JSON.")
            
            Result.success(adaptedPlan)
        } catch (e: Exception) {
            android.util.Log.e("WorkoutRepository", "Gemini Adapt API failed: ${e.message}", e)
            Result.success(locallyAdaptPlan(currentPlan, feedbackLogs))
        }
    }

    private fun cleanMarkdownJson(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```json")) {
            clean = clean.substringAfter("```json").substringBeforeLast("```")
        } else if (clean.startsWith("```")) {
            clean = clean.substringAfter("```").substringBeforeLast("```")
        }
        return clean.trim()
    }

    /**
     * Clean, robust programmatical weekly planner when offline or without keys.
     */
    private fun generateOfflinePlan(assessment: UserAssessment): WeeklyWorkoutPlan {
        val level = assessment.fitnessLevel
        val env = assessment.environment
        val duration = assessment.preferredWorkoutTimeMins
        val equip = assessment.availableEquipment
        val isHomeOrSmall = env == "Home" || env == "Small Space"
        
        val isNoEquipment = equip.contains("Bodyweight Only") || equip.isEmpty()
        val hasDumbbells = equip.contains("Dumbbells")
        val hasBands = equip.contains("Resistance Bands")

        // Define a simple list of exercise sets depending on constraints
        val lowerBodyExercise = when {
            assessment.injuries.any { it.contains("knee", ignoreCase = true) } -> {
                ExercisePlan("Glute Bridges", 3, "15 reps", 45, "Lie on your back, knees bent, lift hips high. Knee-safe glute activation.", "Glutes", "Bodyweight", "glute bridge")
            }
            hasDumbbells -> {
                ExercisePlan("Dumbbell Goblet Squats", 3, "10 reps", 60, "Hold dumbbell vertically at chest level. Knee tracking out, deep squat.", "Quads", "Dumbbells", "goblet squat")
            }
            hasBands -> {
                ExercisePlan("Banded Squats", 3, "12 reps", 60, "Place resistance band above knees and perform controlled squats.", "Quads & Glutes", "Resistance Bands", "resitance band squat")
            }
            else -> {
                ExercisePlan("Tempo Bodyweight Squats", 3, "15 reps", 45, "Lower slowly for 3 secs, pause, explode up. Gentle on joints.", "Quads", "Bodyweight", "bodyweight squat")
            }
        }

        val upperBodyPush = when {
            assessment.injuries.any { it.contains("shoulder", ignoreCase = true) } -> {
                ExercisePlan("Floor Press", 3, "12 reps", 60, "Lie flat on floor, push dumbbells upwards. Shoulder safe, removes bottom range stretch.", "Chest", "Dumbbells", "dumbbell floor press")
            }
            isNoEquipment -> {
                if (level == "Beginner") {
                    ExercisePlan("Incline Push-Ups", 3, "10 reps", 45, "Hand on wall/table elevation. Press body weight smoothly.", "Chest & Triceps", "Bodyweight", "incline push-ups")
                } else {
                    ExercisePlan("Push-Ups", 3, "12 reps", 60, "Standard floor press. Solid plank line throughout.", "Chest & Triceps", "Bodyweight", "pushups form")
                }
            }
            hasDumbbells -> {
                ExercisePlan("Dumbbell Shoulder Press", 3, "10 reps", 60, "Sit straight on a chair, press dumbbell upwards vertically.", "Shoulders & Triceps", "Dumbbells", "dumbbell shoulder press")
            }
            else -> {
                ExercisePlan("Banded Chest Pulls", 3, "15 reps", 45, "Pull resistance band outward to chest level.", "Chest & Shoulders", "Resistance Bands", "banded chest press")
            }
        }

        val upperBodyPull = when {
            hasDumbbells -> {
                ExercisePlan("Dumbbell Single-Arm Row", 3, "10 reps", 60, "Hinge at hips, pull dumbbell towards hip joint.", "Back & Biceps", "Dumbbells", "dumbbell row")
            }
            hasBands -> {
                ExercisePlan("Banded Row", 3, "15 reps", 45, "Loop band around feet, pull handles towards ribcage.", "Back", "Resistance Bands", "resistance band row")
            }
            else -> {
                ExercisePlan("Bodyweight Superman Holds", 3, "12 reps", 45, "Lie on stomach, squeeze lower back and raise arms & chest up.", "Lower Back & Glutes", "Bodyweight", "superman hold")
            }
        }

        val coreExercise = when {
            assessment.injuries.any { it.contains("back", ignoreCase = true) } -> {
                ExercisePlan("Plank Hold", 3, "30 secs", 30, "Hold structured forearm plank. Squeeze core and glutes. Low back friendly.", "Core", "Bodyweight", "forearm plank")
            }
            else -> {
                ExercisePlan("Bicycle Crunches", 3, "15 reps", 45, "Alternate elbow to opposite knee touching core area.", "Abs & Obliques", "Bodyweight", "bicycle crunch")
            }
        }

        val activeRecoveryExercises = listOf(
            SimpleExercise("Hip Openers", "2 mins", "Slow outward leg rotation rotations from standing position."),
            SimpleExercise("Spinal Twists", "2 mins", "Gently rotate torso side to side.")
        )

        val days = listOf(
            DailyWorkoutPlan(
                dayName = "Monday",
                focus = "Full Body Strength",
                warmup = WarmupCooldown(5, "General mobility warm-up", listOf(
                    SimpleExercise("Dynamic Arm Swings", "1 min", "Swing and wrap arms across chest"),
                    SimpleExercise("Jacks or Modified Jacks", "2 mins", "Light movement to increase heart rate")
                )),
                exercises = listOf(lowerBodyExercise, upperBodyPush, upperBodyPull, coreExercise),
                cooldown = WarmupCooldown(5, "Gentle lengthening stretch sequence", listOf(
                    SimpleExercise("Cobra Stretch", "2 mins", "Arched back abdominal decompression stretch"),
                    SimpleExercise("Shoulder Reach", "2 mins", "Seated stretch across chest")
                ))
            ),
            DailyWorkoutPlan(
                dayName = "Tuesday",
                focus = "Recovery & Mobility Flow",
                warmup = WarmupCooldown(5, "Breathing preparation", listOf(
                    SimpleExercise("Diaphragmatic Breathing", "2 mins", "Deep belly inhalation to relax skeletal system")
                )),
                exercises = emptyList(), // Designated Rest Day
                cooldown = WarmupCooldown(5, "Calm down stretching", activeRecoveryExercises)
            ),
            DailyWorkoutPlan(
                dayName = "Wednesday",
                focus = "Upper Body & Core Emphasis",
                warmup = WarmupCooldown(5, "Joint-specific rotation warmups", listOf(
                    SimpleExercise("Shoulder Rolls", "1 min", "Shrug and rotate shoulder joint"),
                    SimpleExercise("Plank Shrugs", "2 mins", "Prepare scapular region under light contraction")
                )),
                exercises = listOf(upperBodyPush, upperBodyPull, coreExercise),
                cooldown = WarmupCooldown(5, "Joint decompression cooldowns", listOf(
                    SimpleExercise("Child's Pose", "2 mins", "Sink hips back on heels, stretch shoulder blade space")
                ))
            ),
            DailyWorkoutPlan(
                dayName = "Thursday",
                focus = "Rest & Hydration Day",
                warmup = WarmupCooldown(3, "Breathing focus", emptyList()),
                exercises = emptyList(),
                cooldown = WarmupCooldown(3, "Stretching", emptyList())
            ),
            DailyWorkoutPlan(
                dayName = "Friday",
                focus = "Lower Body & Aerobic Capacity",
                warmup = WarmupCooldown(5, "Proprioseptive leg preparation", listOf(
                    SimpleExercise("High Knees Walk", "2 mins", "Dynamically lift knees to activate quads")
                )),
                exercises = listOf(lowerBodyExercise, coreExercise),
                cooldown = WarmupCooldown(5, "Lower body recovery", listOf(
                    SimpleExercise("Seated Hamstring Reach", "2 mins", "Reach for toes to release calf/hamstring tension"),
                    SimpleExercise("Pretzel Glute Stretch", "2 mins", "Lying hip stretch")
                ))
            ),
            DailyWorkoutPlan(
                dayName = "Saturday",
                focus = "Light Outdoor Walks & Active Rest",
                warmup = WarmupCooldown(3, "Light stretch", emptyList()),
                exercises = emptyList(),
                cooldown = WarmupCooldown(3, "Stretch", emptyList())
            ),
            DailyWorkoutPlan(
                dayName = "Sunday",
                focus = "Weekly Recap & Reset",
                warmup = WarmupCooldown(3, "Breathing", emptyList()),
                exercises = emptyList(),
                cooldown = WarmupCooldown(3, "Stretching", emptyList())
            )
        )

        return WeeklyWorkoutPlan(
            weeklyPlanName = "${level} Plan - ${assessment.goals.firstOrNull() ?: "General Fitness"}",
            focusDescription = "Offline generated plan optimized for ${env} environment with ${equip.joinToString()} equipment. Tailored safely around: ${if(assessment.injuries.isEmpty()) "no major injury reported" else assessment.injuries.joinToString()}.",
            days = days
        )
    }

    /**
     * Programmatic fallback adaptive updater in case of API outages.
     */
    private fun locallyAdaptPlan(currentPlan: WeeklyWorkoutPlan, logs: List<WorkoutLogEntity>): WeeklyWorkoutPlan {
        if (logs.isEmpty()) return currentPlan

        // Compile dictionary of exercise feedback
        val feedbackMap = mutableMapOf<String, Int>() // ExerciseName to last difficulty rating
        logs.forEach { log ->
            log.feedback.forEach { feed ->
                feedbackMap[feed.exerciseName] = feed.difficultyRating
            }
        }

        val adaptedDays = currentPlan.days.map { day ->
            val adaptedExercises = day.exercises.map { exercise ->
                val rating = feedbackMap[exercise.name]
                when {
                    rating != null && rating >= 4 -> {
                        // Scale down: decrease reps or sets
                        val adaptedReps = if (exercise.reps.contains("reps")) {
                            val currentVal = exercise.reps.filter { it.isDigit() }.toIntOrNull() ?: 10
                            "${kotlin.math.max(currentVal - 2, 5)} reps"
                        } else {
                            "30 secs" // standard time drop
                        }
                        exercise.copy(
                            reps = adaptedReps,
                            sets = kotlin.math.max(exercise.sets - 1, 2),
                            description = exercise.description + " *(Adjusted easier based on feedback)*"
                        )
                    }
                    rating != null && rating <= 2 -> {
                        // Scale up: increase reps or sets
                        val adaptedReps = if (exercise.reps.contains("reps")) {
                            val currentVal = exercise.reps.filter { it.isDigit() }.toIntOrNull() ?: 10
                            "${currentVal + 2} reps"
                        } else {
                            "45 secs"
                        }
                        exercise.copy(
                            reps = adaptedReps,
                            description = exercise.description + " *(Progressed based on performance)*"
                        )
                    }
                    else -> exercise
                }
            }
            day.copy(exercises = adaptedExercises)
        }

        return currentPlan.copy(
            weeklyPlanName = currentPlan.weeklyPlanName + " (Adapted)",
            focusDescription = currentPlan.focusDescription + " (Updated locally based on recent difficulty logs).",
            days = adaptedDays
        )
    }
}
