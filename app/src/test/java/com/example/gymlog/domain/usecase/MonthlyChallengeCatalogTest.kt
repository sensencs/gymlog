package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementRuleType
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyChallengeCatalogTest {
    @Test
    fun templatesContainAllExamplesWithCompleteSnapshotFields() {
        val templates = MonthlyChallengeCatalog.TEMPLATES
        assertEquals(5, templates.size)
        assertEquals(templates.size, templates.map { it.templateId }.toSet().size)
        templates.forEach { template ->
            assertTrue(template.title.isNotBlank())
            assertTrue(template.description.isNotBlank())
            assertTrue(template.unit.isNotBlank())
            assertTrue(template.emoji.isNotBlank())
            assertTrue(template.rewardText.isNotBlank())
            assertTrue(template.targetValue > 0.0)
            assertEquals(AchievementRuleType.FIXED_THRESHOLD, template.ruleType)
        }
        val byId = MonthlyChallengeCatalog.byTemplateId
        assertEquals(12.0, byId.getValue("monthly_12_workouts").targetValue, 0.001)
        assertEquals("次", byId.getValue("monthly_12_workouts").unit)
        assertEquals(50.0, byId.getValue("monthly_50t_volume").targetValue, 0.001)
        assertEquals("吨", byId.getValue("monthly_50t_volume").unit)
        assertEquals(15.0, byId.getValue("monthly_15_water_goal_days").targetValue, 0.001)
        assertEquals(20.0, byId.getValue("monthly_20_diet_days").targetValue, 0.001)
        assertEquals(3.0, byId.getValue("monthly_3_warmup_drop_workouts").targetValue, 0.001)
    }

    @Test
    fun monthSelectionIsStableByCalendarMonthOrdinalModulo() {
        val useCase = SelectMonthlyChallengeTemplateUseCase()
        val selected = useCase("2026-12")
        assertNotNull(selected)
        assertEquals(selected, useCase("2026-12"))
        val expectedIndex = Math.floorMod(2026 * 12 + 11, MonthlyChallengeCatalog.TEMPLATES.size)
        assertEquals(MonthlyChallengeCatalog.TEMPLATES[expectedIndex], selected)

        val nextMonth = useCase("2027-01")
        assertNotNull(nextMonth)
        assertNotEquals(selected, nextMonth)
        // 相差 5 年 = 60 个月，60 可被模板数 5 整除，因此稳定回到同一模板。
        assertEquals(useCase("2026-08"), useCase("2031-08"))
        for (month in 1..12) {
            val key = "2026-" + month.toString().padStart(2, '0')
            assertEquals(useCase(key), useCase(key))
        }
    }

    @Test
    fun invalidMonthKeyDoesNotSelectTemplate() {
        val useCase = SelectMonthlyChallengeTemplateUseCase()
        assertNull(useCase(""))
        assertNull(useCase("2026-13"))
        assertNull(useCase("2026-1"))
        assertNull(useCase("not-a-month"))
        assertNull(useCase("2026-12-01"))
    }
}
