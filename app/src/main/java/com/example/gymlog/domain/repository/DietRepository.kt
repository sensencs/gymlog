package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.DietRecord
import kotlinx.coroutines.flow.Flow

interface DietRepository {
    fun observeAll(): Flow<List<DietRecord>>

    fun observeByDate(date: Long): Flow<List<DietRecord>>

    suspend fun getById(id: Long): DietRecord?

    /** 返回新记录 id。 */
    suspend fun insert(record: DietRecord): Long

    suspend fun update(record: DietRecord)

    suspend fun delete(id: Long)
}
