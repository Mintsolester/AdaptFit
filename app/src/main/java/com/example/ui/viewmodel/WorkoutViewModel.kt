package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.DailyWorkoutPlan
import com.example.data.model.ExercisePlan
import com.example.data.model.UserAssessment
import com.example.data.model.WeeklyWorkoutPlan
import com.example.data.model.PerformanceFeedback
import com.example.data.repository.WorkoutRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = WorkoutRepository(db.workoutDao())

    // UI Reactivity Flows
    val userProfile = repository.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val activePlanEntity = repository.activeWorkoutPlan.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val workoutLogs = repository.workoutLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Plan Generation UI status
    private val _generationState = MutableStateFlow<UiState<WeeklyWorkoutPlan>>(UiState.Idle)
    val generationState: StateFlow<UiState<WeeklyWorkoutPlan>> = _generationState.asStateFlow()

    // Temporary assessment builder state
    var assessmentFormState = MutableStateFlow(
        UserAssessment(
            fitnessLevel = "Beginner",
            goals = listOf("General Health"),
            injuries = emptyList(),
            availableEquipment = listOf("Bodyweight Only"),
            preferredWorkoutTimeMins = 30,
            environment = "Home"
        )
    )

    // --- Active Workout Session State Tracker ---
    private val _activeWorkoutSession = MutableStateFlow<DailyWorkoutPlan?>(null)
    val activeWorkoutSession: StateFlow<DailyWorkoutPlan?> = _activeWorkoutSession.asStateFlow()

    private val _currentExerciseIndex = MutableStateFlow(0)
    val currentExerciseIndex: StateFlow<Int> = _currentExerciseIndex.asStateFlow()

    // Key tracker for feedback currently being given (logged)
    private val _currentSessionFeedback = MutableStateFlow<Map<String, PerformanceFeedback>>(emptyMap())
    val currentSessionFeedback: StateFlow<Map<String, PerformanceFeedback>> = _currentSessionFeedback.asStateFlow()

    // Live rest timer states
    private val _timerSecondsLeft = MutableStateFlow(0)
    val timerSecondsLeft: StateFlow<Int> = _timerSecondsLeft.asStateFlow()

    private val _timerIsRunning = MutableStateFlow(false)
    val timerIsRunning: StateFlow<Boolean> = _timerIsRunning.asStateFlow()

    private var timerJob: Job? = null

    init {
        // Automatically sync assessment form state with database once loaded
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null) {
                    assessmentFormState.value = profile.assessment
                }
            }
        }
    }

    // Update form properties dynamically from UI
    fun updateAssessmentField(factory: (UserAssessment) -> UserAssessment) {
        assessmentFormState.value = factory(assessmentFormState.value)
    }

    /**
     * Triggers generation of initial workout plans, coordinating with Gemini and SQLite cache.
     */
    fun generateWorkoutPlan(assessment: UserAssessment) {
        viewModelScope.launch {
            _generationState.value = UiState.Loading
            
            // First cache profile response
            repository.saveUserProfile(assessment)

            repository.generateWeeklyWorkoutPlan(assessment).fold(
                onSuccess = { plan ->
                    repository.saveWorkoutPlan(plan)
                    _generationState.value = UiState.Success(plan)
                },
                onFailure = { error ->
                    _generationState.value = UiState.Error(error.message ?: "Failed to generate program.")
                }
            )
        }
    }

    /**
     * Ask Gemini to re-render, adapt and refine the active training plan based on workout histories.
     */
    fun adaptActivePlan() {
        val currentPlan = activePlanEntity.value?.weeklyPlan ?: return
        val currentProfile = userProfile.value?.assessment ?: return
        val logs = workoutLogs.value

        viewModelScope.launch {
            _generationState.value = UiState.Loading
            repository.adaptWorkoutPlan(currentPlan, currentProfile, logs).fold(
                onSuccess = { adaptedPlan ->
                    repository.saveWorkoutPlan(adaptedPlan)
                    _generationState.value = UiState.Success(adaptedPlan)
                },
                onFailure = { error ->
                    _generationState.value = UiState.Error(error.message ?: "Failed to adapt program.")
                }
            )
        }
    }

    fun deleteCurrentPlan() {
        viewModelScope.launch {
            repository.clearWorkoutPlan()
            _generationState.value = UiState.Idle
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
        }
    }

    // --- Active Workout Handlers ---
    fun startWorkoutSession(dayPlan: DailyWorkoutPlan) {
        _activeWorkoutSession.value = dayPlan
        _currentExerciseIndex.value = 0
        _currentSessionFeedback.value = emptyMap()
        resetTimer()
    }

    fun endWorkoutSessionAndSave(notes: String) {
        val currentSession = _activeWorkoutSession.value ?: return
        viewModelScope.launch {
            val list = currentSession.exercises.map { exercise ->
                _currentSessionFeedback.value[exercise.name] ?: PerformanceFeedback(
                    exerciseName = exercise.name,
                    difficultyRating = 3, // default neutral
                    repsCompleted = exercise.reps,
                    comments = ""
                )
            }
            repository.logWorkoutCompletion(
                dayName = currentSession.dayName,
                workoutName = currentSession.focus,
                feedback = list,
                notes = notes
            )
            // Reset state
            _activeWorkoutSession.value = null
            resetTimer()
        }
    }

    fun cancelWorkoutSession() {
        _activeWorkoutSession.value = null
        resetTimer()
    }

    fun setDifficultyFeedback(exerciseName: String, difficulty: Int) {
        val current = _currentSessionFeedback.value.toMutableMap()
        val old = current[exerciseName] ?: PerformanceFeedback(exerciseName, difficulty, "", "")
        current[exerciseName] = old.copy(difficultyRating = difficulty)
        _currentSessionFeedback.value = current
    }

    fun setCommentFeedback(exerciseName: String, comments: String) {
        val current = _currentSessionFeedback.value.toMutableMap()
        val old = current[exerciseName] ?: PerformanceFeedback(exerciseName, 3, "", comments)
        current[exerciseName] = old.copy(comments = comments)
        _currentSessionFeedback.value = current
    }

    fun setRepsCompletedFeedback(exerciseName: String, reps: String) {
        val current = _currentSessionFeedback.value.toMutableMap()
        val old = current[exerciseName] ?: PerformanceFeedback(exerciseName, 3, reps, "")
        current[exerciseName] = old.copy(repsCompleted = reps)
        _currentSessionFeedback.value = current
    }

    fun nextExercise() {
        val session = _activeWorkoutSession.value ?: return
        val currentIdx = _currentExerciseIndex.value
        if (currentIdx < session.exercises.lastIndex) {
            _currentExerciseIndex.value = currentIdx + 1
            resetTimer()
        }
    }

    fun prevExercise() {
        val currentIdx = _currentExerciseIndex.value
        if (currentIdx > 0) {
            _currentExerciseIndex.value = currentIdx - 1
            resetTimer()
        }
    }

    // --- Rest Timer Control Engine ---
    fun startTimer(durationSeconds: Int) {
        timerJob?.cancel()
        _timerSecondsLeft.value = durationSeconds
        _timerIsRunning.value = true
        timerJob = viewModelScope.launch {
            while (_timerSecondsLeft.value > 0) {
                delay(1000)
                _timerSecondsLeft.value -= 1
            }
            _timerIsRunning.value = false
        }
    }

    fun pauseTimer() {
        _timerIsRunning.value = false
        timerJob?.cancel()
    }

    fun resumeTimer() {
        if (_timerSecondsLeft.value > 0) {
            _timerIsRunning.value = true
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerSecondsLeft.value > 0) {
                    delay(1000)
                    _timerSecondsLeft.value -= 1
                }
                _timerIsRunning.value = false
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerSecondsLeft.value = 0
        _timerIsRunning.value = false
    }

    // Custom ViewModel Factory
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return WorkoutViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
