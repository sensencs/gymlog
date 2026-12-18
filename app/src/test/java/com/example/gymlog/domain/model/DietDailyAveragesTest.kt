package com.example.gymlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DietDailyAveragesTest {
    @Test
    fun averagesDivideByRecordedDaysInsteadOfCalendarDays() {
        val averages = calculateDietDailyAverages(
            totals = DietMacroTotals(
                calories = 1400,
                proteinGrams = 70.0,
                fatGrams = 40.0,
                carbsGrams = 180.0,
            ),
            recordedDays = 2,
        )
        assertEquals(700.0, averages.calories, 0.001)
        assertEquals(35.0, averages.proteinGrams, 0.001)
        assertEquals(20.0, averages.fatGrams, 0.001)
        assertEquals(90.0, averages.carbsGrams, 0.001)
    }

    @Test
    fun noRecordedDaysReturnsZeroAverages() {
        val averages = calculateDietDailyAverages(DietMacroTotals(calories = 500), recordedDays = 0)
        assertEquals(DietDailyAverages(), averages)
    }
}
