package com.example.gymlog.ui.calendar

import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarDietModeTest {
    @Test
    fun calendarDefaultsToTrainingMode() {
        assertEquals(CalendarViewMode.TRAINING, CalendarUiState().viewMode)
        assertTrue(CalendarUiState().dayDietCalories.isEmpty())
    }

    @Test
    fun dietCaloriesAreGroupedByDayAndFilteredToVisibleMonth() {
        val month = YearMonth.of(2026, 12)
        val dec1 = LocalDate.of(2026, 12, 1).toEpochDay()
        val dec2 = LocalDate.of(2026, 12, 2).toEpochDay()
        val nov30 = LocalDate.of(2026, 11, 30).toEpochDay()
        val records = listOf(
            DietRecord(id = 1, date = dec1, mealType = MealType.BREAKFAST, foodName = "燕麦", amount = "1碗", calories = 300),
            DietRecord(id = 2, date = dec1, mealType = MealType.LUNCH, foodName = "鸡胸肉", amount = "100g", calories = 165, proteinGrams = 31.0, fatGrams = 3.6, carbsGrams = 0.0),
            DietRecord(id = 3, date = dec2, mealType = MealType.DINNER, foodName = "米饭", amount = "1碗", calories = null),
            DietRecord(id = 4, date = nov30, mealType = MealType.DINNER, foodName = "牛肉", amount = "100g", calories = 250),
        )
        val result = summarizeDietCaloriesForMonth(month, records)
        assertEquals(mapOf(LocalDate.of(2026, 12, 1) to 465, LocalDate.of(2026, 12, 2) to 0), result)
        assertEquals(2, result.size)
    }
}
