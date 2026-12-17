package com.example.gymlog.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.DateRange
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.PeriodAggregate
import com.example.gymlog.data.StatsCalculator
import com.example.gymlog.data.StatsInsightBuilder
import com.example.gymlog.data.StatsPeriod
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
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val workoutRepository = GymLogRepositories.workout(application)
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val sessionRepository = GymLogRepositories.workoutSessions(application)

    private val today = LocalDate.now()
    private val anchorDateFlow = MutableStateFlow(today)
    private val periodFlow = MutableStateFlow(StatsPeriod.WEEK)
    private val customRangeFlow = MutableStateFlow<DateRange?>(null)
    private val trainingModeFlow = MutableStateFlow(StatsTrainingMode.STRENGTH)
    private val muscleFocusFlow = MutableStateFlow(StatsMuscleFocus.PRIMARY)
    private val performanceMetricFlow = MutableStateFlow(StatsPerformanceMetric.ONE_RM)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { exerciseRepository.seedIfNeeded() }
        }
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
    ) { trainingMode, muscleFocus, performanceMetric ->
        StatsOptions(trainingMode, muscleFocus, performanceMetric)
    }

    val uiState: StateFlow<StatsUiState> = combine(
        inputsFlow,
        periodFlow,
        customRangeFlow,
        anchorDateFlow,
        optionsFlow,
    ) { inputs, period, customRange, anchorDate, options ->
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
            trainingMode = options.trainingMode,
            muscleFocus = options.muscleFocus,
            performanceMetric = options.performanceMetric,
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
