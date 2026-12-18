package com.example.gymlog.data

import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.WorkoutSessionEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsCalculatorTest {
    @Test
    fun weekRangeIsMondayToSundayAndPreviousWeek() {
        val today = LocalDate.of(2026, 12, 17)
        val range = StatsCalculator.rangeFor(StatsPeriod.WEEK, today)
        assertEquals(LocalDate.of(2026, 12, 14), range.start)
        assertEquals(LocalDate.of(2026, 12, 20), range.end)
        assertEquals(7, range.days)

        val previous = StatsCalculator.previousRange(StatsPeriod.WEEK, range)
        assertEquals(LocalDate.of(2026, 12, 7), previous.start)
        assertEquals(LocalDate.of(2026, 12, 13), previous.end)
    }

    @Test
    fun naturalPeriodsAndCustomPreviousRange() {
        val today = LocalDate.of(2026, 12, 17)
        val month = StatsCalculator.rangeFor(StatsPeriod.MONTH, today)
        assertEquals(DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)), month)
        assertEquals(
            DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
            StatsCalculator.previousRange(StatsPeriod.MONTH, month),
        )
        assertEquals(
            DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31)),
            StatsCalculator.rangeFor(StatsPeriod.QUARTER, today),
        )
        assertEquals(
            DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)),
            StatsCalculator.rangeFor(StatsPeriod.YEAR, today),
        )

        val custom = DateRange(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12))
        assertEquals(custom, StatsCalculator.rangeFor(StatsPeriod.CUSTOM, today, custom))
        assertEquals(
            DateRange(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 9)),
            StatsCalculator.previousRange(StatsPeriod.CUSTOM, custom),
        )
    }

    @Test
    fun aggregatesFormalSetsForVolumeAndOneRmButAllTypesForMuscleCounts() {
        val date = LocalDate.of(2026, 12, 17).toEpochDay()
        val nextDay = LocalDate.of(2026, 12, 18).toEpochDay()
        val exercises = listOf(
            ExerciseEntity(
                id = 1,
                name = "barbell bench press",
                bodyPart = "chest",
                equipment = "barbell",
                target = "pectorals",
            ),
            ExerciseEntity(
                id = 2,
                name = "dumbbell curl",
                bodyPart = "upper arms",
                equipment = "dumbbell",
                target = "biceps",
            ),
        )
        val records = listOf(
            workoutSet(1, date, 1, "barbell bench press", SetType.DEFAULT, 100.0, 5),
            workoutSet(2, date, 1, "barbell bench press", SetType.DEFAULT, 80.0, 10, done = false),
            workoutSet(3, date, 1, "barbell bench press", SetType.WARMUP, 60.0, 10),
            workoutSet(4, date, 1, "barbell bench press", SetType.DROP, 50.0, 20),
            workoutSet(5, nextDay, 2, "dumbbell curl", SetType.DEFAULT, 20.0, 12),
        )
        val range = DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20))

        val aggregate = StatsCalculator.calculate(records, exercises, range)

        assertEquals(1540.0, aggregate.totalVolume, 0.001)
        assertEquals(2, aggregate.trainingDays)
        assertEquals(3, aggregate.formalSets)
        assertEquals(2, aggregate.completedFormalSets)
        assertEquals(7, aggregate.dailyVolumes.size)
        assertEquals(
            1300.0,
            aggregate.dailyVolumes.first { it.date == LocalDate.of(2026, 12, 17) }.volume,
            0.001,
        )
        assertEquals(
            0.0,
            aggregate.dailyVolumes.first { it.date == LocalDate.of(2026, 12, 15) }.volume,
            0.001,
        )

        val bench = aggregate.exercises.first { it.exerciseId == 1L }
        assertEquals(100.0 * (1.0 + 5.0 / 30.0), bench.estimatedOneRm, 0.001)
        assertEquals(100.0, bench.maxWeightKg, 0.001)
        assertEquals(2, bench.formalSets)

        assertEquals(2, aggregate.muscleGroups.first { it.label == "胸肌" }.sets)
        assertEquals(1, aggregate.muscleGroups.first { it.label == "肱二头肌" }.sets)
    }

    @Test
    fun percentChangeHandlesZeroBaseline() {
        assertEquals(25.0, StatsCalculator.percentChange(125.0, 100.0)!!, 0.0001)
        assertEquals(-50.0, StatsCalculator.percentChange(50.0, 100.0)!!, 0.0001)
        assertNull(StatsCalculator.percentChange(50.0, 0.0))
        assertNull(StatsCalculator.percentChange(0.0, 0.0))
    }

    @Test
    fun recentRangeIsRollingThirtyDaysWithAdjacentPreviousRange() {
        val today = LocalDate.of(2026, 12, 17)
        val range = StatsCalculator.rangeFor(StatsPeriod.RECENT, today)
        assertEquals(DateRange(LocalDate.of(2026, 11, 18), LocalDate.of(2026, 12, 17)), range)
        assertEquals(30, range.days)
        assertEquals(
            DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 11, 17)),
            StatsCalculator.previousRange(StatsPeriod.RECENT, range),
        )
    }

    @Test
    fun aggregatesDurationDailyAverageSetHighlightsAndAssistanceGroups() {
        val date = LocalDate.of(2026, 12, 17)
        val epochDay = date.toEpochDay()
        val exercises = listOf(
            ExerciseEntity(
                id = 1L, name = "bench press", bodyPart = "chest",
                equipment = "barbell", target = "pectorals",
            ),
        )
        val records = listOf(
            workoutSet(1, epochDay, 1L, "bench press", SetType.DEFAULT, 100.0, 5),
            workoutSet(2, epochDay, 1L, "bench press", SetType.DEFAULT, 90.0, 10),
        )
        val range = DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20))
        val duration = 45 * 60 * 1000L
        val aggregate = StatsCalculator.calculate(
            records = records,
            exercises = exercises,
            range = range,
            sessions = listOf(
                WorkoutSessionEntity(epochDay, 1_000L, 1_000L + duration),
                WorkoutSessionEntity(LocalDate.of(2026, 12, 20).toEpochDay(), 0L, 999_999L),
            ),
        )
        assertEquals(duration, aggregate.trainingDurationMillis)
        assertEquals(1, aggregate.trainingSessions)
        assertEquals((100.0 * 5 + 90.0 * 10) / 7.0, aggregate.dailyAverageVolume, 0.001)
        val bench = aggregate.exercises.single()
        assertEquals(90.0, bench.bestOneRmSet?.weightKg ?: 0.0, 0.001)
        assertEquals(10, bench.bestOneRmSet?.reps)
        assertEquals(100.0, bench.heaviestSet?.weightKg ?: 0.0, 0.001)
        assertEquals(LocalDate.of(2026, 12, 17), bench.bestOneRmSet?.date)
        assertEquals(2, aggregate.assistanceMuscleGroups.first { it.label == "胸部" }.sets)
        assertEquals(2, aggregate.muscleGroups.first { it.label == "胸肌" }.sets)
    }

    @Test
    fun muscleGroupsCarryVolumeAndExerciseNamesAndKeepUnknownMuscles() {
        val epochDay = LocalDate.of(2026, 12, 17).toEpochDay()
        val exercises = listOf(
            ExerciseEntity(
                id = 1L, name = "bench press", bodyPart = "chest",
                equipment = "barbell", target = "pectorals",
            ),
        )
        val records = listOf(
            workoutSet(1, epochDay, 1L, "bench press", SetType.DEFAULT, 100.0, 5),
            workoutSet(2, epochDay, 1L, "bench press", SetType.DEFAULT, 90.0, 10),
            workoutSet(3, epochDay, 99L, "Mystery lift", SetType.DEFAULT, 50.0, 10),
        )
        val range = DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20))
        val aggregate = StatsCalculator.calculate(records, exercises, range)

        val chest = aggregate.muscleGroups.first { it.label == "胸肌" }
        assertEquals(2, chest.sets)
        assertEquals(1400.0, chest.volumeKg, 0.001)
        assertEquals(listOf("bench press"), chest.exerciseNames)

        val unknown = aggregate.muscleGroups.first { it.label == "未分类" }
        assertEquals(1, unknown.sets)
        assertEquals(500.0, unknown.volumeKg, 0.001)
        assertEquals(listOf("Mystery lift"), unknown.exerciseNames)

        val assistanceChest = aggregate.assistanceMuscleGroups.first { it.label == "胸部" }
        assertEquals(2, assistanceChest.sets)
        assertEquals(1400.0, assistanceChest.volumeKg, 0.001)
        assertEquals(listOf("bench press"), assistanceChest.exerciseNames)
        val assistanceUnknown = aggregate.assistanceMuscleGroups.first { it.label == "未分类" }
        assertEquals(1, assistanceUnknown.sets)
        assertEquals(500.0, assistanceUnknown.volumeKg, 0.001)
    }

    private fun workoutSet(
        id: Long,
        date: Long,
        exerciseId: Long,
        exerciseName: String,
        setType: SetType,
        weightKg: Double,
        reps: Int,
        done: Boolean = true,
    ) = WorkoutSetEntity(
        id = id,
        date = date,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        setType = setType,
        weightKg = weightKg,
        reps = reps,
        done = done,
    )
}
