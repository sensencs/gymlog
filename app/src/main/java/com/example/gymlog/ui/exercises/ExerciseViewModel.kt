package com.example.gymlog.ui.exercises

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseUiState(
    val exercises: List<ExerciseEntity> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class ExerciseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ExerciseRepository(
        context = application.applicationContext,
        dao = GymLogDatabase.getInstance(application).exerciseDao(),
    )

    private val query = MutableStateFlow("")
    private val seeding = MutableStateFlow(true)
    private val seedError = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.seedIfNeeded()
            } catch (error: Exception) {
                seedError.value = error.message ?: error.javaClass.simpleName
            } finally {
                seeding.value = false
            }
        }
    }

    val uiState: StateFlow<ExerciseUiState> = combine(
        repository.exercises,
        query,
        seeding,
        seedError,
    ) { exercises, currentQuery, isLoading, errorMessage ->
        val tokens = tokenizeExerciseQuery(currentQuery)
        val filtered = if (tokens.isEmpty()) {
            exercises
        } else {
            exercises.filter { it.matchesExerciseTokens(tokens) }
        }
        ExerciseUiState(
            exercises = filtered,
            totalCount = exercises.size,
            query = currentQuery,
            isLoading = isLoading,
            errorMessage = errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseUiState(),
    )

    fun updateQuery(value: String) {
        query.value = value
    }

    fun addExercise(name: String, category: String?) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addExercise(
                name = trimmedName,
                category = category?.trim()?.takeIf { it.isNotEmpty() },
            )
        }
    }

    fun deleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteExercise(exercise.id)
        }
    }
}
