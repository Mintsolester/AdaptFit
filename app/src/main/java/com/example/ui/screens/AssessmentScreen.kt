package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserAssessment
import com.example.ui.theme.AthleticLime
import com.example.ui.theme.AthleticOrange
import com.example.ui.theme.SoftRed
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkoutViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssessmentScreen(
    viewModel: WorkoutViewModel,
    onPlanGenerated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assessment by viewModel.assessmentFormState.collectAsState()
    val generationState by viewModel.generationState.collectAsState()

    val scrollState = rememberScrollState()

    // Key lists
    val levels = listOf("Beginner", "Intermediate", "Advanced")
    val goals = listOf("Build Muscle", "Lose Weight", "Increase Endurance", "General Health", "Mobility")
    val equipment = listOf("Bodyweight Only", "Dumbbells", "Resistance Bands", "Kettlebell", "Full Gym")
    val environments = listOf("Home", "Gym", "Outdoor", "Small Space")
    val injuriesList = listOf("Knee Stiffness", "Shoulder Tension", "Lower Back Aches", "Neck Stiffness", "Wrist Weakness")

    // Observe generation success to advance navigation
    LaunchedEffect(generationState) {
        if (generationState is UiState.Success) {
            onPlanGenerated()
        }
    }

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
                // Glorious Motivational AI Generation Loading State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = AthleticOrange,
                        strokeWidth = 6.dp,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        text = "AI Coach is planning your program...",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Configuring injury safety bounds, customizing optimal workout times, and matching training sets with your available gear. Hold tight!",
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
                    // Header Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(AthleticOrange, Color(0xFFE64A19))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(
                                text = "Setup Your Studio Profile",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Tell your AI trainer your parameters so we can design a scientifically tailored safe weekly routine for you.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 1. Fitness Level Selector
                    SectionTitle(title = "1. Fitness Level", icon = Icons.Default.FitnessCenter)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        levels.forEach { level ->
                            val isSelected = assessment.fitnessLevel == level
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) AthleticOrange.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) AthleticOrange else Color.DarkGray,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        viewModel.updateAssessmentField { it.copy(fitnessLevel = level) }
                                    }
                                    .padding(vertical = 14.dp, horizontal = 8.dp)
                                    .testTag("level_$level"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = level,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) AthleticOrange else Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2. Training Goals (Multiple)
                    SectionTitle(title = "2. Targets & Goals", icon = Icons.Default.TrendingUp)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        goals.forEach { goal ->
                            val isSelected = assessment.goals.contains(goal)
                            FitnessChip(
                                selected = isSelected,
                                label = goal,
                                activeColor = AthleticOrange,
                                onClick = {
                                    val currentGoals = assessment.goals.toMutableList()
                                    if (isSelected) {
                                        if (currentGoals.size > 1) {
                                            currentGoals.remove(goal)
                                        }
                                    } else {
                                        currentGoals.add(goal)
                                    }
                                    viewModel.updateAssessmentField { it.copy(goals = currentGoals) }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3. Workout Environment / Location
                    SectionTitle(title = "3. Workout Environment", icon = Icons.Default.Place)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        environments.forEach { env ->
                            val isSelected = assessment.environment == env
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) AthleticOrange.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) AthleticOrange else Color.DarkGray,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        viewModel.updateAssessmentField { it.copy(environment = env) }
                                    }
                                    .padding(vertical = 14.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = env,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) AthleticOrange else Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 4. Available Gear / Equipment (Multiple)
                    SectionTitle(title = "4. Available Equipment", icon = Icons.Default.Handyman)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        equipment.forEach { gear ->
                            val isSelected = assessment.availableEquipment.contains(gear)
                            FitnessChip(
                                selected = isSelected,
                                label = gear,
                                activeColor = AthleticOrange,
                                onClick = {
                                    val currentEquipment = assessment.availableEquipment.toMutableList()
                                    if (isSelected) {
                                        if (currentEquipment.size > 1) {
                                            currentEquipment.remove(gear)
                                        }
                                    } else {
                                        currentEquipment.add(gear)
                                    }
                                    viewModel.updateAssessmentField { it.copy(availableEquipment = currentEquipment) }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 5. Preferred Workout Duration
                    SectionTitle(
                        title = "5. Prefer Time: ${assessment.preferredWorkoutTimeMins} mins",
                        icon = Icons.Default.AccessTime
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, Color.DarkGray)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Slider(
                                value = assessment.preferredWorkoutTimeMins.toFloat(),
                                onValueChange = { value ->
                                    viewModel.updateAssessmentField { it.copy(preferredWorkoutTimeMins = value.toInt()) }
                                },
                                valueRange = 15f..90f,
                                steps = 4, // 15, 30, 45, 60, 75, 90 standard increments
                                colors = SliderDefaults.colors(
                                    thumbColor = AthleticOrange,
                                    activeTrackColor = AthleticOrange,
                                    inactiveTrackColor = Color.DarkGray
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("15 mins", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text("45 mins", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text("90 mins", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 6. Injuries & Stiffness Markers (SAFETY ANCHOR)
                    SectionTitle(title = "6. Injury Limits (Safety Filter)", icon = Icons.Default.Warning)
                    Text(
                        text = "Any selected discomfort will automatically prune exercises straining that region.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        injuriesList.forEach { injury ->
                            val isSelected = assessment.injuries.contains(injury)
                            FitnessChip(
                                selected = isSelected,
                                label = injury,
                                activeColor = SoftRed,
                                onClick = {
                                    val currentInjuries = assessment.injuries.toMutableList()
                                    if (isSelected) {
                                        currentInjuries.remove(injury)
                                    } else {
                                        currentInjuries.add(injury)
                                    }
                                    viewModel.updateAssessmentField { it.copy(injuries = currentInjuries) }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Final Submission Button
                    Button(
                        onClick = { viewModel.generateWorkoutPlan(assessment) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_assessment_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AthleticOrange,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Bolt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Build AI Adaptive Routine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (generationState is UiState.Error) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = (generationState as UiState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftRed,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
fun FitnessChip(
    selected: Boolean,
    label: String,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) activeColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) activeColor else Color.DarkGray,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) activeColor else Color.LightGray
        )
    }
}

@Composable
fun SectionTitle(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AthleticLime,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
