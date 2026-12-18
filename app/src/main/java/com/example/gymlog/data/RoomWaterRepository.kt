package com.example.gymlog.data

import com.example.gymlog.data.local.WaterRecordDao
import com.example.gymlog.data.local.WaterRecordEntity
import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.model.WaterRecord
import com.example.gymlog.domain.repository.WaterRepository
import kotlinx.coroutines.flow.Flow

class RoomWaterRepository(private val dao: WaterRecordDao) : WaterRepository {
    override fun observeDayTotal(date: Long): Flow<Int> = dao.observeDayTotal(date)

    override fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary> =
        dao.observeRangeSummary(startDate, endDate)

    override suspend fun add(record: WaterRecord): Long =
        dao.insert(
            WaterRecordEntity(
                date = record.date,
                amountMl = record.amountMl,
                timestamp = record.timestamp,
            ),
        )
}
