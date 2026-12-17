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
import com.example.gymlog.data.StatsPeriod
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import com.example.gymlog.data.ExercisePerformance
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.shownName
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StatsTrainingMode {
    STRENGTH,
    BODYWEIGHT,
}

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
)

private data class StatsPresentation(
    val options: StatsOptions,
    val focusIds: List<Long>,
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val workoutRepository = GymLogRepositories.workout(application)
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val sessionRepository = GymLogRepositories.workoutSessions(application)
    private val statsFocusRepository = GymLogRepositories.statsFocus(application)

    private val today = LocalDate.now()
    private val anchorDateFlow = MutableStateFlow(today)
    private val periodFlow = MutableStateFlow(StatsPeriod.WEEK)
    private val customRangeFlow = MutableStateFlow<DateRange?>(null)
    private val trainingModeFlow = MutableStateFlow(StatsTrainingMode.STRENGTH)
    private val muscleFocusFlow = MutableStateFlow(StatsMuscleFocus.PRIMARY)
    private val performanceMetricFlow = MutableStateFlow(StatsPerformanceMetric.ONE_RM)
    private val focusSearchQueryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { exerciseRepository.seedIfNeeded() }
            runCatching { initializeDefaultFocusExercises() }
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
    ) { trainingMode, muscleFocus, performanceMetric, focusSearchQuery ->
        StatsOptions(trainingMode, muscleFocus, performanceMetric, focusSearchQuery)
    }

    private val presentationFlow = combine(
        optionsFlow,
        statsFocusRepository.observeFocusExerciseIds(),
    ) { options, focusIds ->
        StatsPresentation(options, focusIds)
    }

    val uiState: StateFlow<StatsUiState> = combine(
        inputsFlow,
        periodFlow,
        customRangeFlow,
        anchorDateFlow,
        presentationFlow,
    ) { inputs, period, customRange, anchorDate, presentation ->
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
            trainingMode = presentation.options.trainingMode,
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
    }

    fun setMuscleFocus(focus: StatsMuscleFocus) {
        muscleFocusFlow.value = focus
    }

    fun setPerformanceMetric(metric: StatsPerformanceMetric) {
        performanceMetricFlow.value = metric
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
