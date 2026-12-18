package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.SetType
import com.example.gymlog.domain.model.AchievementMetric
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.WaterDailyTotal
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementStatsCalculatorTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 12, 20)

    private fun calculate(input: AchievementStatsInput) =
        calculateAchievementStats(input.copy(today = today, zoneId = zone))

    @Test
    fun trainingStreaksDeduplicateDatesAndCurrentAllowsYesterdayFallback() {
        val d16 = today.minusDays(4)
        val d17 = today.minusDays(3)
        val d19 = today.minusDays(1)
        val gapped = calculate(
            AchievementStatsInput(
                sets = listOf(
                    achievementSet(d16, "row", 50.0, 5),
                    achievementSet(d16, "row", 50.0, 5),
                    achievementSet(d17, "row", 50.0, 5),
                    achievementSet(d19, "row", 50.0, 5),
                ),
            ),
        )
        assertEquals(3, gapped.totalWorkouts)
        assertEquals(2, gapped.longestTrainingStreakDays)
        assertEquals("今天没练但昨天练了，连续从昨天续算", 1, gapped.currentTrainingStreakDays)

        val continuingToYesterday = calculate(
            AchievementStatsInput(
                sets = listOf(
                    achievementSet(today.minusDays(2), "row", 50.0, 5),
                    achievementSet(today.minusDays(1), "row", 50.0, 5),
                ),
            ),
        )
        assertEquals(2, continuingToYesterday.currentTrainingStreakDays)
        assertEquals(2, continuingToYesterday.longestTrainingStreakDays)

        val broken = calculate(
            AchievementStatsInput(
                sets = listOf(achievementSet(today.minusDays(3), "row", 50.0, 5)),
            ),
        )
        assertEquals(0, broken.currentTrainingStreakDays)
        assertEquals(1, broken.longestTrainingStreakDays)
    }

    @Test
    fun onlyDefaultSetsCountForVolumeAndStrengthButWarmupAndDropStillTrigger() {
        val workoutDay = today.minusDays(1)
        val warmupOnlyDay = today.minusDays(2)
        val dropOnlyDay = today.minusDays(3)
        val stats = calculate(
            AchievementStatsInput(
                sets = listOf(
                    achievementSet(workoutDay, "barbell full squat", 100.0, 5, exerciseId = 1),
                    achievementSet(workoutDay, "barbell bench press", 80.0, 5, exerciseId = 2),
                    achievementSet(workoutDay, "barbell deadlift", 120.0, 5, exerciseId = 3),
                    achievementSet(workoutDay, "barbell row", 50.0, 10, exerciseId = 4),
                    // 200/150kg 热身与 140kg 递减都不计入容量/正式组/最大正式单组/1RM。
                    achievementSet(workoutDay, "barbell full squat", 200.0, 5, SetType.WARMUP, 1),
                    achievementSet(workoutDay, "barbell full squat", 150.0, 5, SetType.WARMUP, 1),
                    achievementSet(workoutDay, "barbell full squat", 140.0, 5, SetType.DROP, 1),
                    achievementSet(warmupOnlyDay, "barbell row", 60.0, 5, SetType.WARMUP, 4),
                    achievementSet(dropOnlyDay, "barbell row", 70.0, 5, SetType.DROP, 4),
                ),
            ),
        )
        assertEquals(2000.0, stats.totalWorkingVolumeKg, 0.001)
        assertEquals(4, stats.totalWorkingSets)
        assertEquals(2000.0, stats.maxDailyWorkingVolumeKg, 0.001)
        assertEquals(4, stats.maxDailyWorkingSets)
        assertEquals(2, stats.maxWarmupSetsPerWorkout)
        assertEquals(1, stats.maxDropSetsPerWorkout)
        assertTrue(stats.hasAtLeastTwoWarmupSets)
        assertTrue(stats.hasDropSet)
        assertEquals(3, stats.totalWorkouts)

        assertEquals(100.0, stats.squatMaxSingleKg, 0.001)
        assertEquals(80.0, stats.benchPressMaxSingleKg, 0.001)
        assertEquals(120.0, stats.deadliftMaxSingleKg, 0.001)
        assertEquals(300.0, stats.bigThreeMaxTotalKg, 0.001)
        assertEquals(140.0, stats.maxEstimatedOneRmKg, 0.001)

        // 只有同一天同时出现热身和递减才计一次组合训练；只有热身或只有递减的日期不算。
        assertEquals(1, stats.totalWarmupAndDropWorkoutCount)
        assertEquals(1, stats.monthWarmupDropWorkoutCount)
    }

    @Test
    fun chineseLiftNamesClassifyAndEstimatedOneRmUsesEpleyOnFormalSets() {
        val day = today.minusDays(1)
        val stats = calculate(
            AchievementStatsInput(
                sets = listOf(
                    achievementSet(day, "杠铃深蹲", 100.0, 1, exerciseId = 1),
                    achievementSet(day, "杠铃卧推", 80.0, 1, exerciseId = 2),
                    achievementSet(day, "传统硬拉", 120.0, 1, exerciseId = 3),
                    achievementSet(day, "哑铃卧推", 210.0, 1, SetType.WARMUP, 4),
                ),
            ),
        )
        assertEquals(100.0, stats.squatMaxSingleKg, 0.001)
        assertEquals(80.0, stats.benchPressMaxSingleKg, 0.001)
        assertEquals(120.0, stats.deadliftMaxSingleKg, 0.001)
        assertEquals(300.0, stats.bigThreeMaxTotalKg, 0.001)
        assertEquals(124.0, stats.maxEstimatedOneRmKg, 0.001)
        assertEquals(BigThreeLift.SQUAT, classifyBigThreeLift("杠铃深蹲"))
        assertEquals(BigThreeLift.BENCH_PRESS, classifyBigThreeLift("卧推"))
        assertEquals(BigThreeLift.DEADLIFT, classifyBigThreeLift("Romanian Deadlift"))
        assertEquals(null, classifyBigThreeLift("barbell row"))
    }

    @Test
    fun waterGoalStreakUsesDailyGoalGapsAndUniqueDates() {
        val d0 = today.minusDays(4)
        val ds = (0L..4L).map { today.minusDays(4 - it) }
        val stats = calculate(
            AchievementStatsInput(
                waterGoalMl = 1700,
                waterDailyTotals = listOf(
                    WaterDailyTotal(ds[0].toEpochDay(), 1700),
                    WaterDailyTotal(ds[0].toEpochDay(), 400), // 防御性合并同日 = 2100
                    WaterDailyTotal(ds[1].toEpochDay(), 1800),
                    WaterDailyTotal(ds[2].toEpochDay(), 1699), // 差 1ml 未达标，断档
                    WaterDailyTotal(ds[3].toEpochDay(), 2000),
                    WaterDailyTotal(ds[4].toEpochDay(), 2500),
                ),
            ),
        )
        assertEquals(2100L + 1800 + 1699 + 2000 + 2500, stats.totalWaterMl)
        assertEquals(2, stats.waterGoalStreakDays)
        assertEquals(4, stats.totalWaterGoalDays)
        assertEquals(d0.toEpochDay(), ds[0].toEpochDay())
    }

    @Test
    fun dietDatesAreDeduplicatedAndFullAttendanceIntersectsThreeHabitSources() {
        val ds = (0L..4L).map { today.minusDays(4 - it) }
        val stats = calculate(
            AchievementStatsInput(
                sets = listOf(
                    achievementSet(ds[0], "row", 50.0, 5),
                    achievementSet(ds[1], "row", 50.0, 5),
                    achievementSet(ds[3], "row", 50.0, 5),
                ),
                waterGoalMl = 1700,
                waterDailyTotals = listOf(
                    WaterDailyTotal(ds[0].toEpochDay(), 1800),
                    WaterDailyTotal(ds[1].toEpochDay(), 1700),
                    WaterDailyTotal(ds[2].toEpochDay(), 1500),
                    WaterDailyTotal(ds[3].toEpochDay(), 2000),
                    WaterDailyTotal(ds[4].toEpochDay(), 1700),
                ),
                dietRecordDates = listOf(
                    ds[0].toEpochDay(), ds[0].toEpochDay(),
                    ds[1].toEpochDay(), ds[2].toEpochDay(), ds[4].toEpochDay(),
                ),
                weightRecordCount = 10,
                aiSyncCount = 2,
                csvExportCount = 1,
                customExerciseCount = 1,
                customAerobicTypeCount = 0,
            ),
        )
        assertEquals(4, stats.totalDietLoggedDays)
        assertEquals(3, stats.dietLogStreakDays)
        assertEquals(2, stats.fullAttendanceDays) // ds0 与 ds1 同日训练+饮食+饮水
        assertEquals(10, stats.weightRecordCount)
        assertEquals(2, stats.aiSyncCount)
        assertEquals(1, stats.csvExportCount)
        assertTrue(stats.hasCustomExerciseOrAerobic)
    }

    @Test
    fun weeklyStreaksAndMonthlyMetricsUseCorrectDatesAndFormalVolume() {
        val dates = listOf(
            LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25),
            LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 9),
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15),
        )
        val stats = calculate(
            AchievementStatsInput(
                sets = dates.map { achievementSet(it, "row", 100.0, 1) },
                waterGoalMl = 1700,
                waterDailyTotals = listOf(
                    WaterDailyTotal(LocalDate.of(2026, 12, 1).toEpochDay(), 1700),
                    WaterDailyTotal(LocalDate.of(2026, 12, 2).toEpochDay(), 1800),
                    WaterDailyTotal(LocalDate.of(2026, 12, 3).toEpochDay(), 100),
                ),
                dietRecordDates = listOf(
                    LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2),
                    LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 4),
                ).map { it.toEpochDay() },
            ),
        )
        assertEquals(12, stats.totalWorkouts)
        assertEquals(1200.0, stats.totalWorkingVolumeKg, 0.001)
        assertEquals(4, stats.maxWorkoutDaysInWeek)
        assertEquals(3, stats.maxConsecutiveQualifiedWeeks) // 11/23 周、11/30 周、12/7 周连续达标
        assertEquals(8, stats.monthWorkouts)
        assertEquals(800.0, stats.monthWorkingVolumeKg, 0.001)
        assertEquals(2, stats.monthWaterGoalDays)
        assertEquals(4, stats.monthDietLoggedDays)
        assertEquals(0, stats.monthWarmupDropWorkoutCount)
    }

    @Test
    fun nightAndEarlyMorningWorkoutsUseLocalSessionStartTimesAndBoundaries() {
        val late = calculate(
            AchievementStatsInput(
                sessions = listOf(achievementSession(today.minusDays(1), 23, 30, zone)),
            ),
        )
        assertTrue(late.hasLateNightWorkout)
        assertFalse(late.hasEarlyMorningWorkout)

        val early = calculate(
            AchievementStatsInput(
                sessions = listOf(achievementSession(today.minusDays(1), 5, 30, zone)),
            ),
        )
        assertFalse(early.hasLateNightWorkout)
        assertTrue(early.hasEarlyMorningWorkout)

        // 02:00 不再属于 22–02 区间，但仍属于 06:00 前；只有 06:00 整不触发晨铁猫。
        val boundaries = calculate(
            AchievementStatsInput(
                sessions = listOf(
                    achievementSession(today.minusDays(2), 2, 0, zone),
                    achievementSession(today.minusDays(1), 6, 0, zone),
                ),
            ),
        )
        assertFalse(boundaries.hasLateNightWorkout)
        assertTrue(boundaries.hasEarlyMorningWorkout)
        val atSixOnly = calculate(
            AchievementStatsInput(
                sessions = listOf(achievementSession(today.minusDays(1), 6, 0, zone)),
            ),
        )
        assertFalse(atSixOnly.hasLateNightWorkout)
        assertFalse(atSixOnly.hasEarlyMorningWorkout)
    }

    @Test
    fun monthlyChallengeReadsOnlyMonthlyValuesNotGlobalTotals() {
        val stats = AchievementStats(totalWorkouts = 99, monthWorkouts = 4)
        assertEquals(4.0, stats.monthlyValueOf(AchievementMetric.TOTAL_WORKOUTS), 0.001)
        assertEquals(99.0, stats.valueOf(AchievementMetric.TOTAL_WORKOUTS), 0.001)
        assertEquals(0.0, stats.monthlyValueOf(AchievementMetric.CSV_EXPORT_COUNT), 0.001)
    }
}
