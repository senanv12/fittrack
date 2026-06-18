package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.GenerationConfig
import com.example.api.Part
import com.example.api.RetrofitClient
import com.example.data.AppDatabase
import com.example.data.DailyProgress
import com.example.data.FitnessRepository
import com.example.data.WorkoutLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FitnessViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FitnessRepository
    val allProgress: StateFlow<List<DailyProgress>>

    // Current Date String YYYY-MM-DD
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val currentDateStr: String = dateFormat.format(Date())

    private val _selectedDate = MutableStateFlow(currentDateStr)
    val selectedDate: StateFlow<String> = _selectedDate

    private val _workoutPlan = MutableStateFlow<String?>(null)
    val workoutPlan: StateFlow<String?> = _workoutPlan

    private val _isLoadingPlan = MutableStateFlow(false)
    val isLoadingPlan: StateFlow<Boolean> = _isLoadingPlan
    
    private val _aiFeedback = MutableStateFlow<String?>(null)
    val aiFeedback: StateFlow<String?> = _aiFeedback

    init {
        val database = AppDatabase.getDatabase(application)
        repository = FitnessRepository(database.fitnessDao())

        allProgress = repository.allProgress.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _workoutPlan.value = repository.getPref("workout_plan")?.value
            val profile = repository.getProgressForDate(currentDateStr)
            if (profile == null) {
                // Initialize today's progress if missing
                val lastProgressStr = repository.getPref("latest_weight")?.value
                val lastHeightStr = repository.getPref("latest_height")?.value
                repository.insertProgress(
                    DailyProgress(
                        date = currentDateStr,
                        weight = lastProgressStr?.toFloatOrNull(),
                        height = lastHeightStr?.toFloatOrNull(),
                        photoUri = null
                    )
                )
            }
        }
    }

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    fun getLogsForDate(date: String): StateFlow<List<WorkoutLog>> {
        return repository.getWorkoutLogsForDate(date).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
    }

    fun updateProfileInfo(height: Float?, weight: Float?, photoUri: String?) {
        viewModelScope.launch {
            val current = repository.getProgressForDate(currentDateStr)
            val newProgress = DailyProgress(
                date = currentDateStr,
                weight = weight ?: current?.weight,
                height = height ?: current?.height,
                photoUri = photoUri ?: current?.photoUri
            )
            repository.insertProgress(newProgress)
            
            // Also store as latest pref for AI generator context
            if (height != null) repository.insertPref("latest_height", height.toString())
            if (weight != null) repository.insertPref("latest_weight", weight.toString())
        }
    }

    fun logWorkout(exerciseName: String, weight: Float, reps: Int) {
        viewModelScope.launch {
            repository.insertWorkoutLog(
                WorkoutLog(
                    date = currentDateStr,
                    exerciseName = exerciseName,
                    weight = weight,
                    reps = reps
                )
            )
        }
    }

    fun generateWorkoutPlan(daysPerWeek: Int) {
        _isLoadingPlan.value = true
        viewModelScope.launch {
            val height = repository.getPref("latest_height")?.value ?: "170"
            val weight = repository.getPref("latest_weight")?.value ?: "70"
            
            val prompt = """
                Sən peşəkar fitness məşqçisisən. İstifadəçinin fiziki göstəriciləri: Çəki: ${weight}kq, Boy: ${height}sm.
                İstifadəçi həftədə $daysPerWeek gün məşq etmək istəyir.
                Lütfən bu istifadəçi üçün xüsusi və detallı məşq proqramı (günlər, hərəkətlər, setlər və təkrarlar) hazırla.
                Məşq proqramını qısa, aydın, oxunaqlı və Azərbaycan dilində təqdim et. Rejimi çox qəlizləşdirmə.
                Yalnız məşq proqramını JSON olmayan şəkildə strukturlaşdırılmış mətn olaraq qaytar.
            """.trimIndent()

            val plan = fetchFromGemini(prompt)
            if (plan != null) {
                _workoutPlan.value = plan
                repository.insertPref("workout_plan", plan)
                // Small feedback ticker
                _aiFeedback.value = "Yeni məşq proqramı hazırlandı!"
            } else {
                _aiFeedback.value = "Xəta baş verdi. Təkrar cəhd edin."
            }
            _isLoadingPlan.value = false
        }
    }

    private suspend fun fetchFromGemini(prompt: String): String? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey.contains("PLACEHOLDER")) return@withContext "API Key tapılmadı. Zəhmət olmasa Secrets panelindən daxil edin."
        
        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )
        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
        } catch (e: Exception) {
            null
        }
    }
}
