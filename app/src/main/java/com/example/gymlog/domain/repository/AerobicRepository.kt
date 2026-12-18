package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.AerobicRecord
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface AerobicRepository {
    fun observeAll(): Flow<List<AerobicRecord>>

    fun observeRange(startDate: LocalDate, endDate: LocalDate): Flow<List<AerobicRecord>>

    suspend fun getRange(startDate: LocalDate, endDate: LocalDate): List<AerobicRecord>

    suspend fun getById(id: Long): AerobicRecord?

    suspend fun upsert(record: AerobicRecord): Long

    suspend fun delete(id: Long)
}
