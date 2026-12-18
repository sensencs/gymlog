package com.example.gymlog.ui.achievements

import com.example.gymlog.domain.model.AchievementCatalog
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.usecase.AchievementEvaluator
import com.example.gymlog.domain.usecase.MonthlyChallengeEvaluator
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementUiMapperTest {
    private val evaluator = AchievementEvaluator()

    @Test
    fun allEvaluationsMapToStableCardIdsAndSharedMedalFields() {
        val items = AchievementUiMapper.toWallItems(evaluator.evaluateAll(AchievementStats()))
        assertEquals(AchievementCatalog.ALL.size, items.size)
        assertEquals(AchievementCatalog.ALL.map { it.id }, items.map { it.id })
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertTrue(items.all { it.emoji.isNotBlank() && it.title.isNotBlank() && it.description.isNotBlank() })
        assertTrue(items.all { !it.isUnlocked })
        assertTrue(items.all { it.progress == 0f })
        assertTrue(items.all { it.currentLevel == 0 })
    }

    @Test
    fun categoriesFilterWithoutRecomputingRulesAndMonthlyCategoryUsesChallengeCard() {
        val items = AchievementUiMapper.toWallItems(evaluator.evaluateAll(AchievementStats()))
        assertEquals(32, AchievementUiMapper.filterItems(items, AchievementWallCategory.ALL).size)
        assertEquals(5, AchievementUiMapper.filterItems(items, AchievementWallCategory.STREAK).size)
        assertEquals(1, AchievementUiMapper.filterItems(items, AchievementWallCategory.VOLUME).size)
        assertEquals(9, AchievementUiMapper.filterItems(items, AchievementWallCategory.STRENGTH).size)
        assertEquals(8, AchievementUiMapper.filterItems(items, AchievementWallCategory.HABIT).size)
        assertEquals(3, AchievementUiMapper.filterItems(items, AchievementWallCategory.FUN).size)
        assertEquals(6, AchievementUiMapper.filterItems(items, AchievementWallCategory.PERSONAL_RECORD).size)
        assertTrue(AchievementUiMapper.filterItems(items, AchievementWallCategory.MONTHLY_CHALLENGE).isEmpty())
        assertEquals(
            "working_volume_tons",
            AchievementUiMapper.filterItems(items, AchievementWallCategory.VOLUME).single().id,
        )
    }

    @Test
    fun multiLevelAnalogyAndProgressTextAreDataDriven() {
        val all = AchievementUiMapper.toWallItems(
            evaluator.evaluateAll(AchievementStats(totalWorkingVolumeKg = 50_500.0, totalWorkouts = 100)),
        )
        val volume = all.single { it.id == "working_volume_tons" }
        assertEquals(6, volume.currentLevel)
        assertEquals(9, volume.maxLevel)
        assertEquals("100吨蓝鲸", volume.analogy)
        assertTrue(volume.progressText.contains("Lv 6/9"))
        assertTrue(volume.progressText.contains("50.5"))
        assertTrue(volume.progressText.contains("100"))
        assertTrue(volume.progressText.contains("吨"))
        assertTrue(volume.isUnlocked)

        val empty = AchievementUiMapper.toWallItems(evaluator.evaluateAll(AchievementStats()))
            .single { it.id == "working_volume_tons" }
        assertEquals("1吨小汽车", empty.analogy)
        assertTrue(empty.progressText.contains("Lv 0/9"))

        val totalWorkouts = all.single { it.id == "total_workouts" }
        assertEquals("已满级 · 100 次", totalWorkouts.progressText)
    }

    @Test
    fun singleLevelAndPersonalRecordShowBestAndCurrentProgress() {
        val all = AchievementUiMapper.toWallItems(
            evaluator.evaluateAll(
                AchievementStats(
                    totalWorkouts = 1,
                    maxDailyWorkingVolumeKg = 1000.0,
                    maxWarmupSetsPerWorkout = 2,
                ),
            ),
        )
        val first = all.single { it.id == "first_workout" }
        assertEquals("已达成 · 1 次", first.progressText)
        assertEquals(1, first.currentLevel)
        assertEquals(1, first.maxLevel)
        assertTrue(first.isUnlocked)

        val record = all.single { it.id == "pr_session_volume" }
        assertEquals("当前最佳 1000 kg", record.progressText)
        assertEquals(1, record.currentLevel)
        assertTrue(record.isUnlocked)

        val warmup = all.single { it.id == "warmup_sets_2_in_workout" }
        assertEquals("已达成 · 2 组", warmup.progressText)
    }

    @Test
    fun recentUnlockedKeepsOnlyTwoNewestUnlockedMedals() {
        val base = AchievementUiMapper.toWallItems(evaluator.evaluateAll(AchievementStats())).take(4)
        val items = listOf(
            base[0].copy(isUnlocked = true, unlockedAt = 1_000L),
            base[1].copy(isUnlocked = true, unlockedAt = 3_000L),
            base[2].copy(isUnlocked = false, unlockedAt = 9_000L),
            base[3].copy(isUnlocked = true, unlockedAt = 2_000L),
        )
        val recent = AchievementUiMapper.recentUnlocked(items, limit = 2)
        assertEquals(listOf(base[1].id, base[3].id), recent.map { it.id })
        assertEquals(1, AchievementUiMapper.recentUnlocked(items, limit = 1).size)
        assertTrue(AchievementUiMapper.recentUnlocked(items, limit = 0).isEmpty())
    }

    @Test
    fun monthlyChallengeCardShowsMonthProgressRemainingDaysAndCompletedDate() {
        val template = MonthlyChallengeCatalog.byTemplateId.getValue("monthly_12_workouts")
        val challenge = MonthlyChallenge(
            id = 1L,
            monthKey = "2026-09",
            templateId = template.templateId,
            title = template.title,
            description = template.description,
            targetValue = template.targetValue,
            unit = template.unit,
            emoji = template.emoji,
        )
        val zone = ZoneId.of("Asia/Shanghai")
        val today = LocalDate.of(2026, 9, 20)
        val partial = AchievementUiMapper.toMonthlyChallenge(
            MonthlyChallengeEvaluator().evaluate(AchievementStats(monthWorkouts = 6), challenge),
            today = today,
            zoneId = zone,
        )
        assertEquals("2026-09", partial.monthKey)
        assertEquals("2026年9月", partial.monthLabel)
        assertEquals(template.title, partial.title)
        assertEquals(template.emoji, partial.emoji)
        assertEquals("6 次", partial.currentValueText)
        assertEquals("12 次", partial.targetValueText)
        assertEquals(0.5f, partial.progress, 0.001f)
        assertEquals(10, partial.remainingDays)
        assertFalse(partial.completed)
        assertNull(partial.completedDateText)
        assertTrue(partial.rewardText.isNotBlank())

        val completedAt = LocalDate.of(2026, 9, 15).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val completedChallenge = challenge.copy(completed = true, completedAt = completedAt)
        val completed = AchievementUiMapper.toMonthlyChallenge(
            MonthlyChallengeEvaluator().evaluate(AchievementStats(monthWorkouts = 12), completedChallenge),
            today = today,
            zoneId = zone,
        )
        assertTrue(completed.completed)
        assertEquals(1f, completed.progress, 0.001f)
        assertEquals("2026年9月15日", completed.completedDateText)

        val lastDay = AchievementUiMapper.toMonthlyChallenge(
            MonthlyChallengeEvaluator().evaluate(AchievementStats(monthWorkouts = 6), challenge),
            today = LocalDate.of(2026, 9, 30),
            zoneId = zone,
        )
        assertEquals(0, lastDay.remainingDays)
        assertTrue(lastDay.completedDateText == null)
        assertNotNull(lastDay.emoji)
    }
}
