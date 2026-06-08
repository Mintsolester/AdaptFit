package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserAssessment(
    val fitnessLevel: String, // "Beginner", "Intermediate", "Advanced"
    val goals: List<String>,    // "Lose Weight", "Build Muscle", "Increase Endurance", "General Health"
    val injuries: List<String>, // "None", "Knee Pain", "Shoulder Pain", "Lower Back Pain", etc.
    val availableEquipment: List<String>, // "Bodyweight Only", "Dumbbells", "Resistance Bands", "Full Gym"
    val preferredWorkoutTimeMins: Int,     // 15, 30, 45, 60
    val environment: String,     // "Home", "Gym", "Outdoor", "Small Space"
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class WeeklyWorkoutPlan(
    val weeklyPlanName: String,
    val focusDescription: String,
    val days: List<DailyWorkoutPlan>
)

@JsonClass(generateAdapter = true)
data class DailyWorkoutPlan(
    val dayName: String, // "Monday", "Tuesday", etc. or "Day 1", "Day 2", etc.
    val focus: String,
    val warmup: WarmupCooldown,
    val exercises: List<ExercisePlan>,
    val cooldown: WarmupCooldown
)

@JsonClass(generateAdapter = true)
data class WarmupCooldown(
    val durationMins: Int,
    val description: String,
    val exercises: List<SimpleExercise>
)

@JsonClass(generateAdapter = true)
data class SimpleExercise(
    val name: String,
    val durationOrReps: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class ExercisePlan(
    val name: String,
    val sets: Int,
    val reps: String,
    val restSec: Int,
    val description: String,
    val muscleGroup: String,
    val equipmentRequired: String,
    val videoSearchKeywords: String // Useful for loading visual aids or search terms
)

@JsonClass(generateAdapter = true)
data class PerformanceFeedback(
    val exerciseName: String,
    val difficultyRating: Int, // 1 to 5 (Too Easy to Too Hard)
    val repsCompleted: String,
    val comments: String
)
