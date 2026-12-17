package com.example.gymlog.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.WorkoutEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val dayVolumes: Map<LocalDate, Double> = emptyMap(),
    val selectedRecords: List<WorkoutEntity> = emptyList(),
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
    private val workoutRepository = WorkoutRepository(database.workoutDao())

    private val visibleMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    private val seedState = MutableStateFlow<SeedState>(SeedState.Loading)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 日历页现在是默认首页，也要确保首次启动时动作库已就绪。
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
            .filter { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) == month }
            .groupBy { LocalDate.ofEpochDay(it.dateEpochDay) }
            .mapValues { (_, dayRecords) -> dayRecords.sumOf { it.volume() } }

        val selectedRecords = if (date == null) {
            emptyList()
        } else {
            records.filter { it.dateEpochDay == date.toEpochDay() }
        }

        CalendarUiState(
            visibleMonth = month,
            selectedDate = date,
            dayVolumes = dayVolumes,
            selectedRecords = selectedRecords,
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

    fun addWorkout(
        exercise: ExerciseEntity,
        date: LocalDate,
        sets: Int,
        weightKg: Double,
        reps: Int,
        note: String?,
    ) {
        if (sets <= 0 || reps <= 0 || weightKg < 0 || !weightKg.isFinite()) return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.addWorkout(
                WorkoutEntity(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    dateEpochDay = date.toEpochDay(),
                    sets = sets,
                    weightKg = weightKg,
                    reps = reps,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                ),
            )
        }
    }

    fun deleteWorkout(workout: WorkoutEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.deleteWorkout(workout.id)
        }
    }
}
