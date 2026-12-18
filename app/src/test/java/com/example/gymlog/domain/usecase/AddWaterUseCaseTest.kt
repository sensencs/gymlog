package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.model.WaterRecord
import com.example.gymlog.domain.repository.WaterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddWaterUseCaseTest {
    private val inserted = mutableListOf<WaterRecord>()
    private val repository = object : WaterRepository {
        override fun observeDayTotal(date: Long): Flow<Int> = flowOf(0)

        override fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary> =
            flowOf(WaterRangeSummary())

        override suspend fun add(record: WaterRecord): Long {
            inserted += record
            return inserted.size.toLong()
        }
    }
    private val useCase = AddWaterUseCase(repository, now = { 1_700_000_000_000L })

    @Test
    fun validAmountStoresIndividualRecordWithDateAndTimestamp() = runBlocking {
        val id = useCase(20_802L, 200)
        assertEquals(1L, id)
        assertEquals(1, inserted.size)
        assertEquals(20_802L, inserted.single().date)
        assertEquals(200, inserted.single().amountMl)
        assertEquals(1_700_000_000_000L, inserted.single().timestamp)
    }

    @Test
    fun invalidAmountsAreRejectedWithoutInsertion() = runBlocking {
        assertNull(useCase(20_802L, 0))
        assertNull(useCase(20_802L, -300))
        assertNull(useCase(20_802L, AddWaterUseCase.MAX_WATER_AMOUNT_ML + 1))
        assertEquals(0, inserted.size)
        assertEquals(1L, useCase(20_802L, AddWaterUseCase.MAX_WATER_AMOUNT_ML))
        assertEquals(5000, inserted.single().amountMl)
    }

    @Test
    fun rangeAverageUsesDaysWithWaterRecordsOnly() {
        assertEquals(425.0, WaterRangeSummary(totalMl = 850, recordedDays = 2).dailyAverageMl, 0.001)
        assertEquals(0.0, WaterRangeSummary(totalMl = 0, recordedDays = 0).dailyAverageMl, 0.001)
    }
}
