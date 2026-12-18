package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Test

class DietDaySummaryTest {
    private val day = 20_804L

    private fun item(
        id: Long,
        meal: MealType,
        name: String,
        calories: Int?,
        protein: Double? = null,
        fat: Double? = null,
        carbs: Double? = null,
    ) = DietRecord(
        id = id,
        date = day,
        mealType = meal,
        foodName = name,
        amount = "100g",
        calories = calories,
        proteinGrams = protein,
        fatGrams = fat,
        carbsGrams = carbs,
    )

    @Test
    fun dayGroupsFourMealsAndCalculatesMealAndDayTotals() {
        val records = listOf(
            item(1, MealType.LUNCH, "鸡胸肉", 200, 30.0, fat = 4.0, carbs = 0.0),
            item(2, MealType.BREAKFAST, "燕麦", 300, 12.0, fat = 6.0, carbs = 50.0),
            item(3, MealType.LUNCH, "米饭", 150, 3.0, fat = 0.5, carbs = 35.0),
            item(4, MealType.SNACK, "苹果", null),
            item(5, MealType.DINNER, "三文鱼", 400, 20.0, fat = 18.0, carbs = 1.0),
        )
        val summary = buildDietDaySummary(day, records)
        assertEquals(
            listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK),
            summary.meals.map { it.mealType },
        )
        assertEquals(300, summary.meals[0].subtotalCalories)
        assertEquals(12.0, summary.meals[0].subtotalProteinGrams, 0.001)
        assertEquals(350, summary.meals[1].subtotalCalories)
        assertEquals(33.0, summary.meals[1].subtotalProteinGrams, 0.001)
        assertEquals(listOf("鸡胸肉", "米饭"), summary.meals[1].records.map { it.foodName })
        assertEquals(400, summary.meals[2].subtotalCalories)
        assertEquals(20.0, summary.meals[2].subtotalProteinGrams, 0.001)
        assertEquals(0, summary.meals[3].subtotalCalories)
        assertEquals(0.0, summary.meals[3].subtotalProteinGrams, 0.001)
        assertEquals(0.0, summary.meals[3].subtotalFatGrams, 0.001)
        assertEquals(0.0, summary.meals[3].subtotalCarbsGrams, 0.001)
        assertEquals(6.0, summary.meals[0].subtotalFatGrams, 0.001)
        assertEquals(50.0, summary.meals[0].subtotalCarbsGrams, 0.001)
        assertEquals(1050, summary.totalCalories)
        assertEquals(65.0, summary.totalProteinGrams, 0.001)
        assertEquals(28.5, summary.totalFatGrams, 0.001)
        assertEquals(86.0, summary.totalCarbsGrams, 0.001)
    }

    @Test
    fun emptyDayStillHasFourEmptySectionsAndZeroTotal() {
        val summary = buildDietDaySummary(day, emptyList())
        assertEquals(4, summary.meals.size)
        assertEquals(0, summary.totalCalories)
        assertEquals(true, summary.meals.all { it.records.isEmpty() && it.subtotalCalories == 0 })
    }
}
