package com.example.gymlog.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.DayTitleEntity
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
    val selectedTitle: String? = null,
    val exercises: List<ExerciseEntity> = emptyList(),
    val isLoadingLibrary: Boolean = true,
    val libraryError: String? = null,
)

private sealed interface SeedState {
    data object Loading : SeedState
    data object Ready : SeedState
    data class Failed(val message: String) : SeedState
}

private data class CalendarContent(
    val records: List<WorkoutSetEntity>,
    val exercises: List<ExerciseEntity>,
    val titles: List<DayTitleEntity>,
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymLogDatabase.getInstance(application)
    private val exerciseRepository = ExerciseRepository(
        context = application.applicationContext,
        dao = database.exerciseDao(),
    )
    private val workoutRepository = WorkoutRepository(database)
    private val dayTitleDao = database.dayTitleDao()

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

    private val contentFlow = combine(
        workoutRepository.records,
        exerciseRepository.exercises,
        dayTitleDao.observeAll(),
    ) { records, exercises, titles ->
        CalendarContent(records, exercises, titles)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        contentFlow,
        visibleMonth,
        selectedDate,
        seedState,
    ) { content, month, date, seed ->
        val records = content.records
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

        val selectedTitle = date?.let { selected ->
            content.titles.firstOrNull { it.date == selected.toEpochDay() }?.title
        }

        CalendarUiState(
            visibleMonth = month,
            selectedDate = date,
            dayVolumes = dayVolumes,
            selectedGroups = selectedGroups,
            selectedTitle = selectedTitle,
            exercises = content.exercises,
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

    /** 从动作库选择动作加入当天：默认追加 3 组空行（未完成、0kg × 0 次）。 */
    fun addExercise(exercise: ExerciseEntity) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.addExerciseSets(date.toEpochDay(), exercise.id, exercise.name)
        }
    }

    /** 复制该动作当天上一组的重量和次数，追加一行未完成的默认组。 */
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

    /** 清空该动作当天的全部组（删除整个动作组数据）。 */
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

    fun updateSetDone(id: Long, done: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetDone(id, done)
        }
    }

    fun updateSetWeight(id: Long, weightKg: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetWeight(id, weightKg)
        }
    }

    fun updateSetReps(id: Long, reps: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetReps(id, reps)
        }
    }

    fun updateSetNote(id: Long, note: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetNote(id, note)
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

    fun setDayTitle(date: LocalDate, title: String) {
        val trimmed = title.trim()
        viewModelScope.launch(Dispatchers.IO) {
            if (trimmed.isEmpty()) {
                dayTitleDao.deleteByDate(date.toEpochDay())
            } else {
                dayTitleDao.upsert(DayTitleEntity(date.toEpochDay(), trimmed))
            }
        }
    }
}
