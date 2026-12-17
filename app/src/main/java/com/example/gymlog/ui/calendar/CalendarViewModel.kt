package com.example.gymlog.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ExerciseGroup(
    val exerciseId: Long,
    val exerciseName: String,
    val sets: List<WorkoutSetEntity>,
)

data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val dayVolumes: Map<LocalDate, Double> = emptyMap(),
    val selectedGroups: List<ExerciseGroup> = emptyList(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val isLoadingLibrary: Boolean = true,
    val libraryError: String? = null,
)

private sealed interface SeedState {
    data object Loading : SeedState
    data object Ready : SeedState
    data class Failed(val message: String) : SeedState
}

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymLogDatabase.getInstance(application)
    private val exerciseRepository = ExerciseRepository(
        context = application.applicationContext,
        dao = database.exerciseDao(),
    )
    private val workoutRepository = WorkoutRepository(database)

    private val visibleMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    private val seedState = MutableStateFlow<SeedState>(SeedState.Loading)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 日历页是默认首页，确保首次启动时动作库已就绪。
                exerciseRepository.seedIfNeeded()
                seedState.value = SeedState.Ready
            } catch (error: Exception) {
                seedState.value = SeedState.Failed(error.message ?: error.javaClass.simpleName)
            }
        }
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        workoutRepository.records,
        exerciseRepository.exercises,
        visibleMonth,
        selectedDate,
        seedState,
    ) { records, exercises, month, date, seed ->
        val dayVolumes = records
            .filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == month }
            .groupBy { LocalDate.ofEpochDay(it.date) }
            .mapValues { (_, setsForDay) ->
                // 日历格只统计正式组（默认组）；只含热身/递减组的日子显示 0kg。
                setsForDay
                    .filter { it.setType == SetType.DEFAULT }
                    .sumOf { it.weightKg * it.reps }
            }

        val selectedGroups = if (date == null) {
            emptyList()
        } else {
            records
                .filter { it.date == date.toEpochDay() }
                .groupBy { it.exerciseId }
                .map { (exerciseId, setsForExercise) ->
                    val orderedSets = setsForExercise.sortedWith(
                        compareBy<WorkoutSetEntity> { it.orderIndex }.thenBy { it.id },
                    )
                    ExerciseGroup(
                        exerciseId = exerciseId,
                        exerciseName = orderedSets.first().exerciseName,
                        sets = orderedSets,
                    )
                }
        }

        CalendarUiState(
            visibleMonth = month,
            selectedDate = date,
            dayVolumes = dayVolumes,
            selectedGroups = selectedGroups,
            exercises = exercises,
            isLoadingLibrary = seed is SeedState.Loading,
            libraryError = (seed as? SeedState.Failed)?.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun showPreviousMonth() {
        visibleMonth.value = visibleMonth.value.minusMonths(1)
        selectedDate.value = null
    }

    fun showNextMonth() {
        visibleMonth.value = visibleMonth.value.plusMonths(1)
        selectedDate.value = null
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    /** 从动作库选择动作后：该动作当天已有组则加到同一组，否则新建一组默认组。 */
    fun addExercise(exercise: ExerciseEntity) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.addDefaultSet(date.toEpochDay(), exercise.id, exercise.name)
        }
    }

    fun addSetToExercise(group: ExerciseGroup) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.addDefaultSet(date.toEpochDay(), group.exerciseId, group.exerciseName)
        }
    }

    fun deleteSet(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.deleteSet(id)
        }
    }

    fun deleteExerciseGroup(group: ExerciseGroup) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.deleteExerciseSets(date.toEpochDay(), group.exerciseId)
        }
    }

    fun updateSetType(id: Long, setType: SetType) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetType(id, setType)
        }
    }

    fun updateSetCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetCompleted(id, completed)
        }
    }

    fun updateSetValues(id: Long, weightKg: Double, reps: Int, note: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetValues(id, weightKg, reps, note)
        }
    }

    fun batchFill(group: ExerciseGroup, count: Int, weightKg: Double, reps: Int) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.replaceExerciseSets(
                dateEpochDay = date.toEpochDay(),
                exerciseId = group.exerciseId,
                exerciseName = group.exerciseName,
                count = count,
                weightKg = weightKg,
                reps = reps,
            )
        }
    }
}
