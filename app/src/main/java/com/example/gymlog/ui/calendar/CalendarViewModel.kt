package com.example.gymlog.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.local.DayTitleEntity
import com.example.gymlog.data.local.DayActionOrderEntity
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.ExerciseRecordType
import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.RestDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.TrainingPlanEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.data.plan.reorderedPlanEntryIds
import com.example.gymlog.domain.model.AerobicRecord
import com.example.gymlog.timer.RestTimerStarter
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
    val formalVolume: Double = 0.0,
) {
    val doneSetCount: Int get() = sets.count { it.done }

    val isCompleted: Boolean get() = sets.isNotEmpty() && doneSetCount == sets.size
}

/** 日历格摘要：有记录的日期优先显示当天标题，否则显示去重后的动作名摘要。 */
internal fun summarizeCalendarDays(
    month: YearMonth,
    records: List<WorkoutSetEntity>,
    exercises: List<ExerciseEntity>,
    titles: List<DayTitleEntity>,
): Map<LocalDate, String> {
    val libraryById = exercises.associateBy { it.id }
    val titlesByDate = titles.associateBy { it.date }
    return records
        .filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == month }
        .groupBy { LocalDate.ofEpochDay(it.date) }
        .mapValues { (date, setsForDay) ->
            val title = titlesByDate[date.toEpochDay()]?.title?.takeIf { it.isNotBlank() }
            val actionNames = setsForDay
                .map { libraryById[it.exerciseId]?.shownName ?: it.exerciseName }
                .distinct()
            title ?: actionNames.joinToString(" · ")
        }
}

internal fun summarizeDietCaloriesForMonth(
    month: YearMonth,
    records: List<com.example.gymlog.domain.model.DietRecord>,
): Map<LocalDate, Int> =
    records
        .filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == month }
        .groupBy { LocalDate.ofEpochDay(it.date) }
        .mapValues { (_, recordsForDay) -> recordsForDay.sumOf { it.calories ?: 0 } }

/**
 * 日历格有氧摘要：按日期汇总当月有氧记录的时长与类型。
 * 该 helper 只产出文本摘要；力量记录的 daySummaries 口径保持独立，互不覆盖。
 */
internal fun summarizeAerobicForMonth(
    month: YearMonth,
    records: List<AerobicRecord>,
): Map<LocalDate, String> =
    records
        .filter { YearMonth.from(it.date) == month }
        .groupBy { it.date }
        .mapValues { (_, recordsForDay) ->
            val totalMinutes = recordsForDay.sumOf { it.durationMinutes }
            val typeNames = recordsForDay
                .map { it.type.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val prefix = if (typeNames.size == 1) typeNames.first() else "有氧 ${recordsForDay.size}项"
            "$prefix ${totalMinutes}分"
        }

/** 选中日期只读取当天有氧记录，按 id 稳定排序；与力量训练的 selectedGroups 完全独立。 */
internal fun aerobicRecordsForDate(
    records: List<AerobicRecord>,
    date: LocalDate,
): List<AerobicRecord> =
    records
        .filter { it.date == date }
        .sortedWith(compareBy<AerobicRecord> { it.id })

/** 应用统一拖拽顺序；没有保存顺序的动作保持原展示顺序并排在已排序动作之后。 */
internal fun applyDayActionOrder(
    actions: List<CalendarDayAction>,
    orders: List<DayActionOrderEntity>,
    dateEpochDay: Long?,
): List<CalendarDayAction> {
    if (dateEpochDay == null) return actions
    val orderByKey = orders
        .filter { it.date == dateEpochDay }
        .associate { it.actionKey to it.sortOrder }
    if (orderByKey.isEmpty()) return actions
    return actions.withIndex()
        .sortedWith(
            compareBy<IndexedValue<CalendarDayAction>> {
                orderByKey[it.value.key] ?: Int.MAX_VALUE
            }.thenBy { it.index },
        )
        .map { it.value }
}

data class ExerciseHistorySummary(
    val totalSets: Int,
    val maxWeightKg: Double,
    val estimatedOneRm: Double,
)

/**
 * 日历某天实际展示的一行动作：可以只有计划、只有实际记录，或计划+实际合并。
 * 所有合并、目标文案与进度统计都在 ViewModel 完成，Composable 只负责渲染。
 */
data class CalendarDayAction(
    val key: String,
    val planEntry: PlanEntryEntity? = null,
    val actualGroup: ExerciseGroup? = null,
    val libraryExercise: ExerciseEntity? = null,
    val targetText: String? = null,
    val notes: String? = null,
    val actualSets: Int = 0,
    val actualDone: Int = 0,
    val actualVolume: Double = 0.0,
    val targetSets: Int = 1,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
) {
    /** 动作完成状态完全由组完成推导；有实际组且全部组 done 才算完成。 */
    val isCompleted: Boolean get() = actualSets > 0 && actualDone == actualSets
}

data class ExerciseReplacementPreview(
    val sourceEntry: PlanEntryEntity?,
    val oldExerciseId: Long?,
    val oldExerciseName: String,
    val oldSetCount: Int,
    val targetExercise: ExerciseEntity,
    val planEntriesToUpdate: List<PlanEntryEntity>,
    val currentDateEpochDay: Long,
    val aliasSourceName: String?,
)

data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val dayVolumes: Map<LocalDate, Double> = emptyMap(),
    val daySummaries: Map<LocalDate, String> = emptyMap(),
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
    val selectedDayActions: List<CalendarDayAction> = emptyList(),
    val selectedPlanTitle: String = "",
    val selectedPlanRules: String = "",
    val selectedPlanFocusText: String = "",
    val selectedPlanUnfilledCount: Int = 0,
    val selectedTotalVolume: Double = 0.0,
    val selectedTotalSets: Int = 0,
    val selectedDoneSets: Int = 0,
    val selectedFormalSets: Int = 0,
    val selectedWarmupSets: Int = 0,
    val selectedDropSets: Int = 0,
    val selectedHasRecords: Boolean = false,
    val viewMode: CalendarViewMode = CalendarViewMode.TRAINING,
    val dayDietCalories: Map<LocalDate, Int> = emptyMap(),
    val dayAerobicSummaries: Map<LocalDate, String> = emptyMap(),
    val selectedAerobicRecords: List<AerobicRecord> = emptyList(),
    val replacementPreview: ExerciseReplacementPreview? = null,
    val replacementError: String? = null,
    val planActionDate: LocalDate? = null,
    val openDayDetailRequest: LocalDate? = null,
)

private data class ReplacementUi(
    val preview: ExerciseReplacementPreview?,
    val error: String?,
)

private data class CalendarSelectionUi(
    val selectedDate: LocalDate?,
    val planActionDate: LocalDate?,
    val openDayDetailRequest: LocalDate?,
)

enum class CalendarViewMode {
    TRAINING,
    DIET,
}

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
    val dayActionOrders: List<DayActionOrderEntity>,
)

private data class CalendarBaseContent(
    val records: List<WorkoutSetEntity>,
    val exercises: List<ExerciseEntity>,
    val titles: List<DayTitleEntity>,
    val settings: List<ExerciseDaySettingEntity>,
    val dayActionOrders: List<DayActionOrderEntity>,
)

private data class CalendarPlanContent(
    val entries: List<PlanEntryEntity>,
    val days: List<PlanDayEntity>,
    val plans: List<TrainingPlanEntity>,
    val restDays: List<RestDayEntity>,
)

private data class CalendarDietContent(
    val content: CalendarContent,
    val viewMode: CalendarViewMode,
    val dietRecords: List<com.example.gymlog.domain.model.DietRecord>,
    val aerobicRecords: List<AerobicRecord>,
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val workoutRepository = GymLogRepositories.workout(application)
    private val trainingPlanRepository = GymLogRepositories.trainingPlan(application)
    private val dayTitleRepository = GymLogRepositories.dayTitle(application)
    private val daySettingRepository = GymLogRepositories.exerciseDaySettings(application)
    private val restTimerStarter = RestTimerStarter(application)
    private val dietRepository = GymLogRepositories.diet(application)
    private val aerobicRepository = GymLogRepositories.aerobic(application)

    private val visibleMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    private val seedState = MutableStateFlow<SeedState>(SeedState.Loading)
    private val viewModeFlow = MutableStateFlow(CalendarViewMode.TRAINING)
    private val replacementPreviewFlow = MutableStateFlow<ExerciseReplacementPreview?>(null)
    private val replacementErrorFlow = MutableStateFlow<String?>(null)
    private val planActionDateFlow = MutableStateFlow<LocalDate?>(null)
    private val openDayDetailRequestFlow = MutableStateFlow<LocalDate?>(null)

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
        dayTitleRepository.all,
        daySettingRepository.all,
        workoutRepository.dayActionOrders,
    ) { records, exercises, titles, settings, dayActionOrders ->
        CalendarBaseContent(records, exercises, titles, settings, dayActionOrders)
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
            dayActionOrders = base.dayActionOrders,
        )
    }

    private val displayFlow = combine(
        contentFlow,
        viewModeFlow,
        dietRepository.observeAll(),
        aerobicRepository.observeAll(),
    ) { content, mode, dietRecords, aerobicRecords ->
        CalendarDietContent(
            content = content,
            viewMode = mode,
            dietRecords = dietRecords,
            aerobicRecords = aerobicRecords,
        )
    }

    private val replacementUiFlow = combine(
        replacementPreviewFlow,
        replacementErrorFlow,
    ) { preview, error -> ReplacementUi(preview = preview, error = error) }

    private val selectionUiFlow = combine(
        selectedDate,
        planActionDateFlow,
        openDayDetailRequestFlow,
    ) { date, planActionDate, request ->
        CalendarSelectionUi(
            selectedDate = date,
            planActionDate = planActionDate,
            openDayDetailRequest = request,
        )
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        displayFlow,
        visibleMonth,
        selectionUiFlow,
        seedState,
        replacementUiFlow,
    ) { display, month, selection, seed, replacement ->
        val date = selection.selectedDate
        val content = display.content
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
        val daySummaries = summarizeCalendarDays(month, records, content.exercises, content.titles)
        val dayDietCalories = summarizeDietCaloriesForMonth(month, display.dietRecords)
        val dayAerobicSummaries = summarizeAerobicForMonth(month, display.aerobicRecords)
        val selectedAerobicRecords = if (date == null) {
            emptyList()
        } else {
            aerobicRecordsForDate(display.aerobicRecords, date)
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
                        formalVolume = orderedSets
                            .filter { it.setType == SetType.DEFAULT }
                            .sumOf { it.weightKg * it.reps },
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
        val selectedAllSets = selectedGroups.flatMap { it.sets }
        val selectedTotalVolume = selectedAllSets
            .filter { it.setType == SetType.DEFAULT }
            .sumOf { it.weightKg * it.reps }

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
        val selectedPlans = content.plans.filter { plan ->
            selectedPlanEntries.any { it.planId == plan.id }
        }
        val selectedPlanTitle = when {
            selectedPlans.isNotEmpty() -> selectedPlans.joinToString(" / ") { it.name }
            else -> selectedPlanEntries.firstOrNull()?.planName.orEmpty()
        }
        val selectedPlanRules = selectedPlans.mapNotNull { plan ->
            plan.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                if (selectedPlans.size > 1) "【${plan.name}】\n$notes" else notes
            }
        }.joinToString("\n\n")
        val selectedPlanFocusText = selectedPlanDays.flatMap { day ->
            listOfNotNull(
                day.focus?.takeIf { it.isNotBlank() }?.let { "训练重点：$it" },
                day.notes?.takeIf { it.isNotBlank() }?.let { "备注：$it" },
            )
        }.distinct().joinToString("\n")
        val exercisesById = content.exercises.associateBy { it.id }
        val actualByExerciseId = selectedGroups.associateBy { it.exerciseId }
        val groupIndexById = selectedGroups.withIndex().associate { it.value.exerciseId to it.index }
        val actualByName = selectedGroups.associateBy {
            PlanTextParsing.normalizeName(it.exerciseName)
        }
        val usedActualIds = mutableSetOf<Long>()
        val rawSelectedDayActions = buildList {
            for (entry in selectedPlanEntries) {
                val samePlanEntries = selectedPlanEntries.filter { it.planId == entry.planId }
                val planIndex = samePlanEntries.indexOfFirst { it.id == entry.id }
                val actual = entry.exerciseId?.let { actualByExerciseId[it] }
                    ?: actualByName[PlanTextParsing.normalizeName(entry.exerciseName)]
                if (actual != null) usedActualIds += actual.exerciseId
                val sets = actual?.sets.orEmpty()
                val groupIndex = actual?.let { groupIndexById[it.exerciseId] }
                val libraryExercise = entry.exerciseId?.let { exercisesById[it] }
                    ?: actual?.let { exercisesById[it.exerciseId] }
                add(
                    CalendarDayAction(
                        key = "plan-${entry.id}",
                        planEntry = entry,
                        actualGroup = actual,
                        libraryExercise = libraryExercise,
                        targetText = planTargetText(entry),
                        notes = entry.notes,
                        actualSets = sets.size,
                        actualDone = sets.count { it.done },
                        actualVolume = sets
                            .filter { it.setType == SetType.DEFAULT }
                            .sumOf { it.weightKg * it.reps },
                        targetSets = (entry.targetSets ?: sets.size).coerceAtLeast(1),
                        canMoveUp = planIndex > 0,
                        canMoveDown = planIndex >= 0 && planIndex < samePlanEntries.lastIndex,
                    ),
                )
            }
            val unplannedGroups = selectedGroups.filter { it.exerciseId !in usedActualIds }
            for ((unplannedIndex, group) in unplannedGroups.withIndex()) {
                val sets = group.sets
                add(
                    CalendarDayAction(
                        key = "actual-${group.exerciseId}",
                        actualGroup = group,
                        libraryExercise = exercisesById[group.exerciseId],
                        actualSets = sets.size,
                        actualDone = sets.count { it.done },
                        actualVolume = sets
                            .filter { it.setType == SetType.DEFAULT }
                            .sumOf { it.weightKg * it.reps },
                        targetSets = sets.size.coerceAtLeast(1),
                        canMoveUp = unplannedIndex > 0,
                        canMoveDown = unplannedIndex < unplannedGroups.lastIndex,
                    ),
                )
            }
        }
        val selectedDayActions = applyDayActionOrder(
            actions = rawSelectedDayActions,
            orders = content.dayActionOrders,
            dateEpochDay = date?.toEpochDay(),
        )
        val selectedPlanUnfilledCount = selectedDayActions.count {
            it.planEntry != null && it.actualGroup == null
        }

        CalendarUiState(
            visibleMonth = month,
            selectedDate = date,
            dayVolumes = dayVolumes,
            daySummaries = daySummaries,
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
            selectedDayActions = selectedDayActions,
            selectedPlanTitle = selectedPlanTitle,
            selectedPlanRules = selectedPlanRules,
            selectedPlanFocusText = selectedPlanFocusText,
            selectedPlanUnfilledCount = selectedPlanUnfilledCount,
            selectedTotalVolume = selectedTotalVolume,
            selectedTotalSets = selectedAllSets.size,
            selectedDoneSets = selectedAllSets.count { it.done },
            selectedFormalSets = selectedAllSets.count { it.setType == SetType.DEFAULT },
            selectedWarmupSets = selectedAllSets.count { it.setType == SetType.WARMUP },
            selectedDropSets = selectedAllSets.count { it.setType == SetType.DROP },
            selectedHasRecords = selectedAllSets.isNotEmpty(),
            viewMode = display.viewMode,
            dayDietCalories = dayDietCalories,
            dayAerobicSummaries = dayAerobicSummaries,
            selectedAerobicRecords = selectedAerobicRecords,
            replacementPreview = replacement.preview,
            replacementError = replacement.error,
            planActionDate = selection.planActionDate,
            openDayDetailRequest = selection.openDayDetailRequest,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun showPreviousMonth() {
        visibleMonth.value = visibleMonth.value.minusMonths(1)
        selectedDate.value = null
        planActionDateFlow.value = null
    }

    fun showNextMonth() {
        visibleMonth.value = visibleMonth.value.plusMonths(1)
        selectedDate.value = null
        planActionDateFlow.value = null
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    /**
     * 日历训练视图点击日期：
     * - 有计划：选中日期并在底部显示当天计划操作栏，不直接进入详情；
     * - 无计划：保持原逻辑，发出一次性请求进入原空状态详情页。
     */
    fun selectCalendarDay(date: LocalDate) {
        selectedDate.value = date
        openDayDetailRequestFlow.value = null
        if (date in uiState.value.plannedDates) {
            planActionDateFlow.value = date
        } else {
            planActionDateFlow.value = null
            openDayDetailRequestFlow.value = date
        }
    }

    fun consumeOpenDayDetailRequest() {
        openDayDetailRequestFlow.value = null
    }

    /** 复制整天计划到目标日期；仅修改计划表，不覆盖实际训练记录。 */
    fun copyDayPlan(sourceDate: LocalDate, targetDate: LocalDate) {
        if (sourceDate == targetDate) {
            replacementErrorFlow.value = "目标日期不能与来源日期相同"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                trainingPlanRepository.copyDayPlan(
                    sourceDateEpochDay = sourceDate.toEpochDay(),
                    targetDateEpochDay = targetDate.toEpochDay(),
                )
            }.onFailure { failure ->
                replacementErrorFlow.value = failure.message ?: "复制计划失败"
            }
        }
    }

    /** 删除某天整组计划；仅修改计划表，实际训练记录不受影响。 */
    fun deleteDayPlan(date: LocalDate) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                trainingPlanRepository.deleteDayPlan(date.toEpochDay())
            }.onSuccess {
                if (planActionDateFlow.value == date) {
                    planActionDateFlow.value = null
                }
            }.onFailure { failure ->
                replacementErrorFlow.value = failure.message ?: "删除计划失败"
            }
        }
    }

    fun selectViewMode(mode: CalendarViewMode) {
        viewModeFlow.value = mode
        if (mode != CalendarViewMode.TRAINING) {
            planActionDateFlow.value = null
        }
    }

    /** 供“今日训练”详情每次打开时回到今天。 */
    fun selectToday() {
        val now = LocalDate.now()
        visibleMonth.value = YearMonth.from(now)
        selectedDate.value = now
        planActionDateFlow.value = null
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

    /**
     * 打勾/取消打勾的业务规则：只有从未完成变为完成时启动组间休息倒计时；
     * 取消打勾不启动、不重置计时。倒计时实际状态仍由 RestTimerService/Controller 持有。
     */
    fun toggleSetDone(set: WorkoutSetEntity, restSecondsOverride: Int? = null) {
        val done = !set.done
        viewModelScope.launch {
            workoutRepository.updateSetDone(set.id, done)
            if (done) restTimerStarter.start(restSecondsOverride)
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

    /** 长按排序对话框的上移/下移：计划条目调计划顺序，未入计划的训练动作调实际卡片顺序。 */
    fun moveDayAction(action: CalendarDayAction, direction: Int) {
        val date = selectedDate.value ?: return
        val state = uiState.value
        val planEntry = action.planEntry
        if (planEntry != null) {
            val orderedIds = reorderedPlanEntryIds(
                entries = state.selectedPlanEntries,
                planId = planEntry.planId,
                entryId = planEntry.id,
                direction = direction,
            ) ?: return
            viewModelScope.launch(Dispatchers.IO) {
                trainingPlanRepository.reorderPlanEntries(
                    dateEpochDay = date.toEpochDay(),
                    planId = planEntry.planId,
                    orderedEntryIds = orderedIds,
                )
            }
            return
        }
        val group = action.actualGroup ?: return
        val plannedActualIds = state.selectedDayActions
            .filter { it.planEntry != null && it.actualGroup != null }
            .mapNotNull { it.actualGroup?.exerciseId }
            .toSet()
        val unplannedGroups = state.selectedGroups.filter { it.exerciseId !in plannedActualIds }
        val index = unplannedGroups.indexOfFirst { it.exerciseId == group.exerciseId }
        val target = index + direction
        if (index < 0 || target !in unplannedGroups.indices) return
        val reorderedUnplanned = unplannedGroups.toMutableList().apply {
            val moved = removeAt(index)
            add(target, moved)
        }
        val iterator = reorderedUnplanned.iterator()
        val newOrder = state.selectedGroups.map { current ->
            if (current.exerciseId in plannedActualIds) current.exerciseId else iterator.next().exerciseId
        }
        viewModelScope.launch(Dispatchers.IO) {
            workoutRepository.reorderExerciseGroups(date.toEpochDay(), newOrder)
        }
    }

    /** 保存拖拽排序后的全部当天动作顺序（计划条目 + 未入计划实际动作统一顺序）。 */
    fun reorderDayActions(orderedActionKeys: List<String>) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                workoutRepository.replaceDayActionOrder(date.toEpochDay(), orderedActionKeys)
            }.onFailure { failure ->
                replacementErrorFlow.value = failure.message ?: "保存排序失败"
            }
        }
    }

    /** 动作卡片滑动删除：计划条目仅删当天条目，实际组删除该动作当天全部组。 */
    fun deleteDayAction(action: CalendarDayAction) {
        val date = selectedDate.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (action.planEntry != null) {
                    trainingPlanRepository.deletePlanEntry(action.planEntry.id)
                }
                if (action.actualGroup != null) {
                    workoutRepository.deleteExerciseSets(
                        dateEpochDay = date.toEpochDay(),
                        exerciseId = action.actualGroup.exerciseId,
                    )
                }
            }.onFailure { failure ->
                replacementErrorFlow.value = failure.message ?: "删除动作失败"
            }
        }
    }

    /**
     * 选择新动作后先生成替换预览，等待用户确认；不立即修改实际记录或计划。
     */
    fun requestReplaceAction(
        planEntry: PlanEntryEntity?,
        group: ExerciseGroup?,
        targetExercise: ExerciseEntity,
    ) {
        val date = selectedDate.value ?: return
        if (planEntry == null && group == null) return
        val state = uiState.value
        val oldExerciseName = when {
            group != null -> state.exercises.firstOrNull { it.id == group.exerciseId }?.shownName
                ?: group.exerciseName
            planEntry != null -> planEntry.exerciseName
            else -> ""
        }
        val oldExerciseId = group?.exerciseId ?: planEntry?.exerciseId
        val aliasSourceName = planEntry?.exerciseName ?: group?.exerciseName
        replacementErrorFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val targets = trainingPlanRepository.findPlanReplacementTargets(
                    sourceEntry = planEntry,
                    oldExerciseId = oldExerciseId,
                )
                ExerciseReplacementPreview(
                    sourceEntry = planEntry,
                    oldExerciseId = oldExerciseId,
                    oldExerciseName = oldExerciseName,
                    oldSetCount = group?.sets?.size ?: 0,
                    targetExercise = targetExercise,
                    planEntriesToUpdate = targets,
                    currentDateEpochDay = date.toEpochDay(),
                    aliasSourceName = aliasSourceName,
                )
            }.onSuccess { preview ->
                replacementPreviewFlow.value = preview
            }.onFailure { failure ->
                replacementErrorFlow.value = failure.message ?: "读取替换预览失败"
            }
        }
    }

    fun dismissReplacementPreview() {
        replacementPreviewFlow.value = null
        replacementErrorFlow.value = null
    }

    fun clearReplacementError() {
        replacementErrorFlow.value = null
    }

    fun confirmReplacement() {
        val preview = replacementPreviewFlow.value ?: return
        replacementPreviewFlow.value = null
        replacementErrorFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (preview.oldSetCount > 0 && preview.oldExerciseId != null) {
                    workoutRepository.replaceExercise(
                        dateEpochDay = preview.currentDateEpochDay,
                        oldExerciseId = preview.oldExerciseId,
                        newExerciseId = preview.targetExercise.id,
                        newExerciseName = preview.targetExercise.name,
                    )
                }
                if (preview.planEntriesToUpdate.isNotEmpty() || !preview.aliasSourceName.isNullOrBlank()) {
                    trainingPlanRepository.applyPlanReplacement(
                        entriesToUpdate = preview.planEntriesToUpdate,
                        targetExercise = preview.targetExercise,
                        aliasSourceName = preview.aliasSourceName,
                    )
                }
            }.onFailure { failure ->
                replacementErrorFlow.value = failure.message ?: "替换动作失败"
            }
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
            dayTitleRepository.upsert(date.toEpochDay(), trimmed)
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

private fun planTargetText(entry: PlanEntryEntity): String {
    val core = entry.targetRaw?.takeIf { it.isNotBlank() } ?: run {
        val parts = mutableListOf<String>()
        entry.targetSets?.let { parts.add("$it 组") }
        entry.targetReps?.let { reps ->
            parts.add(
                if (entry.targetRepsMax != null) "$reps–${entry.targetRepsMax} 次" else "$reps 次",
            )
        }
        entry.targetDurationSeconds?.let { parts.add("$it 秒") }
        entry.targetDistanceMeters?.let { parts.add("$it 米") }
        parts.joinToString(" × ").ifBlank { "按计划" }
    }
    val weight = entry.targetWeightText?.takeIf { it.isNotBlank() }
    return buildString {
        append(core)
        if (weight != null) append(" · ").append(weight)
    }
}
