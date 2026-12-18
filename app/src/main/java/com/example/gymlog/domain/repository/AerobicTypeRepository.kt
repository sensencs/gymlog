package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.AerobicType
import kotlinx.coroutines.flow.Flow

interface AerobicTypeRepository {
    fun observeAll(): Flow<List<AerobicType>>

    suspend fun getAll(): List<AerobicType>

    suspend fun insert(type: AerobicType): Long

    suspend fun update(type: AerobicType)

    suspend fun delete(id: Long)
}
