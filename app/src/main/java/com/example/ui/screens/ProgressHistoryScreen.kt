package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.WorkoutLogEntity
import com.example.ui.theme.AthleticLime
import com.example.ui.theme.AthleticOrange
import com.example.ui.theme.SoftRed
import com.example.ui.theme.SoftYellow
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkoutViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressHistoryScreen(
    viewModel: WorkoutViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.workoutLogs.collectAsState()
    val activePlanEntity by viewModel.activePlanEntity.collectAsState()
    val generationState by viewModel.generationState.collectAsState()

    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            if (generationState is UiState.Loading) {
                // Coach Recalibration Splash Loading Indicator
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = AthleticLime,
                        strokeWidth = 6.dp,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        text = "Recalibrating your program...",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "The AI Coach is analyzing difficulty tags, scaling progressions, and editing upcoming training blocks in SQLite. This takes just a moment!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp)
                ) {
                    // Header Title
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Insights,
                                contentDescription = null,
                                tint = AthleticLime,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Performance Logs",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        if (logs.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.clearLogs() },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Clear logs",
                                    tint = SoftRed
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Observe logged training completions, track performance shifts, and refine future workouts dynamically utilizing custom AI loops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // 1. Core Analytics Summary Metrics Panel
                    AnalyticsGrid(logs)

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2. AI Recalibration Card Trigger
                    if (activePlanEntity != null) {
                        AICoachAdaptationTriggerCard(
                            logsCount = logs.size,
                            onAdapt = { viewModel.adaptActivePlan() }
                        )
                    }

                    // Success/Error prompt banners
                    if (generationState is UiState.Success) {
                        FeedbackStatusBanner(
                            message = "Plan adapted successfully with your log parameters!",
                            isSuccess = true
                        )
                    } else if (generationState is UiState.Error) {
                        FeedbackStatusBanner(
                            message = "Adapt error: ${(generationState as UiState.Error).message}",
                            isSuccess = false
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 3. Chronological History Feed section
                    Text(
                        text = "Session Completion History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (logs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = Color.DarkGray,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No workouts logged yet. Complete a day to see stats!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                        }
                    } else {
                        logs.forEach { logItem ->
                            LogItemRow(logItem)
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
fun AnalyticsGrid(logs: List<WorkoutLogEntity>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("SESSIONS DONE", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = logs.size.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AthleticOrange
                )
                Text("Completions saved", fontSize = 10.sp, color = Color.DarkGray)
            }
        }

        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        ) {
            val avgDifficulty = if (logs.isNotEmpty()) {
                val totalDifficulty = logs.flatMap { it.feedback }.map { it.difficultyRating }.sum()
                val totalExercisesCount = logs.flatMap { it.feedback }.size
                if (totalExercisesCount > 0) String.format("%.1f", totalDifficulty.toFloat() / totalExercisesCount) else "N/A"
            } else {
                "0.0"
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text("AVG DIFFICULTY", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = avgDifficulty,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AthleticLime
                )
                Text("Scale: 1 to 5 (Max)", fontSize = 10.sp, color = Color.DarkGray)
            }
        }
    }
}

@Composable
fun AICoachAdaptationTriggerCard(
    logsCount: Int,
    onAdapt: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_recalibrate_card"),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.03f)),
        border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = AthleticLime,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AI Adapt & Progress Plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "When you log exercises, the Coach gathers difficulty values and any aches you report. Trigger a manual AI Adaptation to let Gemini adjust future workloads safely.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.LightGray
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onAdapt,
                enabled = logsCount > 0, // Need at least one completed feedback loop
                colors = ButtonDefaults.buttonColors(containerColor = AthleticLime),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("recalibrate_trigger_btn")
            ) {
                Text("Adapt Active Plan on Feedback", color = Color.Black, fontWeight = FontWeight.Bold)
            }

            if (logsCount == 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = SoftYellow, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Complete at least 1 guided workout day to unlock adaptation.",
                        fontSize = 10.sp,
                        color = SoftYellow
                    )
                }
            }
        }
    }
}

@Composable
fun FeedbackStatusBanner(message: String, isSuccess: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSuccess) AthleticLime.copy(alpha = 0.15f) else SoftRed.copy(alpha = 0.15f))
            .border(1.dp, if (isSuccess) AthleticLime else SoftRed, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = if (isSuccess) AthleticLime else SoftRed,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun LogItemRow(logItem: WorkoutLogEntity) {
    val dateString = remember(logItem.dateCompleted) {
        val formatter = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())
        formatter.format(Date(logItem.dateCompleted))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Log Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = logItem.workoutName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Active Day: ${logItem.dayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AthleticOrange
                    )
                }
                Text(
                    text = dateString,
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.05f))
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Loop and list exercises detailed outcomes
            logItem.feedback.forEach { feed ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text(
                            text = feed.exerciseName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                        if (feed.comments.isNotEmpty()) {
                            Text(
                                text = "\"${feed.comments}\"",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(0.8f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = feed.repsCompleted,
                            fontSize = 11.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        
                        // Icon mapping depending on difficulty rating (1 easy, 5 hard)
                        val icon = when (feed.difficultyRating) {
                            1 -> Icons.Default.SentimentVerySatisfied
                            2 -> Icons.Default.SentimentSatisfiedAlt
                            3 -> Icons.Default.SentimentSatisfiedAlt
                            4 -> Icons.Default.SentimentDissatisfied
                            5 -> Icons.Default.SentimentVeryDissatisfied
                            else -> Icons.Default.SentimentSatisfiedAlt
                        }

                        val iconColor = when (feed.difficultyRating) {
                            1 -> AthleticLime
                            2 -> AthleticLime
                            3 -> Color.Gray
                            4 -> SoftYellow
                            5 -> SoftRed
                            else -> Color.Gray
                        }

                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
