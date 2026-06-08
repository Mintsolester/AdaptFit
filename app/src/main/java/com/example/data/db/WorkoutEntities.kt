package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.data.model.UserAssessment
import com.example.data.model.WeeklyWorkoutPlan
import com.example.data.model.PerformanceFeedback
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1, // Singleton profile
    val assessment: UserAssessment
)

@Entity(tableName = "active_workout_plans")
data class ActiveWorkoutPlanEntity(
    @PrimaryKey val id: Int = 1, // Current weekly plan
    val weeklyPlan: WeeklyWorkoutPlan,
    val generatedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayName: String,
    val workoutName: String,
    val dateCompleted: Long = System.currentTimeMillis(),
    val feedback: List<PerformanceFeedback>,
    val notes: String = ""
)

// --- Type Converters ---
class DatabaseConverters {
    private val moshi = Moshi.Builder().build()

    private val assessmentAdapter = moshi.adapter(UserAssessment::class.java)
    @TypeConverter
    fun stringToUserAssessment(value: String?): UserAssessment? = value?.let { assessmentAdapter.fromJson(it) }
    @TypeConverter
    fun userAssessmentToString(item: UserAssessment?): String? = item?.let { assessmentAdapter.toJson(item) }

    private val planAdapter = moshi.adapter(WeeklyWorkoutPlan::class.java)
    @TypeConverter
    fun stringToWeeklyWorkoutPlan(value: String?): WeeklyWorkoutPlan? = value?.let { planAdapter.fromJson(it) }
    @TypeConverter
    fun weeklyWorkoutPlanToString(item: WeeklyWorkoutPlan?): String? = item?.let { planAdapter.toJson(item) }

    private val feedbackListAdapter = moshi.adapter<List<PerformanceFeedback>>(
        Types.newParameterizedType(List::class.java, PerformanceFeedback::class.java)
    )
    @TypeConverter
    fun stringToFeedbackList(value: String?): List<PerformanceFeedback>? = value?.let { feedbackListAdapter.fromJson(it) }
    @TypeConverter
    fun feedbackListToString(item: List<PerformanceFeedback>?): String? = item?.let { feedbackListAdapter.toJson(item) }

    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    @TypeConverter
    fun stringToStringList(value: String?): List<String>? = value?.let { stringListAdapter.fromJson(it) }
    @TypeConverter
    fun stringListToString(item: List<String>?): String? = item?.let { stringListAdapter.toJson(item) }
}
