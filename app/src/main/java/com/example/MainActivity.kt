package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AssessmentScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProgressHistoryScreen
import com.example.ui.screens.WeeklyCalendarScreen
import com.example.ui.theme.AthleticLime
import com.example.ui.theme.AthleticOrange
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WorkoutViewModel

enum class FitCoachScreen(val title: String) {
    TRAINER("Trainer"),
    CALENDAR("Schedule"),
    PROGRESS("Analytics"),
    ASSESSMENT("Profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup edge-to-edge immersive systems padding
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val viewModel: WorkoutViewModel = viewModel(
                    factory = WorkoutViewModel.Factory(application)
                )

                // Navigation route logic
                var currentScreen by remember { mutableStateOf(FitCoachScreen.TRAINER) }

                val activePlanEntity by viewModel.activePlanEntity.collectAsState()
                val isPlanConfigured = activePlanEntity != null
                val activeWorkoutSession by viewModel.activeWorkoutSession.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Hide bottom navigation if the user is in a live workout session (to keep focus absolute)
                        if (isPlanConfigured && activeWorkoutSession == null) {
                            NavigationBar(
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                            ) {
                                NavigationBarItem(
                                    selected = currentScreen == FitCoachScreen.TRAINER,
                                    onClick = { currentScreen = FitCoachScreen.TRAINER },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.FitnessCenter,
                                            contentDescription = "Trainer"
                                        )
                                    },
                                    label = { Text("Trainer") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AthleticOrange,
                                        selectedTextColor = AthleticOrange,
                                        indicatorColor = AthleticOrange.copy(alpha = 0.12f),
                                        unselectedIconColor = androidx.compose.ui.graphics.Color.Gray,
                                        unselectedTextColor = androidx.compose.ui.graphics.Color.Gray
                                    )
                                )

                                NavigationBarItem(
                                    selected = currentScreen == FitCoachScreen.CALENDAR,
                                    onClick = { currentScreen = FitCoachScreen.CALENDAR },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = "Schedule"
                                        )
                                    },
                                    label = { Text("Schedule") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AthleticOrange,
                                        selectedTextColor = AthleticOrange,
                                        indicatorColor = AthleticOrange.copy(alpha = 0.12f),
                                        unselectedIconColor = androidx.compose.ui.graphics.Color.Gray,
                                        unselectedTextColor = androidx.compose.ui.graphics.Color.Gray
                                    )
                                )

                                NavigationBarItem(
                                    selected = currentScreen == FitCoachScreen.PROGRESS,
                                    onClick = { currentScreen = FitCoachScreen.PROGRESS },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.Insights,
                                            contentDescription = "Analytics"
                                        )
                                    },
                                    label = { Text("Analytics") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AthleticOrange,
                                        selectedTextColor = AthleticOrange,
                                        indicatorColor = AthleticOrange.copy(alpha = 0.12f),
                                        unselectedIconColor = androidx.compose.ui.graphics.Color.Gray,
                                        unselectedTextColor = androidx.compose.ui.graphics.Color.Gray
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    val contentModifier = Modifier.padding(innerPadding)

                    if (!isPlanConfigured) {
                        // User needs to go through initial onboarding assessment first
                        AssessmentScreen(
                            viewModel = viewModel,
                            onPlanGenerated = {
                                currentScreen = FitCoachScreen.TRAINER
                            },
                            modifier = contentModifier
                        )
                    } else {
                        // Render appropriate screen
                        when (currentScreen) {
                            FitCoachScreen.TRAINER -> {
                                DashboardScreen(
                                    viewModel = viewModel,
                                    onNavigateToAssessment = {
                                        currentScreen = FitCoachScreen.ASSESSMENT
                                    },
                                    modifier = contentModifier
                                )
                            }
                            FitCoachScreen.CALENDAR -> {
                                WeeklyCalendarScreen(
                                    viewModel = viewModel,
                                    modifier = contentModifier
                                )
                            }
                            FitCoachScreen.PROGRESS -> {
                                ProgressHistoryScreen(
                                    viewModel = viewModel,
                                    modifier = contentModifier
                                )
                            }
                            FitCoachScreen.ASSESSMENT -> {
                                // Renders the Form directly if they hit Edit from Dashboard
                                AssessmentScreen(
                                    viewModel = viewModel,
                                    onPlanGenerated = {
                                        currentScreen = FitCoachScreen.TRAINER
                                    },
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
