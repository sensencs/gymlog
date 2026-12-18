package com.example.gymlog.data

import com.example.gymlog.data.local.WaterRecordDao
import com.example.gymlog.domain.model.WaterDailyTotal
import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.repository.WaterRepository
import kotlinx.coroutines.flow.Flow

class RoomWaterRepository(private val dao: WaterRecordDao) : WaterRepository {
    override fun observeDayTotal(date: Long): Flow<Int> = dao.observeDayTotal(date)

    override fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<WaterDailyTotal>> =
        dao.observeDailyTotals(startDate, endDate)

    override fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary> =
        dao.observeRangeSummary(startDate, endDate)

    override suspend fun adjustDayTotal(date: Long, deltaMl: Int, timestamp: Long?): Int =
        dao.adjustDayTotal(date, deltaMl, timestamp)

    override suspend fun setDayTotal(date: Long, totalMl: Int, timestamp: Long?): Int =
        dao.setDayTotal(date, totalMl, timestamp)
}
