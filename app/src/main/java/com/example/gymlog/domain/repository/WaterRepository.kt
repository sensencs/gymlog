package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.model.WaterRecord
import kotlinx.coroutines.flow.Flow

interface WaterRepository {
    fun observeDayTotal(date: Long): Flow<Int>

    fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary>

    suspend fun add(record: WaterRecord): Long
}
