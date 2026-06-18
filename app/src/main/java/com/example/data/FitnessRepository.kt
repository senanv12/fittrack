package com.example.data

import kotlinx.coroutines.flow.Flow

class FitnessRepository(private val dao: FitnessDao) {

    val allProgress: Flow<List<DailyProgress>> = dao.getAllProgress()

    suspend fun getProgressForDate(date: String): DailyProgress? {
        return dao.getProgressForDate(date)
    }

    suspend fun insertProgress(progress: DailyProgress) {
        dao.insertProgress(progress)
    }

    fun getWorkoutLogsForDate(date: String): Flow<List<WorkoutLog>> {
        return dao.getWorkoutLogsForDate(date)
    }

    suspend fun insertWorkoutLog(log: WorkoutLog) {
        dao.insertWorkoutLog(log)
    }

    suspend fun getPref(key: String): AppPref? {
        return dao.getPref(key)
    }

    suspend fun insertPref(key: String, value: String) {
        dao.insertPref(AppPref(key, value))
    }
}
