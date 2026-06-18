package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FitnessDao {

    @Query("SELECT * FROM daily_progress ORDER BY date DESC")
    fun getAllProgress(): Flow<List<DailyProgress>>

    @Query("SELECT * FROM daily_progress WHERE date = :date LIMIT 1")
    suspend fun getProgressForDate(date: String): DailyProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: DailyProgress)

    @Query("SELECT * FROM workout_log WHERE date = :date ORDER BY id ASC")
    fun getWorkoutLogsForDate(date: String): Flow<List<WorkoutLog>>

    @Insert
    suspend fun insertWorkoutLog(log: WorkoutLog)

    @Query("SELECT * FROM app_prefs WHERE `key` = :key LIMIT 1")
    suspend fun getPref(key: String): AppPref?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPref(pref: AppPref)
}
