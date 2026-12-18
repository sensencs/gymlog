package com.example.gymlog.ui.exercises

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import com.example.gymlog.domain.model.ExerciseMuscleGroup
import com.example.gymlog.domain.usecase.ExerciseCatalogQueryUseCase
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
    val selectedMuscleGroup: ExerciseMuscleGroup? = null,
    val muscleGroupCounts: Map<ExerciseMuscleGroup, Int> = emptyMap(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class ExerciseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.exercise(application)
    private val aliasRepository = GymLogRepositories.exerciseAliases(application)
    private val queryUseCase = ExerciseCatalogQueryUseCase()

    private val query = MutableStateFlow("")
    private val selectedMuscleGroup = MutableStateFlow<ExerciseMuscleGroup?>(null)
    private val seeding = MutableStateFlow(true)
    private val seedError = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.seedIfNeeded()
                runCatching { aliasRepository.seedXunjiAliasesIfNeeded() }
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
        selectedMuscleGroup,
        seeding,
        seedError,
    ) { exercises, currentQuery, group, isLoading, errorMessage ->
        val filtered = queryUseCase.filter(exercises, group, currentQuery)
        ExerciseUiState(
            exercises = filtered,
            totalCount = exercises.size,
            query = currentQuery,
            selectedMuscleGroup = group,
            muscleGroupCounts = queryUseCase.countByMuscleGroup(exercises),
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

    fun selectMuscleGroup(group: ExerciseMuscleGroup?) {
        selectedMuscleGroup.value = group
    }

    fun addCustomExercise(
        name: String,
        muscleGroup: ExerciseMuscleGroup,
        equipment: String?,
        target: String?,
        imageUri: Uri?,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.addCustomExercise(
                    name = trimmedName,
                    muscleGroup = muscleGroup,
                    equipment = equipment,
                    target = target,
                    imageUri = imageUri,
                )
            }
        }
    }

    fun updateCustomExercise(
        exercise: ExerciseEntity,
        name: String,
        muscleGroup: ExerciseMuscleGroup,
        equipment: String?,
        target: String?,
        newImageUri: Uri?,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || !exercise.isCustom) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.updateCustomExercise(
                    id = exercise.id,
                    name = trimmedName,
                    muscleGroup = muscleGroup,
                    equipment = equipment,
                    target = target,
                    newImageUri = newImageUri,
                )
            }
        }
    }

    fun deleteExercise(exercise: ExerciseEntity) {
        if (!exercise.isCustom) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.deleteExercise(exercise.id) }
        }
    }
}
