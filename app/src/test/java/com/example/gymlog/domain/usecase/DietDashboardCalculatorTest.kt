package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietGoals
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DietDashboardCalculatorTest {
    private fun record(
        id: Long = 1L,
        calories: Int? = null,
        protein: Double? = null,
        fat: Double? = null,
        carbs: Double? = null,
    ) = DietRecord(
        id = id,
        date = 20_000L,
        mealType = MealType.BREAKFAST,
        foodName = "测试食物",
        amount = "100g",
        calories = calories,
        proteinGrams = protein,
        fatGrams = fat,
        carbsGrams = carbs,
    )

    @Test
    fun emptyRecordsWithDefaultGoalsShowZeroAndUnsetMacroGoals() {
        val dashboard = DietDashboardCalculator.calculate(emptyList(), 0, DietGoals())

        assertEquals(0, dashboard.calories)
        assertNull(dashboard.calorieGoalKcal)

        assertEquals(0.0, dashboard.protein.current, 0.0)
        assertNull(dashboard.protein.goal)
        assertEquals(0f, dashboard.protein.fraction, 0f)
        assertEquals(0, dashboard.protein.percent)

        assertNull(dashboard.carbs.goal)
        assertNull(dashboard.fat.goal)

        assertEquals(0.0, dashboard.water.current, 0.0)
        assertEquals(1700.0, dashboard.water.goal!!, 0.0)
        assertEquals(0f, dashboard.water.fraction, 0f)
        assertEquals(0, dashboard.water.percent)
    }

    @Test
    fun sumsRecordsAndTreatsNullNutrientsAsZero() {
        val records = listOf(
            record(id = 1, calories = 300, protein = 20.0, fat = 5.0, carbs = 30.0),
            record(id = 2, calories = null, protein = null, fat = 2.0, carbs = null),
            record(id = 3, calories = 120, protein = 8.5, fat = null, carbs = 12.5),
        )

        val dashboard = DietDashboardCalculator.calculate(records, 400, DietGoals())

        assertEquals(420, dashboard.calories)
        assertEquals(28.5, dashboard.protein.current, 0.0)
        assertEquals(7.0, dashboard.fat.current, 0.0)
        assertEquals(42.5, dashboard.carbs.current, 0.0)
        assertEquals(400.0, dashboard.water.current, 0.0)
    }

    @Test
    fun computesFractionsPercentsAndDerivedCalorieGoal() {
        val records = listOf(
            record(id = 1, calories = 900, protein = 30.0, fat = 30.0, carbs = 60.0),
        )
        val goals = DietGoals(proteinG = 120, carbsG = 200, fatG = 60, waterMl = 2000)

        val dashboard = DietDashboardCalculator.calculate(records, 500, goals)

        // 120*4 + 200*4 + 60*9 = 480 + 800 + 540
        assertEquals(1820, dashboard.calorieGoalKcal)
        assertEquals(0.25f, dashboard.protein.fraction, 0.0001f)
        assertEquals(25, dashboard.protein.percent)
        assertEquals(0.5f, dashboard.fat.fraction, 0.0001f)
        assertEquals(50, dashboard.fat.percent)
        assertEquals(0.30f, dashboard.carbs.fraction, 0.0001f)
        assertEquals(30, dashboard.carbs.percent)
        assertEquals(0.25f, dashboard.water.fraction, 0.0001f)
        assertEquals(25, dashboard.water.percent)
    }

    @Test
    fun fractionClampsToFullRingWhilePercentCanExceedHundred() {
        val records = listOf(record(calories = 500, protein = 240.0))
        val goals = DietGoals(proteinG = 120)

        val dashboard = DietDashboardCalculator.calculate(records, 0, goals)

        assertEquals(1f, dashboard.protein.fraction, 0f)
        assertEquals(200, dashboard.protein.percent)
    }

    @Test
    fun partialMacroGoalsKeepCalorieGoalUnset() {
        val records = listOf(record(calories = 500, protein = 30.0))
        val goals = DietGoals(proteinG = 120)

        val dashboard = DietDashboardCalculator.calculate(records, 0, goals)

        assertNull(dashboard.calorieGoalKcal)
        assertEquals(120.0, dashboard.protein.goal!!, 0.0)
        assertEquals(25, dashboard.protein.percent)
        assertNull(dashboard.carbs.goal)
        assertNull(dashboard.fat.goal)
    }

    @Test
    fun nonPositiveGoalsAreTreatedAsUnset() {
        val records = listOf(record(protein = 50.0, carbs = 60.0))
        val goals = DietGoals(proteinG = 0, carbsG = -10, waterMl = 0)

        val dashboard = DietDashboardCalculator.calculate(records, 800, goals)

        assertNull(dashboard.protein.goal)
        assertEquals(0f, dashboard.protein.fraction, 0f)
        assertEquals(0, dashboard.protein.percent)
        assertNull(dashboard.carbs.goal)
        assertNull(dashboard.water.goal)
        assertEquals(0f, dashboard.water.fraction, 0f)
    }
}
