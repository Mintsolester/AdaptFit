package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyWorkoutPlan
import com.example.data.model.ExercisePlan
import com.example.data.model.PerformanceFeedback
import com.example.data.model.SimpleExercise
import com.example.data.model.WarmupCooldown
import com.example.ui.theme.AthleticLime
import com.example.ui.theme.AthleticOrange
import com.example.ui.theme.SurfaceCardBlue
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.SoftRed
import com.example.ui.theme.SoftYellow
import com.example.ui.viewmodel.WorkoutViewModel
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: WorkoutViewModel,
    onNavigateToAssessment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlanEntity by viewModel.activePlanEntity.collectAsState()
    val activeSession by viewModel.activeWorkoutSession.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val plan = activePlanEntity?.weeklyPlan

        if (plan == null) {
            // Elegant Empty State - No plan generated yet
            EmptyPlanState(onNavigateToAssessment)
        } else if (activeSession != null) {
            // Full screen active workout runner overlay!
            ActiveWorkoutRunner(
                session = activeSession!!,
                viewModel = viewModel
            )
        } else {
            // Normal Dashboard overview
            DashboardNormalOverview(
                weeklyPlan = plan,
                viewModel = viewModel,
                onNavigateToAssessment = onNavigateToAssessment
            )
        }
    }
}

@Composable
fun EmptyPlanState(onNavigateToAssessment: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(AthleticOrange.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = AthleticOrange,
                modifier = Modifier.size(50.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Welcome to AI Fit Coach",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "No customized workout schedule found. Let's run an interactive assessment of your fitness level, limitations, and targets to construct a safe routine.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(30.dp))
        Button(
            onClick = onNavigateToAssessment,
            colors = ButtonDefaults.buttonColors(containerColor = AthleticOrange),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(48.dp)
                .testTag("onboard_coach_btn")
        ) {
            Text("Analyze & Create Program", fontWeight = FontWeight.Bold)
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardNormalOverview(
    weeklyPlan: com.example.data.model.WeeklyWorkoutPlan,
    viewModel: WorkoutViewModel,
    onNavigateToAssessment: () -> Unit
) {
    val scrollState = rememberScrollState()

    // Determine today's day of week
    val currentDayIndex = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        Calendar.SUNDAY -> "Sunday"
        else -> "Monday"
    }

    var selectedDayName by remember { mutableStateOf(currentDayIndex) }
    val selectedDayPlan = weeklyPlan.days.find { it.dayName.equals(selectedDayName, ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Welcome Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = weeklyPlan.weeklyPlanName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Weekly Focus: Active Program",
                    style = MaterialTheme.typography.bodySmall,
                    color = AthleticLime
                )
            }
            IconButton(
                onClick = onNavigateToAssessment,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Profile",
                    tint = AthleticOrange
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Coach Bio Note Box
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(AthleticLime.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SupportAgent,
                        contentDescription = "Coach Profile",
                        tint = AthleticLime,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trainer's Focus",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = weeklyPlan.focusDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Week Days Selector row
        Text(
            text = "Select Workout Day",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val dayAbbrs = mapOf(
                "Monday" to "M",
                "Tuesday" to "T",
                "Wednesday" to "W",
                "Thursday" to "T",
                "Friday" to "F",
                "Saturday" to "S",
                "Sunday" to "S"
            )
            weeklyPlan.days.map { it.dayName }.forEach { dayName ->
                val isToday = dayName.equals(currentDayIndex, ignoreCase = true)
                val isSelected = dayName.equals(selectedDayName, ignoreCase = true)
                val abbrName = dayAbbrs[dayName] ?: dayName.take(1)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                isSelected -> AthleticOrange
                                isToday -> AthleticOrange.copy(alpha = 0.15f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                        )
                        .border(
                            width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                            color = when {
                                isToday -> AthleticOrange
                                isSelected -> AthleticOrange
                                else -> Color.DarkGray
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedDayName = dayName }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = abbrName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else if (isToday) AthleticOrange else Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (isToday) AthleticLime else Color.Transparent)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Selected Day Plan details
        if (selectedDayPlan != null) {
            val isRestDay = selectedDayPlan.exercises.isEmpty()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDayPlan.dayName + " Plan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isRestDay) Color.DarkGray else AthleticLime.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = selectedDayPlan.focus,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isRestDay) Color.White else AthleticLime
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isRestDay) {
                        EmptyRestDayContent()
                    } else {
                        // Display Workout overview timeline highlights
                        DailyPlanOutlineTimeline(selectedDayPlan)

                        Spacer(modifier = Modifier.height(20.dp))

                        // Trigger Workout session runner button!
                        Button(
                            onClick = { viewModel.startWorkoutSession(selectedDayPlan) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_workout_session_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = AthleticOrange),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start Guided Session", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun EmptyRestDayContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Bed,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Active Recovery / Rest Day",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Your muscle fibers rebuild and heal during rest! Stay hydrated, perform gentle full-body dynamic dynamic stretches, and focus on deep restful sleep.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DailyPlanOutlineTimeline(selectedDayPlan: DailyWorkoutPlan) {
    Column {
        // Warmup Item
        TimelineHeaderItem(
            title = "Warmup (${selectedDayPlan.warmup.durationMins}m)",
            desc = selectedDayPlan.warmup.description,
            icon = Icons.Default.DirectionsRun,
            color = AthleticLime
        )
        
        Spacer(modifier = Modifier.height(10.dp))

        // Exercise sequence summary
        selectedDayPlan.exercises.forEachIndexed { idx, exercise ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (idx + 1).toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "${exercise.sets} sets × ${exercise.reps} | Rest: ${exercise.restSec}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Cooldown Item
        TimelineHeaderItem(
            title = "Cooldown (${selectedDayPlan.cooldown.durationMins}m)",
            desc = selectedDayPlan.cooldown.description,
            icon = Icons.Default.SelfImprovement,
            color = Color(0xFF00E5FF)
        )
    }
}

@Composable
fun TimelineHeaderItem(title: String, desc: String, icon: ImageVector, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


// --- Guided Workout Session Active Screen Player ---
@Composable
fun ActiveWorkoutRunner(
    session: DailyWorkoutPlan,
    viewModel: WorkoutViewModel
) {
    val currentIdx by viewModel.currentExerciseIndex.collectAsState()
    val totalExercises = session.exercises.size
    
    // Safety check if exercises list is empty
    if (totalExercises == 0) {
        viewModel.cancelWorkoutSession()
        return
    }

    val currentExercise = session.exercises[currentIdx]
    val sessionFeedback by viewModel.currentSessionFeedback.collectAsState()
    val activeFeedback = sessionFeedback[currentExercise.name]

    // Rest timer stats
    val timerSecondsLeft by viewModel.timerSecondsLeft.collectAsState()
    val timerIsRunning by viewModel.timerIsRunning.collectAsState()

    val commentsInput = remember(currentIdx) { mutableStateOf(activeFeedback?.comments ?: "") }
    val repsInput = remember(currentIdx) { mutableStateOf(activeFeedback?.repsCompleted ?: currentExercise.reps) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Runner Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = session.focus,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Active Exercise ${currentIdx + 1} of $totalExercises",
                    style = MaterialTheme.typography.bodySmall,
                    color = AthleticLime
                )
            }
            IconButton(
                onClick = { viewModel.cancelWorkoutSession() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SoftRed.copy(alpha = 0.15f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel Workout",
                    tint = SoftRed
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Linear Progress bar indicator
        LinearProgressIndicator(
            progress = { (currentIdx + 1).toFloat() / totalExercises.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = AthleticOrange,
            trackColor = Color.DarkGray
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Core Exercise Focus Display Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCardBlue),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentExercise.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(AthleticLime.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = currentExercise.muscleGroup,
                                    fontSize = 11.sp,
                                    color = AthleticLime,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = currentExercise.equipmentRequired,
                                    fontSize = 11.sp,
                                    color = Color.LightGray
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = currentExercise.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Sets and Reps Highlights
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCard(label = "SETS", value = currentExercise.sets.toString(), icon = Icons.Default.Layers)
                    StatCard(label = "TARGET REPS", value = currentExercise.reps, icon = Icons.Default.Tune)
                    StatCard(label = "REST TIME", value = "${currentExercise.restSec}s", icon = Icons.Default.Timer)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Rest Timer Circle Widget
        RadialRestTimerWidget(
            timerSecondsLeft = timerSecondsLeft,
            maxSeconds = currentExercise.restSec,
            isRunning = timerIsRunning,
            onToggleTimer = {
                if (timerIsRunning) {
                    viewModel.pauseTimer()
                } else {
                    if (timerSecondsLeft == 0) {
                        viewModel.startTimer(currentExercise.restSec)
                    } else {
                        viewModel.resumeTimer()
                    }
                }
            },
            onResetTimer = { viewModel.resetTimer() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // In-Session Exercise Logging / Feedback Collection Cards
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Log Performance & Feedback",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Continuous adjustments depend heavily on this feedback cycle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Sets & Completed Reps text input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = repsInput.value,
                        onValueChange = {
                            repsInput.value = it
                            viewModel.setRepsCompletedFeedback(currentExercise.name, it)
                        },
                        label = { Text("Performance (e.g. 10, 10, 8 reps)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Rate Difficulty Slider
                val currentRating = activeFeedback?.difficultyRating ?: 3
                Text(
                    text = "Perceived Workout Difficulty: $currentRating / 5",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Easy", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Slider(
                        value = currentRating.toFloat(),
                        onValueChange = {
                            viewModel.setDifficultyFeedback(currentExercise.name, it.toInt())
                        },
                        valueRange = 1f..5f,
                        steps = 3,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = AthleticLime,
                            activeTrackColor = AthleticLime,
                            inactiveTrackColor = Color.DarkGray
                        )
                    )
                    Text("Hard", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Optional note feedback (such as low back feeling tight, shoulder clicks, etc.)
                OutlinedTextField(
                    value = commentsInput.value,
                    onValueChange = {
                        commentsInput.value = it
                        viewModel.setCommentFeedback(currentExercise.name, it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("E.g. Clicky knees on squats, or felt super strong!") },
                    label = { Text("Physical cues / General comments") }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Session Controller Navigation Hooks (Back / Next / Save Completion)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Previous Button
            FilledTonalButton(
                onClick = { viewModel.prevExercise() },
                enabled = currentIdx > 0,
                modifier = Modifier.weight(0.4f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("<")
            }

            if (currentIdx == totalExercises - 1) {
                // Final Submit Workout Completion Button!
                Button(
                    onClick = { viewModel.endWorkoutSessionAndSave(notes = "Day Completed Successfully!") },
                    colors = ButtonDefaults.buttonColors(containerColor = AthleticLime),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("complete_workout_session_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Complete Workout Session", fontWeight = FontWeight.ExtraBold, color = Color.Black)
                }
            } else {
                // Next Button
                Button(
                    onClick = { viewModel.nextExercise() },
                    colors = ButtonDefaults.buttonColors(containerColor = AthleticOrange),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("next_exercise_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Next Exercise >", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun StatCard(label: String, value: String, icon: ImageVector) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .width(90.dp)
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun RadialRestTimerWidget(
    timerSecondsLeft: Int,
    maxSeconds: Int,
    isRunning: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(
                    text = "Rest Interval Timer",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Adequate dynamic muscular recovery is essential for safe progressive training.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledIconButton(
                        onClick = onToggleTimer,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isRunning) SoftYellow else AthleticLime
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Toggle Timer",
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    OutlinedIconButton(
                        onClick = onResetTimer,
                        border = BorderStroke(1.dp, Color.Gray),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Timer",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Beautiful Radial Circle drawing
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .weight(0.8f),
                contentAlignment = Alignment.Center
            ) {
                val progress = if (maxSeconds > 0) timerSecondsLeft.toFloat() / maxSeconds.toFloat() else 0f

                Canvas(modifier = Modifier.size(80.dp)) {
                    // Gray trace background
                    drawCircle(
                        color = Color.DarkGray.copy(alpha = 0.4f),
                        style = Stroke(width = 6.dp.toPx())
                    )
                    // Rest Timer track sweep
                    drawArc(
                        color = if (timerSecondsLeft < 10) SoftRed else AthleticOrange,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (timerSecondsLeft > 0) "${timerSecondsLeft}s" else "REST",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
