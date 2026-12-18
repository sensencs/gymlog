package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterAdjustment
import com.example.gymlog.domain.model.WaterDailyTotal
import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.repository.WaterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetWaterTotalUseCaseTest {
    private var totalMl = 500
    private var lastTimestamp: Long? = null
    private var writeCount = 0
    private val repository = object : WaterRepository {
        override fun observeDayTotal(date: Long): Flow<Int> = flowOf(totalMl)

        override fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<WaterDailyTotal>> =
            flowOf(emptyList())

        override fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary> =
            flowOf(WaterRangeSummary())

        override suspend fun adjustDayTotal(date: Long, deltaMl: Int, timestamp: Long?): Int =
            setDayTotal(date, totalMl + deltaMl, timestamp)

        override suspend fun setDayTotal(date: Long, totalMl: Int, timestamp: Long?): Int {
            writeCount++
            lastTimestamp = timestamp
            this@SetWaterTotalUseCaseTest.totalMl = totalMl
            return totalMl
        }
    }
    private val useCase = SetWaterTotalUseCase(repository, now = { 1_700_000_000_000L })

    @Test
    fun setTotalSupportsDecreaseToZeroAndIncreaseUpToLimit() = runBlocking {
        assertEquals(250, useCase(20_806L, 250))
        assertEquals(0, useCase(20_806L, 0))
        assertEquals(50_000, useCase(20_806L, WaterAdjustment.MAX_DAY_TOTAL_ML))
        assertEquals(50_000, totalMl)
        assertEquals(1_700_000_000_000L, lastTimestamp)
    }

    @Test
    fun outOfRangeTotalIsRejectedWithoutWrite() = runBlocking {
        val before = writeCount
        assertNull(useCase(20_806L, -1))
        assertNull(useCase(20_806L, WaterAdjustment.MAX_DAY_TOTAL_ML + 1))
        assertEquals(before, writeCount)
    }

    @Test
    fun cupDragRulesSnapToFiftyMlAndWaterLevelIsTotalOverGoal() {
        assertEquals(0, WaterAdjustment.snapToStep(-100f))
        assertEquals(0, WaterAdjustment.snapToStep(24f))
        assertEquals(50, WaterAdjustment.snapToStep(25f))
        assertEquals(300, WaterAdjustment.snapToStep(280f))
        assertEquals(50_000, WaterAdjustment.snapToStep(100_000f))
        assertEquals(0f, WaterAdjustment.fillFraction(totalMl = 0, goalMl = 1_700), 0.0001f)
        assertEquals(0.5f, WaterAdjustment.fillFraction(totalMl = 850, goalMl = 1_700), 0.0001f)
        assertEquals(1f, WaterAdjustment.fillFraction(totalMl = 2_000, goalMl = 1_700), 0.0001f)
        assertEquals(0f, WaterAdjustment.fillFraction(totalMl = 500, goalMl = 0), 0.0001f)
    }
}
