package com.example.gymlog.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.DayTitleEntity
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.ExerciseRecordType
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.RestDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.TrainingPlanEntity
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
    val restSeconds: Int? = null,
    val recordType: ExerciseRecordType = ExerciseRecordType.WEIGHT_REPS,
    val actionOrder: Int = Int.MAX_VALUE,
)

data class ExerciseHistorySummary(
    val totalSets: Int,
    val maxWeightKg: Double,
    val estimatedOneRm: Double,
)

data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val dayVolumes: Map<LocalDate, Double> = emptyMap(),
    val selectedGroups: List<ExerciseGroup> = emptyList(),
    val selectedTitle: String? = null,
    val exercises: List<ExerciseEntity> = emptyList(),
    val exerciseHistories: Map<Long, ExerciseHistorySummary> = emptyMap(),
    val isLoadingLibrary: Boolean = true,
    val libraryError: String? = null,
    val plannedDates: Set<LocalDate> = emptySet(),
    val restDays: Map<LocalDate, RestDayEntity> = emptyMap(),
    val selectedPlanEntries: List<PlanEntryEntity> = emptyList(),
    val selectedPlanDays: List<PlanDayEntity> = emptyList(),
    val selectedRestDay: RestDayEntity? = null,
    val plans: List<TrainingPlanEntity> = emptyList(),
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
    val settings: List<ExerciseDaySettingEntity>,
    val planEntries: List<PlanEntryEntity>,
    val planDays: List<PlanDayEntity>,
    val plans: List<TrainingPlanEntity>,
    val restDays: List<RestDayEntity>,
)

private data class CalendarBaseContent(
    val records: List<WorkoutSetEntity>,
    val exercises: List<ExerciseEntity>,
    val titles: List<DayTitleEntity>,
    val settings: List<ExerciseDaySettingEntity>,
)

private data class CalendarPlanContent(
    val entries: List<PlanEntryEntity>,
    val days: List<PlanDayEntity>,
    val plans: List<TrainingPlanEntity>,
    val restDays: List<RestDayEntity>,
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymLogDatabase.getInstance(application)
    private val exerciseRepository = ExerciseRepository(
        context = application.applicationContext,
        dao = database.exerciseDao(),
    )
    private val workoutRepository = WorkoutRepository(database)
    private val trainingPlanRepository = TrainingPlanRepository(database)
    private val dayTitleDao = database.dayTitleDao()
    private val daySettingDao = database.exerciseDaySettingDao()

    private val visibleMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    private val seedState = MutableStateFlow<SeedState>(SeedState.Loading)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 日历页是默认首页，确保首次启动时动作库已就绪。
                exerciseRepository.seedIfNeeded()
                seedState.value = SeedState.Ready
                runCatching { trainingPlanRepository.matchUnmatchedPlanEntries() }
            } catch (error: Exception) {
                seedState.value = SeedState.Failed(error.message ?: error.javaClass.simpleName)
            }
        }
    }

    private val baseContentFlow = combine(
        workoutRepository.records,
        exerciseRepository.exercises,
        dayTitleDao.observeAll(),
        daySettingDao.observeAll(),
    ) { records, exercises, titles, settings ->
        CalendarBaseContent(records, exercises, titles, settings)
    }

    private val planContentFlow = combine(
        trainingPlanRepository.allEntries,
        trainingPlanRepository.allDays,
        trainingPlanRepository.plans,
        trainingPlanRepository.restDays,
    ) { entries, days, plans, restDays ->
        CalendarPlanContent(entries, days, plans, restDays)
    }

    private val contentFlow = combine(baseContentFlow, planContentFlow) { base, plan ->
        CalendarContent(
            records = base.records,
            exercises = base.exercises,
            titles = base.titles,
            settings = base.settings,
            planEntries = plan.entries,
            planDays = plan.days,
            plans = plan.plans,
            restDays = plan.restDays,
        )
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        contentFlow,
        visibleMonth,
        selectedDate,
        seedState,
    ) { content, month, date, seed ->
        val records = content.records
        val settingByKey = content.settings.associateBy { it.date to it.exerciseId }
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
            val epochDay = date.toEpochDay()
            records
                .filter { it.date == epochDay }
                .groupBy { it.exerciseId }
                .map { (exerciseId, setsForExercise) ->
                    val orderedSets = setsForExercise.sortedWith(
                        compareBy<WorkoutSetEntity> { it.orderIndex }.thenBy { it.id },
                    )
                    val setting = settingByKey[epochDay to exerciseId]
                    ExerciseGroup(
                        exerciseId = exerciseId,
                        exerciseName = orderedSets.first().exerciseName,
                        sets = orderedSets,
                        restSeconds = setting?.restSeconds,
                        recordType = setting?.recordType ?: ExerciseRecordType.WEIGHT_REPS,
                        actionOrder = setting?.orderIndex ?: Int.MAX_VALUE,
                    )
                }
                .sortedWith(
                    compareBy<ExerciseGroup> { it.actionOrder }
                        .thenBy { it.sets.first().id },
                )
        }

        val selectedTitle = date?.let { selected ->
            content.titles.firstOrNull { it.date == selected.toEpochDay() }?.title
        }

        val histories = records.groupBy { it.exerciseId }.mapValues { (_, sets) ->
            val formalSets = sets.filter { it.setType == SetType.DEFAULT }
            ExerciseHistorySummary(
                totalSets = sets.size,
                maxWeightKg = formalSets.maxOfOrNull { it.weightKg } ?: 0.0,
                estimatedOneRm = formalSets.maxOfOrNull { it.estimatedOneRepMax() } ?: 0.0,
            )
        }

        val epochDay = date?.toEpochDay()
        val plannedDates = content.planEntries.map { LocalDate.ofEpochDay(it.workoutDate) }.toSet()
        val restDays = content.restDays.associateBy { LocalDate.ofEpochDay(it.date) }
        val selectedPlanEntries = if (epochDay == null) {
            emptyList()
        } else {
            content.planEntries
                .filter { it.workoutDate == epochDay }
                .sortedWith(compareBy<PlanEntryEntity> { it.planId }.thenBy { it.itemOrder }.thenBy { it.id })
        }
        val selectedPlanDays = if (epochDay == null) {
            emptyList()
        } else {
            content.planDays.filter { it.date == epochDay }
        }

        CalendarUiState(
            visibleMonth = month,
            selectedDate = date,
            dayVolumes = dayVolumes,
            selectedGroups = selectedGroups,
            selectedTitle = selectedTitle,
            exercises = content.exercises,
            exerciseHistories = histories,
            isLoadingLibrary = seed is SeedState.Loading,
            libraryError = (seed as? SeedState.Failed)?.message,
            plannedDates = plannedDates,
            restDays = restDays,
            selectedPlanEntries = selectedPlanEntries,
            selectedPlanDays = selectedPlanDays,
            selectedRestDay = date?.let { restDays[it] },
            plans = content.plans,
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

    /** 供“今日训练”详情每次打开时回到今天。 */
    fun selectToday() {
        val now = LocalDate.now()
        visibleMonth.value = YearMonth.from(now)
        selectedDate.value = now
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

    fun updateSetRpe(id: Long, rpe: Float?) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateSetRpe(id, rpe)
        }
    }

    fun duplicateSet(setId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.duplicateSet(setId)
        }
    }

    fun updateGroupRestSeconds(group: ExerciseGroup, restSeconds: Int?) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateGroupRestSeconds(date.toEpochDay(), group.exerciseId, restSeconds)
        }
    }

    fun updateGroupRecordType(group: ExerciseGroup, recordType: ExerciseRecordType) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.updateGroupRecordType(date.toEpochDay(), group.exerciseId, recordType)
        }
    }

    fun moveExercise(group: ExerciseGroup, direction: Int) {
        val date = selectedDate.value ?: return
        val groups = uiState.value.selectedGroups
        val index = groups.indexOfFirst { it.exerciseId == group.exerciseId }
        val target = index + direction
        if (index < 0 || target !in groups.indices) return
        val reordered = groups.toMutableList().apply {
            val moved = removeAt(index)
            add(target, moved)
        }
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.reorderExerciseGroups(
                date.toEpochDay(),
                reordered.map { it.exerciseId },
            )
        }
    }

    fun replaceExercise(group: ExerciseGroup, replacement: ExerciseEntity) {
        val date = selectedDate.value ?: return
        if (group.exerciseId == replacement.id) return
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.replaceExercise(
                dateEpochDay = date.toEpochDay(),
                oldExerciseId = group.exerciseId,
                newExerciseId = replacement.id,
                newExerciseName = replacement.name,
            )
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

    fun saveRestDay(date: LocalDate, reason: String, colorHex: String) {
        viewModelScope.launch(Dispatchers.IO) {
            trainingPlanRepository.saveRestDay(date, reason, colorHex)
        }
    }

    fun deleteRestDay(date: LocalDate) {
        viewModelScope.launch(Dispatchers.IO) {
            trainingPlanRepository.deleteRestDay(date)
        }
    }

    fun togglePlanEntryCompleted(entry: PlanEntryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            trainingPlanRepository.togglePlanEntryCompleted(entry.id, !entry.completed)
        }
    }

    /** 手动把某个计划动作名映射到动作库动作；记住别名，并更新已导入的同名计划条目。 */
    fun updatePlanExerciseMapping(entry: PlanEntryEntity, replacement: ExerciseEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            trainingPlanRepository.updateAliasMapping(entry.exerciseName, replacement.id)
        }
    }

    fun fillPlanEntries(date: LocalDate, entries: List<PlanEntryEntity>) {
        if (entries.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            trainingPlanRepository.fillPlanEntriesToWorkout(date.toEpochDay(), entries)
        }
    }
}
