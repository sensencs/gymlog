package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightDailyAggregate
import com.example.gymlog.domain.model.WeightRecord
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface WeightRepository {
    fun observeAll(): Flow<List<WeightRecord>>

    fun observeRange(startDate: LocalDate, endDate: LocalDate): Flow<List<WeightRecord>>

    fun observeDailyAggregates(startDate: LocalDate, endDate: LocalDate): Flow<List<WeightDailyAggregate>>

    fun observeLatest(): Flow<WeightRecord?>

    suspend fun getById(id: Long): WeightRecord?

    suspend fun getRange(startDate: LocalDate, endDate: LocalDate): List<WeightRecord>

    suspend fun getLatest(): WeightRecord?

    suspend fun getDailyAggregates(startDate: LocalDate, endDate: LocalDate): List<WeightDailyAggregate>

    suspend fun insert(record: WeightRecord): Long

    suspend fun update(record: WeightRecord)

    suspend fun delete(id: Long)
}
