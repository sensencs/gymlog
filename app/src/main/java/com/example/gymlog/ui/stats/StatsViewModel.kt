package com.example.gymlog.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.DateRange
import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.PeriodAggregate
import com.example.gymlog.data.StatsCalculator
import com.example.gymlog.data.StatsPeriod
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.GymLogDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    val range: DateRange = StatsCalculator.rangeFor(StatsPeriod.WEEK, LocalDate.now()),
    val customStart: LocalDate? = null,
    val customEnd: LocalDate? = null,
    val current: PeriodAggregate = PeriodAggregate(),
    val previous: PeriodAggregate = PeriodAggregate(),
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymLogDatabase.getInstance(application)
    private val workoutRepository = WorkoutRepository(database)
    private val exerciseRepository = ExerciseRepository(
        context = application.applicationContext,
        dao = database.exerciseDao(),
    )

    private val today = LocalDate.now()
    private val anchorDateFlow = MutableStateFlow(today)
    private val periodFlow = MutableStateFlow(StatsPeriod.WEEK)
    private val customRangeFlow = MutableStateFlow<DateRange?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { exerciseRepository.seedIfNeeded() }
        }
    }

    val uiState: StateFlow<StatsUiState> = combine(
        workoutRepository.records,
        exerciseRepository.exercises,
        periodFlow,
        customRangeFlow,
        anchorDateFlow,
    ) { records, exercises, period, customRange, anchorDate ->
        val range = StatsCalculator.rangeFor(period, anchorDate, customRange)
        val previousRange = StatsCalculator.previousRange(period, range)
        StatsUiState(
            period = period,
            range = range,
            customStart = customRange?.start,
            customEnd = customRange?.end,
            current = StatsCalculator.calculate(records, exercises, range),
            previous = StatsCalculator.calculate(records, exercises, previousRange),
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

    fun showPreviousPeriod() = shiftPeriod(-1)

    fun showNextPeriod() = shiftPeriod(1)

    private fun shiftPeriod(direction: Int) {
        when (periodFlow.value) {
            StatsPeriod.WEEK -> anchorDateFlow.value = anchorDateFlow.value.plusWeeks(direction.toLong())
            StatsPeriod.MONTH -> anchorDateFlow.value = anchorDateFlow.value.plusMonths(direction.toLong())
            StatsPeriod.QUARTER ->
                anchorDateFlow.value = anchorDateFlow.value.plusMonths(3L * direction)
            StatsPeriod.YEAR -> anchorDateFlow.value = anchorDateFlow.value.plusYears(direction.toLong())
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
}
