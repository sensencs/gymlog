package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementCatalog
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.UnlockedAchievement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEvaluatorTest {
    private val evaluator = AchievementEvaluator()

    @Test
    fun fixedMultiLevelTakesHighestReachedLevelAndShowsNextThresholdProgress() {
        val definition = AchievementCatalog.byId.getValue("training_streak_days")
        val evaluation = evaluator.evaluate(
            definition = definition,
            stats = AchievementStats(longestTrainingStreakDays = 9),
        )
        assertEquals(9.0, evaluation.currentValue, 0.001)
        assertEquals(14.0, evaluation.targetValue, 0.001)
        assertEquals(9f / 14f, evaluation.progress, 0.001f)
        assertEquals(2, evaluation.currentLevel)
        assertEquals(4, evaluation.maxLevel)
        assertTrue(evaluation.isUnlocked)
        assertEquals(null, evaluation.unlockedAt)

        val upgraded = evaluator.evaluate(
            definition = definition,
            stats = AchievementStats(longestTrainingStreakDays = 20),
            unlocked = UnlockedAchievement(
                achievementId = definition.id,
                level = 3,
                unlockedAt = 1_000L,
                snapshotValue = 20.0,
            ),
        )
        assertEquals(3, upgraded.currentLevel)
        assertEquals(30.0, upgraded.targetValue, 0.001)
        assertEquals(1_000L, upgraded.unlockedAt)
    }

    @Test
    fun fixedLevelNeverRegressesWhenCurrentValueDrops() {
        val definition = AchievementCatalog.byId.getValue("training_streak_days")
        val evaluation = evaluator.evaluate(
            definition = definition,
            stats = AchievementStats(longestTrainingStreakDays = 5),
            unlocked = UnlockedAchievement(
                achievementId = definition.id,
                level = 3,
                unlockedAt = 1_000L,
                snapshotValue = 15.0,
            ),
        )
        assertEquals(5.0, evaluation.currentValue, 0.001)
        assertEquals(3, evaluation.currentLevel)
        assertEquals(30.0, evaluation.targetValue, 0.001)
        assertTrue(evaluation.isUnlocked)
        assertEquals(1_000L, evaluation.unlockedAt)
    }

    @Test
    fun exactThresholdsForSquatAndBigThreeUseCentralDefinitions() {
        val squat = AchievementCatalog.byId.getValue("squat_single_100kg")
        val almost = evaluator.evaluate(squat, AchievementStats(squatMaxSingleKg = 99.9))
        assertFalse(almost.isUnlocked)
        assertEquals(0, almost.currentLevel)
        assertEquals(100.0, almost.targetValue, 0.001)
        assertEquals(0.999f, almost.progress, 0.001f)

        val reached = evaluator.evaluate(squat, AchievementStats(squatMaxSingleKg = 100.0))
        assertTrue(reached.isUnlocked)
        assertEquals(1, reached.currentLevel)
        assertEquals(1f, reached.progress, 0.001f)

        val bigThree = AchievementCatalog.byId.getValue("big_three_total_300_400")
        val levelOne = evaluator.evaluate(
            bigThree,
            AchievementStats(squatMaxSingleKg = 100.0, benchPressMaxSingleKg = 80.0, deadliftMaxSingleKg = 120.0),
        )
        assertEquals(300.0, levelOne.currentValue, 0.001)
        assertEquals(400.0, levelOne.targetValue, 0.001)
        assertEquals(0.75f, levelOne.progress, 0.001f)
        assertEquals(1, levelOne.currentLevel)
        assertEquals(2, levelOne.maxLevel)

        val levelTwo = evaluator.evaluate(
            bigThree,
            AchievementStats(squatMaxSingleKg = 140.0, benchPressMaxSingleKg = 120.0, deadliftMaxSingleKg = 140.0),
        )
        assertEquals(2, levelTwo.currentLevel)
        assertEquals(1f, levelTwo.progress, 0.001f)
    }

    @Test
    fun personalRecordUnlocksOnFirstValidValueAndUsesStoredBestAsTarget() {
        val definition = AchievementCatalog.byId.getValue("pr_session_volume")
        val first = evaluator.evaluate(definition, AchievementStats(maxDailyWorkingVolumeKg = 1000.0))
        assertEquals(1000.0, first.currentValue, 0.001)
        assertEquals(1000.0, first.targetValue, 0.001)
        assertEquals(1f, first.progress, 0.001f)
        assertEquals(1, first.currentLevel)
        assertEquals(1, first.maxLevel)
        assertTrue(first.isUnlocked)
        assertEquals(null, first.unlockedAt)

        val zero = evaluator.evaluate(definition, AchievementStats(maxDailyWorkingVolumeKg = 0.0))
        assertFalse(zero.isUnlocked)
        assertEquals(0, zero.currentLevel)
        assertEquals(0f, zero.progress, 0.001f)

        val stored = UnlockedAchievement(
            achievementId = definition.id,
            level = 1,
            unlockedAt = 5_000L,
            snapshotValue = 1200.0,
        )
        val belowRecord = evaluator.evaluate(definition, AchievementStats(maxDailyWorkingVolumeKg = 1000.0), stored)
        assertEquals(1200.0, belowRecord.targetValue, 0.001)
        assertEquals(1000f / 1200f, belowRecord.progress, 0.001f)
        assertTrue(belowRecord.isUnlocked)
        assertEquals(5_000L, belowRecord.unlockedAt)

        val newRecord = evaluator.evaluate(definition, AchievementStats(maxDailyWorkingVolumeKg = 1400.0), stored)
        assertEquals(1200.0, newRecord.targetValue, 0.001)
        assertEquals(1f, newRecord.progress, 0.001f)
        assertEquals(1400.0, newRecord.currentValue, 0.001)
        assertEquals(5_000L, newRecord.unlockedAt)

        val droppedAfterUnlock = evaluator.evaluate(definition, AchievementStats(maxDailyWorkingVolumeKg = 0.0), stored)
        assertTrue(droppedAfterUnlock.isUnlocked)
        assertEquals(1, droppedAfterUnlock.currentLevel)
        assertEquals(0f, droppedAfterUnlock.progress, 0.001f)
    }

    @Test
    fun evaluateAllIsDefinitionDrivenAndCoversWholeCatalog() {
        val stats = AchievementStats(totalWorkouts = 100, longestTrainingStreakDays = 15)
        val all = evaluator.evaluateAll(stats)
        assertEquals(AchievementCatalog.ALL.size, all.size)
        assertEquals(AchievementCatalog.ALL.map { it.id }, all.map { it.definition.id })
        assertTrue(all.all { it.currentValue == stats.valueOf(it.definition.metric) })
        assertTrue(all.first { it.definition.id == "training_streak_days" }.isUnlocked)
    }

    @Test
    fun volumeIsConvertedToTonsAndLowerThresholdsUnlockOnlyWhenReached() {
        val volumeDef = AchievementCatalog.byId.getValue("working_volume_tons")
        val volumeStats = AchievementStats(totalWorkingVolumeKg = 50_500.0)
        assertEquals(50.5, volumeStats.valueOf(com.example.gymlog.domain.model.AchievementMetric.WORKING_SET_VOLUME_TONS), 0.001)
        val levelSix = evaluator.evaluate(volumeDef, volumeStats)
        assertEquals(50.5, levelSix.currentValue, 0.001)
        assertEquals(6, levelSix.currentLevel)
        assertEquals(9, levelSix.maxLevel)
        assertEquals(100.0, levelSix.targetValue, 0.001)
        assertEquals(0.505f, levelSix.progress, 0.001f)
        assertTrue(levelSix.isUnlocked)
        val maxed = evaluator.evaluate(volumeDef, AchievementStats(totalWorkingVolumeKg = 1_000_000.0))
        assertEquals(9, maxed.currentLevel)
        assertEquals(1f, maxed.progress, 0.001f)

        val bench = AchievementCatalog.byId.getValue("bench_single_80kg")
        assertFalse(evaluator.evaluate(bench, AchievementStats(benchPressMaxSingleKg = 79.9)).isUnlocked)
        assertTrue(evaluator.evaluate(bench, AchievementStats(benchPressMaxSingleKg = 80.0)).isUnlocked)
        val deadlift = AchievementCatalog.byId.getValue("deadlift_single_120kg")
        assertFalse(evaluator.evaluate(deadlift, AchievementStats(deadliftMaxSingleKg = 119.9)).isUnlocked)
        assertTrue(evaluator.evaluate(deadlift, AchievementStats(deadliftMaxSingleKg = 120.0)).isUnlocked)
    }

    @Test
    fun warmupAndDropSetAchievementsTriggerFromSeparateCountersNotFromFormalVolume() {
        val warmup = AchievementCatalog.byId.getValue("warmup_sets_2_in_workout")
        val drop = AchievementCatalog.byId.getValue("drop_set_in_workout")
        val onlyWarmup = AchievementStats(maxWarmupSetsPerWorkout = 2)
        assertTrue(evaluator.evaluate(warmup, onlyWarmup).isUnlocked)
        assertFalse(evaluator.evaluate(drop, onlyWarmup).isUnlocked)
        assertEquals(0.0, onlyWarmup.totalWorkingVolumeKg, 0.001)

        val onlyDrop = AchievementStats(maxDropSetsPerWorkout = 1)
        assertTrue(evaluator.evaluate(drop, onlyDrop).isUnlocked)
        assertFalse(evaluator.evaluate(warmup, onlyDrop).isUnlocked)
        assertEquals(0.0, onlyDrop.totalWorkingVolumeKg, 0.001)
    }
}
