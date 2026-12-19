package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietGoals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DietGoalValidatorTest {
    private fun goalsOf(draft: DietGoalDraft): DietGoals {
        val result = DietGoalValidator.validate(draft)
        assertTrue("expected valid but was $result", result is DietGoalValidation.Valid)
        return (result as DietGoalValidation.Valid).goals
    }

    private fun errorOf(draft: DietGoalDraft): String {
        val result = DietGoalValidator.validate(draft)
        assertTrue("expected invalid but was $result", result is DietGoalValidation.Invalid)
        return (result as DietGoalValidation.Invalid).message
    }

    @Test
    fun emptyMacrosMeanUnsetGoalsAndKeepWaterGoal() {
        val goals = goalsOf(DietGoalDraft(waterText = "1700"))

        assertNull(goals.proteinG)
        assertNull(goals.carbsG)
        assertNull(goals.fatG)
        assertEquals(1700, goals.waterMl)
    }

    @Test
    fun validMacrosAndWaterAreTrimmedAndParsed() {
        val goals = goalsOf(
            DietGoalDraft(
                proteinText = " 120 ",
                carbsText = "200",
                fatText = "60",
                waterText = " 2000 ",
            ),
        )

        assertEquals(120, goals.proteinG)
        assertEquals(200, goals.carbsG)
        assertEquals(60, goals.fatG)
        assertEquals(2000, goals.waterMl)
    }

    @Test
    fun macroBoundaryValuesAreAccepted() {
        val goals = goalsOf(
            DietGoalDraft(
                proteinText = "1",
                carbsText = "1000",
                fatText = "",
                waterText = "500",
            ),
        )

        assertEquals(1, goals.proteinG)
        assertEquals(1000, goals.carbsG)
        assertNull(goals.fatG)

        val upperWater = goalsOf(DietGoalDraft(waterText = "10000"))
        assertEquals(10000, upperWater.waterMl)
    }

    @Test
    fun invalidMacroValuesReportTheFieldName() {
        assertTrue(errorOf(DietGoalDraft(proteinText = "0", waterText = "1700")).contains("蛋白质"))
        assertTrue(errorOf(DietGoalDraft(proteinText = "1.5", waterText = "1700")).contains("蛋白质"))
        assertTrue(errorOf(DietGoalDraft(proteinText = "abc", waterText = "1700")).contains("蛋白质"))
        assertTrue(errorOf(DietGoalDraft(proteinText = "1001", waterText = "1700")).contains("蛋白质"))
        assertTrue(errorOf(DietGoalDraft(carbsText = "0", waterText = "1700")).contains("碳水"))
        assertTrue(errorOf(DietGoalDraft(fatText = "-5", waterText = "1700")).contains("脂肪"))
    }

    @Test
    fun invalidWaterGoalIsRejected() {
        listOf("", "abc", "0", "499", "10001").forEach { water ->
            val message = errorOf(DietGoalDraft(waterText = water))
            assertTrue("water=$water message=$message", message.contains("饮水目标"))
        }
    }
}
