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
    ) = DietRecord(
        id = id,
        date = day,
        mealType = meal,
        foodName = name,
        amount = "100g",
        calories = calories,
    )

    @Test
    fun dayGroupsFourMealsAndCalculatesMealAndDayTotals() {
        val records = listOf(
            item(1, MealType.LUNCH, "鸡胸肉", 200),
            item(2, MealType.BREAKFAST, "燕麦", 300),
            item(3, MealType.LUNCH, "米饭", 150),
            item(4, MealType.SNACK, "苹果", null),
            item(5, MealType.DINNER, "三文鱼", 400),
        )
        val summary = buildDietDaySummary(day, records)
        assertEquals(
            listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK),
            summary.meals.map { it.mealType },
        )
        assertEquals(300, summary.meals[0].subtotalCalories)
        assertEquals(350, summary.meals[1].subtotalCalories)
        assertEquals(listOf("鸡胸肉", "米饭"), summary.meals[1].records.map { it.foodName })
        assertEquals(400, summary.meals[2].subtotalCalories)
        assertEquals(0, summary.meals[3].subtotalCalories)
        assertEquals(1050, summary.totalCalories)
    }

    @Test
    fun emptyDayStillHasFourEmptySectionsAndZeroTotal() {
        val summary = buildDietDaySummary(day, emptyList())
        assertEquals(4, summary.meals.size)
        assertEquals(0, summary.totalCalories)
        assertEquals(true, summary.meals.all { it.records.isEmpty() && it.subtotalCalories == 0 })
    }
}
