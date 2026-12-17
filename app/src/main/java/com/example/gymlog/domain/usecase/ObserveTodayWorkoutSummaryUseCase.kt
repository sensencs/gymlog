package com.example.gymlog.domain.usecase

import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.WorkoutSessionRepository
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.domain.model.TodayWorkoutSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.math.roundToInt

/**
 * 今日训练汇总：总组数、完成组数、进度百分比、总时长。
 * 实时组合 workout_sets 与 workout_session 两条 Flow，打勾/取消打勾后立即重算。
 */
class ObserveTodayWorkoutSummaryUseCase(
    private val workoutRepository: WorkoutRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
) {
    operator fun invoke(dateEpochDay: Long): Flow<TodayWorkoutSummary> =
        combine(
            workoutRepository.records,
            workoutSessionRepository.sessions,
        ) { records, sessions ->
            summarizeTodayWorkout(dateEpochDay, records, sessions)
        }
}

internal fun summarizeTodayWorkout(
    dateEpochDay: Long,
    records: List<WorkoutSetEntity>,
    sessions: List<WorkoutSessionEntity>,
): TodayWorkoutSummary {
    val sets = records.filter { it.date == dateEpochDay }
    val total = sets.size
    val done = sets.count { it.done }
    val percent = if (total == 0) {
        0
    } else {
        (done.toDouble() / total.toDouble() * 100.0).roundToInt()
    }
    val session = sessions.firstOrNull { it.date == dateEpochDay }
    val durationMillis = if (total == 0 || session == null) {
        0L
    } else {
        (session.lastActivityAt - session.startedAt).coerceAtLeast(0L)
    }
    return TodayWorkoutSummary(
        totalSets = total,
        doneSets = done,
        progressPercent = percent,
        totalDurationMillis = durationMillis,
    )
}
