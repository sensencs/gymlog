package com.example.gymlog.data

import com.example.gymlog.data.local.AerobicTypeDao
import com.example.gymlog.data.local.AerobicTypeEntity
import com.example.gymlog.domain.model.AerobicType
import com.example.gymlog.domain.repository.AerobicTypeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomAerobicTypeRepository(private val dao: AerobicTypeDao) : AerobicTypeRepository {
    override fun observeAll(): Flow<List<AerobicType>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAll(): List<AerobicType> = dao.getAll().map { it.toDomain() }

    override suspend fun insert(type: AerobicType): Long = dao.insert(type.toEntity())

    override suspend fun update(type: AerobicType) = dao.update(type.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

private fun AerobicTypeEntity.toDomain(): AerobicType = AerobicType(
    id = id,
    name = name,
    createdAt = createdAt,
)

private fun AerobicType.toEntity(): AerobicTypeEntity = AerobicTypeEntity(
    id = id,
    name = name,
    createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis(),
)
