package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_progress")
data class DailyProgress(
    @PrimaryKey val date: String, // String mapped to YYYY-MM-DD
    val weight: Float?,
    val height: Float?,
    val photoUri: String?
)

@Entity(tableName = "workout_log")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val exerciseName: String,
    val weight: Float,
    val reps: Int
)

@Entity(tableName = "app_prefs")
data class AppPref(
    @PrimaryKey val key: String,
    val value: String
)
