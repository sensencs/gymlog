package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietDailyTotal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DietNutritionTrendTest {
    @Test
    fun missingDatesAreMarkedWithoutRecordsForChartSkippingAndAverages() {
        val rows = listOf(DietDailyTotal(date = 20_802L, calories = 600))
        val result = fillMissingDietDays(20_800L, 20_803L, rows)
        assertEquals(listOf(false, false, true, false), result.map { it.hasRecords })
    }

    @Test
    fun missingDatesAreFilledWithZeroWhileMacrosArePreserved() {
        val rows = listOf(
            DietDailyTotal(
                date = 20_802L,
                calories = 600,
                proteinGrams = 40.0,
                fatGrams = 20.0,
                carbsGrams = 65.0,
                fiberGrams = 8.0,
                sodiumMg = 900.0,
            ),
            DietDailyTotal(date = 19_999L, calories = 999),
        )
        val result = fillMissingDietDays(20_800L, 20_803L, rows)
        assertEquals(listOf(20_800L, 20_801L, 20_802L, 20_803L), result.map { it.date })
        assertEquals(0, result[0].calories)
        assertEquals(0.0, result[1].fatGrams, 0.001)
        assertEquals(600, result[2].calories)
        assertEquals(40.0, result[2].proteinGrams, 0.001)
        assertEquals(20.0, result[2].fatGrams, 0.001)
        assertEquals(65.0, result[2].carbsGrams, 0.001)
        assertEquals(8.0, result[2].fiberGrams, 0.001)
        assertEquals(900.0, result[2].sodiumMg, 0.001)
        assertEquals(0, result[3].calories)
    }

    @Test
    fun reversedOrSingleDayRangesAreHandled() {
        assertTrue(fillMissingDietDays(10L, 9L, emptyList()).isEmpty())
        val one = fillMissingDietDays(10L, 10L, emptyList())
        assertEquals(listOf(10L), one.map { it.date })
        assertEquals(0, one.single().calories)
    }
}
