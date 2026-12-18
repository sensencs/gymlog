package com.example.gymlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementCatalogTest {
    private val all = AchievementCatalog.ALL

    @Test
    fun catalogHasAllRequiredAchievementsWithUniqueIdsAndCompleteFields() {
        assertEquals(32, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, AchievementCatalog.byId.size)
        all.forEach { achievement ->
            assertTrue(achievement.title.isNotBlank())
            assertTrue(achievement.description.isNotBlank())
            assertTrue(achievement.unit.isNotBlank())
            assertTrue(achievement.emoji.isNotBlank())
            assertTrue(achievement.analogy.isNotBlank())
            assertTrue(achievement.levels.isNotEmpty())
            assertEquals((1..achievement.levels.size).toList(), achievement.levels.map { it.level })
            assertTrue(achievement.levels.all { it.threshold.isFinite() && it.threshold >= 0.0 })
            if (achievement.ruleType == AchievementRuleType.FIXED_THRESHOLD && achievement.levels.size > 1) {
                assertTrue(achievement.levels.zipWithNext().all { (a, b) -> b.threshold > a.threshold })
            }
        }
        assertEquals(5, all.count { it.category == AchievementCategory.STREAK })
        assertEquals(1, all.count { it.category == AchievementCategory.VOLUME })
        assertEquals(9, all.count { it.category == AchievementCategory.STRENGTH })
        assertEquals(8, all.count { it.category == AchievementCategory.HABIT })
        assertEquals(3, all.count { it.category == AchievementCategory.FUN })
        assertEquals(6, all.count { it.category == AchievementCategory.PERSONAL_RECORD })
    }

    @Test
    fun volumeAchievementUsesWorkingSetTonsWithExactThresholdsAndAnalogies() {
        val volume = all.single { it.category == AchievementCategory.VOLUME }
        assertEquals("working_volume_tons", volume.id)
        assertEquals(AchievementMetric.WORKING_SET_VOLUME_TONS, volume.metric)
        assertEquals(AchievementRuleType.FIXED_THRESHOLD, volume.ruleType)
        assertEquals("吨", volume.unit)
        assertEquals(
            listOf(1.0, 5.0, 10.0, 20.0, 30.0, 50.0, 100.0, 500.0, 1000.0),
            volume.levels.map { it.threshold },
        )
        val expectedAnalogies = listOf(
            "1吨小汽车",
            "5吨大象",
            "10吨双层巴士",
            "20吨装甲车",
            "30吨主战坦克",
            "50吨重型坦克",
            "100吨蓝鲸",
            "500吨小型货轮",
            "1000吨巡洋舰",
        )
        assertEquals(expectedAnalogies, volume.levels.map { it.analogy })
        expectedAnalogies.forEach { assertTrue(volume.analogy.contains(it)) }
    }

    @Test
    fun streakAndStrengthThresholdsMatchSpecification() {
        assertEquals("猫爪初现", achievement("first_workout").title)
        assertEquals(listOf(3.0, 7.0, 14.0, 30.0), thresholds("training_streak_days"))
        assertEquals(listOf(10.0, 50.0, 100.0), thresholds("total_workouts"))
        assertEquals(listOf(4.0), thresholds("weekly_workout_days_4"))
        assertEquals(listOf(4.0), thresholds("weekly_streak_4w_x3"))
        assertEquals("周", achievement("weekly_streak_4w_x3").unit)

        assertEquals(listOf(10_000.0), thresholds("daily_working_volume_10t"))
        assertEquals("kg", achievement("daily_working_volume_10t").unit)
        assertEquals(listOf(20.0), thresholds("daily_working_sets_20"))
        assertEquals(listOf(2.0), thresholds("warmup_sets_2_in_workout"))
        assertEquals(listOf(1.0), thresholds("drop_set_in_workout"))
        assertEquals(listOf(100.0), thresholds("squat_single_100kg"))
        assertEquals(listOf(80.0), thresholds("bench_single_80kg"))
        assertEquals(listOf(120.0), thresholds("deadlift_single_120kg"))
        assertEquals(listOf(300.0, 400.0), thresholds("big_three_total_300_400"))
        assertEquals(listOf(100.0), thresholds("estimated_1rm_100kg"))
    }

    @Test
    fun habitAndFunAchievementsCoverAllRequiredRulesWithoutUiBranches() {
        assertEquals(listOf(7.0), thresholds("water_goal_streak_7d"))
        assertEquals("天", achievement("water_goal_streak_7d").unit)
        assertEquals(listOf(1000.0), thresholds("total_water_1000l"))
        assertEquals("L", achievement("total_water_1000l").unit)
        assertEquals(listOf(7.0), thresholds("diet_log_streak_7d"))
        assertEquals(listOf(30.0), thresholds("total_diet_log_days_30"))
        assertEquals(listOf(10.0), thresholds("weight_records_10"))
        assertEquals(listOf(1.0), thresholds("ai_plan_sync_first"))
        assertEquals(listOf(1.0), thresholds("csv_export_first"))
        assertEquals(listOf(1.0), thresholds("full_attendance_day"))

        assertEquals("夜猫铁人", achievement("late_night_workout").title)
        assertEquals("晨铁猫", achievement("early_morning_workout").title)
        assertEquals("自定义玩家", achievement("custom_entry_first").title)
        assertEquals(listOf(1.0), thresholds("late_night_workout"))
        assertEquals(listOf(1.0), thresholds("early_morning_workout"))
        assertEquals(listOf(1.0), thresholds("custom_entry_first"))
        all.filter { it.category == AchievementCategory.HABIT || it.category == AchievementCategory.FUN }
            .forEach { assertEquals(AchievementRuleType.FIXED_THRESHOLD, it.ruleType) }
    }

    @Test
    fun personalRecordsUseDynamicRuleAndBestMetrics() {
        val records = all.filter { it.ruleType == AchievementRuleType.PERSONAL_RECORD }
        assertEquals(6, records.size)
        assertTrue(records.all { it.category == AchievementCategory.PERSONAL_RECORD })
        assertEquals(
            setOf(
                AchievementMetric.PERSONAL_BEST_SESSION_VOLUME_KG,
                AchievementMetric.PERSONAL_BEST_DAILY_WORKING_SETS,
                AchievementMetric.PERSONAL_BEST_SQUAT_SINGLE_KG,
                AchievementMetric.PERSONAL_BEST_BENCH_SINGLE_KG,
                AchievementMetric.PERSONAL_BEST_DEADLIFT_SINGLE_KG,
                AchievementMetric.PERSONAL_BEST_WEEK_STREAK,
            ),
            records.map { it.metric }.toSet(),
        )
        assertTrue(records.all { it.levels == listOf(AchievementLevel(1, 0.0)) })
        assertTrue(all.filter { it.category != AchievementCategory.PERSONAL_RECORD }
            .all { it.ruleType == AchievementRuleType.FIXED_THRESHOLD })
    }

    private fun achievement(id: String): AchievementDefinition = AchievementCatalog.byId.getValue(id)

    private fun thresholds(id: String): List<Double> = achievement(id).levels.map { it.threshold }
}
