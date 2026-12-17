package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class TodayWorkoutSummaryTest {
    private val today = 20_804L

    private fun set(id: Long, done: Boolean, date: Long = today) = WorkoutSetEntity(
        id = id,
        date = date,
        exerciseId = 1L,
        exerciseName = "squat",
        setType = SetType.DEFAULT,
        weightKg = 100.0,
        reps = 5,
        done = done,
        orderIndex = id.toInt(),
    )

    @Test
    fun progressIsDoneOverTotalAndUpdatesWithDoneFlags() {
        val sets = listOf(set(1, true), set(2, false), set(3, false), set(4, false))
        val sessions = listOf(WorkoutSessionEntity(today, 1_000L, 121_000L))
        val quarter = summarizeTodayWorkout(today, sets, sessions)
        assertEquals(4, quarter.totalSets)
        assertEquals(1, quarter.doneSets)
        assertEquals(25, quarter.progressPercent)
        assertEquals(120_000L, quarter.totalDurationMillis)

        val half = summarizeTodayWorkout(today, sets + set(5, true) + set(6, true), sessions)
        assertEquals(6, half.totalSets)
        assertEquals(3, half.doneSets)
        assertEquals(50, half.progressPercent)
    }

    @Test
    fun emptyDayAndOtherDaysDoNotLeakIntoToday() {
        val sets = listOf(set(1, true, today - 1), set(2, true, today - 1))
        val summary = summarizeTodayWorkout(today, sets, emptyList())
        assertEquals(0, summary.totalSets)
        assertEquals(0, summary.doneSets)
        assertEquals(0, summary.progressPercent)
        assertEquals(0L, summary.totalDurationMillis)
    }

    @Test
    fun noSessionOrNegativeDurationGivesZeroDuration() {
        val sets = listOf(set(1, true))
        assertEquals(0L, summarizeTodayWorkout(today, sets, emptyList()).totalDurationMillis)
        val backwards = listOf(WorkoutSessionEntity(today, 10_000L, 3_000L))
        assertEquals(0L, summarizeTodayWorkout(today, sets, backwards).totalDurationMillis)
        val complete = summarizeTodayWorkout(
            today,
            listOf(set(1, true), set(2, true)),
            listOf(WorkoutSessionEntity(today, 0L, 59_000L)),
        )
        assertEquals(100, complete.progressPercent)
        assertEquals(59_000L, complete.totalDurationMillis)
    }
}
