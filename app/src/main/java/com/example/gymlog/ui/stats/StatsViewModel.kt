package com.example.gymlog.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.DateRange
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.data.PeriodAggregate
import com.example.gymlog.data.StatsCalculator
import com.example.gymlog.data.StatsInsightBuilder
import com.example.gymlog.data.MuscleGroupCount
import com.example.gymlog.data.StatsMuscleClassifier
import com.example.gymlog.data.StatsMuscleRegion
import com.example.gymlog.data.StatsPeriod
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import com.example.gymlog.data.ExercisePerformance
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.model.calculateDietDailyAverages
import com.example.gymlog.domain.model.AerobicStats
import com.example.gymlog.domain.model.StatsCategorySetting
import com.example.gymlog.domain.model.StatsTrainingMode
import com.example.gymlog.domain.model.resolveVisibleCategoryOrder
import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightRecord
import com.example.gymlog.domain.model.WaterDailyPoint
import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.usecase.GetDietMacroSummaryUseCase
import com.example.gymlog.domain.usecase.ObserveDietNutritionTrendUseCase
import com.example.gymlog.domain.usecase.ObserveLatestWeightUseCase
import com.example.gymlog.domain.usecase.ObserveWeightCurveUseCase
import com.example.gymlog.domain.usecase.ObserveAerobicStatsUseCase
import com.example.gymlog.domain.usecase.ObserveWaterTrendUseCase
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AerobicTrendMetric {
    DURATION,
    COUNT,
}

data class StatsDietUiState(
    val totals: DietMacroTotals = DietMacroTotals(),
    val previousTotals: DietMacroTotals = DietMacroTotals(),
    val dailyCaloriesAverage: Double = 0.0,
    val dailyProteinAverageGrams: Double = 0.0,
    val dailyFatAverageGrams: Double = 0.0,
    val dailyCarbsAverageGrams: Double = 0.0,
    val trend: List<DietDailyTotal> = emptyList(),
    val recordedDays: Int = 0,
    val waterTotalMl: Int = 0,
    val waterRecordedDays: Int = 0,
    val waterDailyAverageMl: Double = 0.0,
    val waterTrend: List<WaterDailyPoint> = emptyList(),
)

data class StatsWeightUiState(
    val points: List<WeightCurvePoint> = emptyList(),
    val latestWeightKg: Double? = null,
    val latestDate: LocalDate? = null,
    val rangeChangeKg: Double? = null,
)

data class MuscleSelectionUi(
    val region: StatsMuscleRegion,
    val name: String,
    val sets: Int,
    val volumeKg: Double,
    val exerciseNames: List<String>,
    val fromPrimary: Boolean,
)

enum class StatsMuscleFocus {
    PRIMARY,
    ASSISTANCE,
}

enum class StatsPerformanceMetric {
    ONE_RM,
    MAX_WEIGHT,
}

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    val range: DateRange = StatsCalculator.rangeFor(StatsPeriod.WEEK, LocalDate.now()),
    val previousRange: DateRange = StatsCalculator.previousRange(
        StatsPeriod.WEEK,
        StatsCalculator.rangeFor(StatsPeriod.WEEK, LocalDate.now()),
    ),
    val customStart: LocalDate? = null,
    val customEnd: LocalDate? = null,
    val current: PeriodAggregate = PeriodAggregate(),
    val previous: PeriodAggregate = PeriodAggregate(),
    val libraryExercises: List<ExerciseEntity> = emptyList(),
    val insightTitle: String = "",
    val trainingMode: StatsTrainingMode = StatsTrainingMode.STRENGTH,
    val muscleFocus: StatsMuscleFocus = StatsMuscleFocus.PRIMARY,
    val performanceMetric: StatsPerformanceMetric = StatsPerformanceMetric.ONE_RM,
    val focusExercises: List<FocusExerciseUi> = emptyList(),
    val focusSearchQuery: String = "",
    val focusSearchResults: List<ExerciseEntity> = emptyList(),
    val diet: StatsDietUiState = StatsDietUiState(),
    val selectedDietNutrient: DietNutrient? = null,
    val weight: StatsWeightUiState = StatsWeightUiState(),
    val aerobic: AerobicStats = AerobicStats(),
    val aerobicTrendMetric: AerobicTrendMetric = AerobicTrendMetric.DURATION,
    val visibleCategories: List<StatsTrainingMode> = StatsTrainingMode.entries,
    val selectedMuscleRegion: StatsMuscleRegion? = null,
    val selectedMuscle: MuscleSelectionUi? = null,
)

data class FocusExerciseUi(
    val exerciseId: Long,
    val exercise: ExerciseEntity,
    val current: ExercisePerformance?,
    val previous: ExercisePerformance?,
)

private data class StatsInputs(
    val records: List<WorkoutSetEntity>,
    val exercises: List<ExerciseEntity>,
    val sessions: List<WorkoutSessionEntity>,
)

private data class StatsOptions(
    val trainingMode: StatsTrainingMode,
    val muscleFocus: StatsMuscleFocus,
    val performanceMetric: StatsPerformanceMetric,
    val focusSearchQuery: String,
    val aerobicTrendMetric: AerobicTrendMetric,
)

private data class StatsPresentation(
    val options: StatsOptions,
    val focusIds: List<Long>,
    val diet: StatsDietUiState = StatsDietUiState(),
    val weight: StatsWeightUiState = StatsWeightUiState(),
    val aerobic: AerobicStats = AerobicStats(),
    val categorySettings: List<StatsCategorySetting> = emptyList(),
    val selectedDietNutrient: DietNutrient? = null,
    val selectedMuscleRegion: StatsMuscleRegion? = null,
)

private data class StatsWaterUi(
    val trend: List<WaterDailyPoint> = emptyList(),
    val summary: WaterRangeSummary = WaterRangeSummary(),
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val workoutRepository = GymLogRepositories.workout(application)
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val sessionRepository = GymLogRepositories.workoutSessions(application)
    private val statsFocusRepository = GymLogRepositories.statsFocus(application)
    private val dietRepository = GymLogRepositories.diet(application)
    private val waterRepository = GymLogRepositories.water(application)
    private val getDietMacroSummary = GetDietMacroSummaryUseCase(dietRepository)
    private val observeDietNutritionTrend = ObserveDietNutritionTrendUseCase(dietRepository)
    private val weightRepository = GymLogRepositories.weight(application)
    private val observeWeightCurve = ObserveWeightCurveUseCase(weightRepository)
    private val observeLatestWeight = ObserveLatestWeightUseCase(weightRepository)
    private val aerobicRepository = GymLogRepositories.aerobic(application)
    private val observeAerobicStats = ObserveAerobicStatsUseCase(aerobicRepository)
    private val observeWaterTrend = ObserveWaterTrendUseCase(waterRepository)
    private val statsCategoryRepository = GymLogRepositories.statsCategories(application)

    private val today = LocalDate.now()
    private val anchorDateFlow = MutableStateFlow(today)
    private val periodFlow = MutableStateFlow(StatsPeriod.WEEK)
    private val customRangeFlow = MutableStateFlow<DateRange?>(null)
    private val trainingModeFlow = MutableStateFlow(StatsTrainingMode.STRENGTH)
    private val muscleFocusFlow = MutableStateFlow(StatsMuscleFocus.PRIMARY)
    private val selectedMuscleRegionFlow = MutableStateFlow<StatsMuscleRegion?>(null)
    private val performanceMetricFlow = MutableStateFlow(StatsPerformanceMetric.ONE_RM)
    private val focusSearchQueryFlow = MutableStateFlow("")
    private val selectedDietNutrientFlow = MutableStateFlow<DietNutrient?>(null)
    private val aerobicTrendMetricFlow = MutableStateFlow(AerobicTrendMetric.DURATION)

    /**
     * 分类设置唯一上游（含隐藏项，供排序与显隐共用）：
     * 观察到的设置永远经过 normalize，新分类自动追加到末尾并默认可见。
     */
    private val categorySettingsFlow = statsCategoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 保存后等 Room 回写期间的乐观可见分类顺序；不决定有哪些分类，只决定先后。 */
    private val pendingVisibleCategoryOrder = MutableStateFlow<List<StatsTrainingMode>?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { exerciseRepository.seedIfNeeded() }
            runCatching { initializeDefaultFocusExercises() }
            runCatching { statsCategoryRepository.ensureDefaults() }
        }
        viewModelScope.launch {
            categorySettingsFlow.collect { settings ->
                val pending = pendingVisibleCategoryOrder.value
                if (pending != null && resolveVisibleCategoryOrder(settings) == pending) {
                    pendingVisibleCategoryOrder.value = null
                }
            }
        }
    }

    private suspend fun initializeDefaultFocusExercises() {
        val app = getApplication<Application>()
        if (GymLogSettings.statsFocusInitialized(app)) return
        val exercises = exerciseRepository.getAllEnriched()
        val defaultIds = resolveDefaultFocusExerciseIds(exercises)
        if (defaultIds.isNotEmpty()) {
            statsFocusRepository.replaceFocusExercises(defaultIds)
        }
        GymLogSettings.setStatsFocusInitialized(app, true)
    }

    private val inputsFlow = combine(
        workoutRepository.records,
        exerciseRepository.exercises,
        sessionRepository.sessions,
    ) { records, exercises, sessions ->
        StatsInputs(records, exercises, sessions)
    }

    private val optionsFlow = combine(
        trainingModeFlow,
        muscleFocusFlow,
        performanceMetricFlow,
        focusSearchQueryFlow,
        aerobicTrendMetricFlow,
    ) { trainingMode, muscleFocus, performanceMetric, focusSearchQuery, aerobicTrendMetric ->
        StatsOptions(
            trainingMode = trainingMode,
            muscleFocus = muscleFocus,
            performanceMetric = performanceMetric,
            focusSearchQuery = focusSearchQuery,
            aerobicTrendMetric = aerobicTrendMetric,
        )
    }

    private data class StatsRangeSpec(
        val range: DateRange,
        val previousRange: DateRange,
    )

    private val rangeSpecFlow = combine(
        periodFlow,
        anchorDateFlow,
        customRangeFlow,
    ) { period, anchorDate, customRange ->
        val range = StatsCalculator.rangeFor(period, anchorDate, customRange)
        StatsRangeSpec(
            range = range,
            previousRange = StatsCalculator.previousRange(period, range),
        )
    }

    private val waterUiFlow: Flow<StatsWaterUi> = rangeSpecFlow.flatMapLatest { spec ->
        combine(
            observeWaterTrend(
                spec.range.start.toEpochDay(),
                spec.range.end.toEpochDay(),
            ),
            waterRepository.observeRangeSummary(
                spec.range.start.toEpochDay(),
                spec.range.end.toEpochDay(),
            ),
        ) { trend, summary ->
            StatsWaterUi(trend = trend, summary = summary)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dietUiFlow: Flow<StatsDietUiState> = rangeSpecFlow.flatMapLatest { spec ->
        combine(
            observeDietNutritionTrend(
                spec.range.start.toEpochDay(),
                spec.range.end.toEpochDay(),
            ),
            flow {
                emit(
                    getDietMacroSummary.range(
                        spec.range.start.toEpochDay(),
                        spec.range.end.toEpochDay(),
                    ),
                )
            },
            flow {
                emit(
                    getDietMacroSummary.range(
                        spec.previousRange.start.toEpochDay(),
                        spec.previousRange.end.toEpochDay(),
                    ),
                )
            },
            waterUiFlow,
        ) { trend, totals, previousTotals, water ->
            val recordedTrend = trend.filter { it.hasRecords }
            val averages = calculateDietDailyAverages(totals, recordedTrend.size)
            StatsDietUiState(
                totals = totals,
                previousTotals = previousTotals,
                dailyCaloriesAverage = averages.calories,
                dailyProteinAverageGrams = averages.proteinGrams,
                dailyFatAverageGrams = averages.fatGrams,
                dailyCarbsAverageGrams = averages.carbsGrams,
                trend = recordedTrend,
                recordedDays = recordedTrend.size,
                waterTotalMl = water.summary.totalMl,
                waterRecordedDays = water.summary.recordedDays,
                waterDailyAverageMl = water.summary.dailyAverageMl,
                waterTrend = water.trend,
            )
        }
    }

    private val weightUiFlow: Flow<StatsWeightUiState> = rangeSpecFlow.flatMapLatest { spec ->
        combine(
            observeWeightCurve(spec.range.start, spec.range.end),
            observeLatestWeight(),
        ) { points, latest ->
            buildStatsWeightUiState(points, latest)
        }
    }

    private val aerobicUiFlow: Flow<AerobicStats> = rangeSpecFlow.flatMapLatest { spec ->
        observeAerobicStats(spec.range.start, spec.range.end)
    }

    private val basePresentationFlow = combine(
        optionsFlow,
        statsFocusRepository.observeFocusExerciseIds(),
        categorySettingsFlow,
        selectedDietNutrientFlow,
    ) { options, focusIds, categorySettings, selectedDietNutrient ->
        StatsPresentation(
            options = options,
            focusIds = focusIds,
            categorySettings = categorySettings,
            selectedDietNutrient = selectedDietNutrient,
        )
    }

    private val presentationFlow = combine(
        basePresentationFlow,
        dietUiFlow,
        weightUiFlow,
        aerobicUiFlow,
        selectedMuscleRegionFlow,
    ) { presentation, diet, weight, aerobic, selectedMuscleRegion ->
        presentation.copy(
            diet = diet,
            weight = weight,
            aerobic = aerobic,
            selectedMuscleRegion = selectedMuscleRegion,
        )
    }

    /** 分类顺序 = 持久化可见分类的完整清单（必要时叠加乐观顺序），显隐与新增项都从全量设置推导。 */
    private val presentationWithCategoryOrderFlow = combine(
        presentationFlow,
        pendingVisibleCategoryOrder,
    ) { presentation, pending ->
        val visibleCategories = resolveVisibleCategoryOrder(presentation.categorySettings, pending)
        presentation to visibleCategories
    }

    val uiState: StateFlow<StatsUiState> = combine(
        inputsFlow,
        periodFlow,
        customRangeFlow,
        anchorDateFlow,
        presentationWithCategoryOrderFlow,
    ) { inputs, period, customRange, anchorDate, presentationWithCategories ->
        val (presentation, visibleCategories) = presentationWithCategories
        val range = StatsCalculator.rangeFor(period, anchorDate, customRange)
        val previousRange = StatsCalculator.previousRange(period, range)
        val current = localize(
            StatsCalculator.calculate(inputs.records, inputs.exercises, range, inputs.sessions),
            inputs.exercises,
        )
        val previous = localize(
            StatsCalculator.calculate(inputs.records, inputs.exercises, previousRange, inputs.sessions),
            inputs.exercises,
        )
        val effectiveMode = presentation.options.trainingMode.takeIf { it in visibleCategories }
            ?: visibleCategories.firstOrNull()
            ?: presentation.options.trainingMode
        StatsUiState(
            period = period,
            range = range,
            previousRange = previousRange,
            customStart = customRange?.start,
            customEnd = customRange?.end,
            current = current,
            previous = previous,
            libraryExercises = inputs.exercises,
            insightTitle = StatsInsightBuilder.build(current, previous),
            trainingMode = effectiveMode,
            muscleFocus = presentation.options.muscleFocus,
            performanceMetric = presentation.options.performanceMetric,
            focusExercises = buildFocusExercises(
                focusIds = presentation.focusIds,
                exercises = inputs.exercises,
                current = current,
                previous = previous,
            ),
            focusSearchQuery = presentation.options.focusSearchQuery,
            focusSearchResults = buildFocusSearchResults(
                exercises = inputs.exercises,
                focusIds = presentation.focusIds,
                query = presentation.options.focusSearchQuery,
            ),
            diet = presentation.diet,
            selectedDietNutrient = presentation.selectedDietNutrient,
            weight = presentation.weight,
            aerobic = presentation.aerobic,
            aerobicTrendMetric = presentation.options.aerobicTrendMetric,
            visibleCategories = visibleCategories,
            selectedMuscleRegion = presentation.selectedMuscleRegion,
            selectedMuscle = buildMuscleSelectionUi(
                region = presentation.selectedMuscleRegion,
                groups = if (presentation.options.muscleFocus == StatsMuscleFocus.PRIMARY) {
                    current.muscleGroups
                } else {
                    current.assistanceMuscleGroups
                },
                primary = presentation.options.muscleFocus == StatsMuscleFocus.PRIMARY,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(
            range = StatsCalculator.rangeFor(StatsPeriod.WEEK, today),
        ),
    )

    fun selectPeriod(period: StatsPeriod) {
        if (period != StatsPeriod.CUSTOM) {
            periodFlow.value = period
        }
    }

    fun setCustomRange(start: LocalDate, end: LocalDate) {
        if (end.isBefore(start)) return
        customRangeFlow.value = DateRange(start, end)
        anchorDateFlow.value = start
        periodFlow.value = StatsPeriod.CUSTOM
    }

    fun setTrainingMode(mode: StatsTrainingMode) {
        trainingModeFlow.value = mode
        if (mode != StatsTrainingMode.DIET) {
            selectedDietNutrientFlow.value = null
        }
    }

    fun setMuscleFocus(focus: StatsMuscleFocus) {
        muscleFocusFlow.value = focus
    }

    fun selectMuscleRegion(region: StatsMuscleRegion?) {
        val current = selectedMuscleRegionFlow.value
        selectedMuscleRegionFlow.value = if (region != null && region == current) null else region
    }

    fun setPerformanceMetric(metric: StatsPerformanceMetric) {
        performanceMetricFlow.value = metric
    }

    /** 点击总曲线图例或曲线：仅宏量营养素可选中，同一指标再次点击或空白点击由 UI 传入 null 恢复。 */
    fun toggleSelectedDietNutrient(nutrient: DietNutrient?) {
        val current = selectedDietNutrientFlow.value
        selectedDietNutrientFlow.value = if (nutrient != null && nutrient == current) null else nutrient
    }

    fun setAerobicTrendMetric(metric: AerobicTrendMetric) {
        aerobicTrendMetricFlow.value = metric
    }

    /**
     * 排序模式点保存：只调整可见分类先后，先乐观更新避免闪回，再交给 Repository 持久化；
     * 隐藏分类与显隐状态完全不动；写入失败回退到持久化顺序。
     */
    fun reorderVisibleStatsCategories(orderedVisible: List<StatsTrainingMode>) {
        val current = resolveVisibleCategoryOrder(
            categorySettingsFlow.value,
            pendingVisibleCategoryOrder.value,
        )
        if (current.isEmpty()) return
        val requested = orderedVisible.filter { it in current }.distinct()
        if (requested.isEmpty()) return
        val normalized = requested + current.filter { it !in requested }
        if (normalized == current) return
        pendingVisibleCategoryOrder.value = normalized
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { statsCategoryRepository.reorderVisible(normalized) }
                .onFailure {
                    if (pendingVisibleCategoryOrder.value == normalized) {
                        pendingVisibleCategoryOrder.value = null
                    }
                }
        }
    }

    /** 隐藏分类只走原有显隐开关逻辑，从可见顺序里移除由持久化设置驱动，不删除任何数据。 */
    fun hideStatsCategory(mode: StatsTrainingMode) {
        pendingVisibleCategoryOrder.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { statsCategoryRepository.setVisible(mode, false) }
        }
    }

    fun updateFocusSearchQuery(query: String) {
        focusSearchQueryFlow.value = query
    }

    fun addFocusExercise(exerciseId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            statsFocusRepository.addFocusExercise(exerciseId)
        }
    }

    fun removeFocusExercise(exerciseId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            statsFocusRepository.removeFocusExercise(exerciseId)
        }
    }

    fun showPreviousPeriod() = shiftPeriod(-1)

    fun showNextPeriod() = shiftPeriod(1)

    private fun shiftPeriod(direction: Int) {
        when (periodFlow.value) {
            StatsPeriod.WEEK -> anchorDateFlow.value = anchorDateFlow.value.plusWeeks(direction.toLong())
            StatsPeriod.MONTH -> anchorDateFlow.value = anchorDateFlow.value.plusMonths(direction.toLong())
            StatsPeriod.QUARTER ->
                anchorDateFlow.value = anchorDateFlow.value.plusMonths(3L * direction)
            StatsPeriod.YEAR -> anchorDateFlow.value = anchorDateFlow.value.plusYears(direction.toLong())
            StatsPeriod.RECENT -> anchorDateFlow.value = anchorDateFlow.value.plusDays(30L * direction)
            StatsPeriod.CUSTOM -> {
                val range = customRangeFlow.value ?: return
                val days = range.days.coerceAtLeast(1).toLong() * direction
                val shifted = DateRange(
                    range.start.plusDays(days),
                    range.end.plusDays(days),
                )
                customRangeFlow.value = shifted
                anchorDateFlow.value = shifted.start
            }
        }
    }

    private fun localize(
        aggregate: PeriodAggregate,
        exercises: List<ExerciseEntity>,
    ): PeriodAggregate {
        val byId = exercises.associateBy { it.id }
        return aggregate.copy(
            exercises = aggregate.exercises.map { performance ->
                performance.copy(name = byId[performance.exerciseId]?.shownName ?: performance.name)
            },
        )
    }
}

private val DEFAULT_FOCUS_CANDIDATES = listOf(
    listOf("barbell bench squat", "barbell full squat", "barbell squat"),
    listOf("barbell deadlift"),
    listOf("barbell bench press"),
)

/** 默认关注动作：深蹲（杠铃深蹲）、硬拉（杠铃硬拉）、卧推（杠铃卧推）。 */
internal fun resolveDefaultFocusExerciseIds(exercises: List<ExerciseEntity>): List<Long> =
    DEFAULT_FOCUS_CANDIDATES.mapNotNull { candidates ->
        candidates.firstNotNullOfOrNull { candidate ->
            exercises.firstOrNull { it.name.equals(candidate, ignoreCase = true) }?.id
        }
    }.distinct()

private fun buildFocusExercises(
    focusIds: List<Long>,
    exercises: List<ExerciseEntity>,
    current: PeriodAggregate,
    previous: PeriodAggregate,
): List<FocusExerciseUi> {
    val libraryById = exercises.associateBy { it.id }
    val currentById = current.exercises.associateBy { it.exerciseId }
    val previousById = previous.exercises.associateBy { it.exerciseId }
    return focusIds.mapNotNull { id ->
        libraryById[id]?.let { exercise ->
            FocusExerciseUi(
                exerciseId = id,
                exercise = exercise,
                current = currentById[id],
                previous = previousById[id],
            )
        }
    }
}

private fun buildFocusSearchResults(
    exercises: List<ExerciseEntity>,
    focusIds: List<Long>,
    query: String,
): List<ExerciseEntity> {
    val tokens = tokenizeExerciseQuery(query)
    val focusSet = focusIds.toSet()
    val trimmedQuery = query.trim()
    return exercises.asSequence()
        .filter { it.id !in focusSet && it.matchesExerciseTokens(tokens) }
        .sortedWith(
            compareBy<ExerciseEntity> {
                if (
                    tokens.isEmpty() ||
                    it.shownName.contains(trimmedQuery, ignoreCase = true) ||
                    it.name.contains(trimmedQuery, ignoreCase = true)
                ) {
                    0
                } else {
                    1
                }
            }.thenBy { it.shownName },
        )
        .take(40)
        .toList()
}

internal fun buildStatsWeightUiState(
    points: List<WeightCurvePoint>,
    latest: WeightRecord?,
): StatsWeightUiState {
    val lastPoint = points.lastOrNull()
    val change = if (points.size >= 2) {
        points.last().weightKg - points.first().weightKg
    } else {
        null
    }
    return StatsWeightUiState(
        points = points,
        latestWeightKg = latest?.weightKg ?: lastPoint?.weightKg,
        latestDate = latest?.date ?: lastPoint?.date,
        rangeChangeKg = change,
    )
}

internal fun buildMuscleSelectionUi(
    region: StatsMuscleRegion?,
    groups: List<MuscleGroupCount>,
    primary: Boolean,
): MuscleSelectionUi? {
    if (region == null) return null
    val matched = groups.filter { StatsMuscleClassifier.regionFor(it.label) == region }
    return MuscleSelectionUi(
        region = region,
        name = muscleRegionDisplayName(region),
        sets = matched.sumOf { it.sets },
        volumeKg = matched.sumOf { it.volumeKg },
        exerciseNames = matched.flatMap { it.exerciseNames }.distinct(),
        fromPrimary = primary,
    )
}

internal fun muscleRegionDisplayName(region: StatsMuscleRegion): String = when (region) {
    StatsMuscleRegion.CHEST -> "胸肌"
    StatsMuscleRegion.BACK -> "背部"
    StatsMuscleRegion.SHOULDERS -> "肩部"
    StatsMuscleRegion.ARMS -> "手臂"
    StatsMuscleRegion.ABS -> "核心"
    StatsMuscleRegion.GLUTES -> "臀肌"
    StatsMuscleRegion.THIGHS -> "大腿"
    StatsMuscleRegion.CALVES -> "小腿"
}
