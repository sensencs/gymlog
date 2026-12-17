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
    ) { records, exercises, period, customRange ->
        val range = StatsCalculator.rangeFor(period, today, customRange)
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
        periodFlow.value = StatsPeriod.CUSTOM
    }
}
