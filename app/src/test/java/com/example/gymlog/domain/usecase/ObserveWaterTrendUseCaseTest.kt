package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterDailyPoint
import com.example.gymlog.domain.model.WaterDailyTotal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveWaterTrendUseCaseTest {
    @Test
    fun missingDaysStayAsNullPointsToBreakTheLineInsteadOfZero() {
        val result = buildWaterTrend(
            startDate = 20_800L,
            endDate = 20_803L,
            recorded = listOf(WaterDailyTotal(20_800L, 200), WaterDailyTotal(20_802L, 350)),
        )
        assertEquals(
            listOf(
                WaterDailyPoint(20_800L, 200),
                WaterDailyPoint(20_801L, null),
                WaterDailyPoint(20_802L, 350),
                WaterDailyPoint(20_803L, null),
            ),
            result,
        )
    }

    @Test
    fun noRecordsProducesOnlyNullPointsAndEmptyRangeIsSafe() {
        val empty = buildWaterTrend(10L, 12L, emptyList())
        assertEquals(listOf<Int?>(null, null, null), empty.map { it.amountMl })
        assertTrue(buildWaterTrend(12L, 11L, emptyList()).isEmpty())
    }
}
