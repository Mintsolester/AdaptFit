package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM user_profiles WHERE id = 1 LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = 1 LIMIT 1")
    suspend fun getUserProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(userProfile: UserProfileEntity)

    @Query("SELECT * FROM active_workout_plans WHERE id = 1 LIMIT 1")
    fun getActiveWorkoutPlanFlow(): Flow<ActiveWorkoutPlanEntity?>

    @Query("SELECT * FROM active_workout_plans WHERE id = 1 LIMIT 1")
    suspend fun getActiveWorkoutPlan(): ActiveWorkoutPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActiveWorkoutPlan(plan: ActiveWorkoutPlanEntity)

    @Query("DELETE FROM active_workout_plans WHERE id = 1")
    suspend fun deleteActiveWorkoutPlan()

    @Query("SELECT * FROM workout_logs ORDER BY dateCompleted DESC")
    fun getAllWorkoutLogsFlow(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs")
    suspend fun clearWorkoutLogs()
}
