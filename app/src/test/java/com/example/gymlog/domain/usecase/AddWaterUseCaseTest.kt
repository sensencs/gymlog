package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterDailyTotal
import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.repository.WaterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddWaterUseCaseTest {
    private val adjustments = mutableListOf<Pair<Long, Int>>()
    private var totalMl = 0
    private val repository = object : WaterRepository {
        override fun observeDayTotal(date: Long): Flow<Int> = flowOf(totalMl)

        override fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<WaterDailyTotal>> =
            flowOf(emptyList())

        override fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary> =
            flowOf(WaterRangeSummary())

        override suspend fun adjustDayTotal(date: Long, deltaMl: Int, timestamp: Long?): Int {
            adjustments += date to deltaMl
            totalMl = (totalMl + deltaMl).coerceAtLeast(0)
            return totalMl
        }

        override suspend fun setDayTotal(date: Long, totalMl: Int, timestamp: Long?): Int {
            this@AddWaterUseCaseTest.totalMl = totalMl
            return totalMl
        }
    }
    private val useCase = AddWaterUseCase(repository, now = { 1_700_000_000_000L })

    @Test
    fun positiveAmountAccumulatesIntoDayTotalWithoutLosingPreviousWater() = runBlocking {
        assertEquals(200, useCase(20_806L, 200))
        assertEquals(500, useCase(20_806L, 300))
        assertEquals(500, totalMl)
        assertEquals(listOf(20_806L to 200, 20_806L to 300), adjustments)
    }

    @Test
    fun negativeAmountReducesTotalAndNeverGoesBelowZero() = runBlocking {
        totalMl = 300
        assertEquals(100, useCase(20_806L, -200))
        assertEquals(0, useCase(20_806L, -500))
        assertEquals(0, totalMl)
    }

    @Test
    fun zeroOrTooLargeAdjustmentsAreRejectedWithoutRepositoryCall() = runBlocking {
        assertNull(useCase(20_806L, 0))
        assertNull(useCase(20_806L, AddWaterUseCase.MAX_WATER_AMOUNT_ML + 1))
        assertNull(useCase(20_806L, -(AddWaterUseCase.MAX_WATER_AMOUNT_ML + 1)))
        assertEquals(0, adjustments.size)
    }
}
