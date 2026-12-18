package com.example.gymlog.data

import com.example.gymlog.data.local.AerobicRecordDao
import com.example.gymlog.data.local.AerobicRecordEntity
import com.example.gymlog.domain.model.AerobicRecord
import com.example.gymlog.domain.repository.AerobicRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomAerobicRepository(private val dao: AerobicRecordDao) : AerobicRepository {
    override fun observeAll(): Flow<List<AerobicRecord>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeRange(startDate: LocalDate, endDate: LocalDate): Flow<List<AerobicRecord>> =
        dao.observeRange(startDate.toEpochDay(), endDate.toEpochDay())
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getRange(startDate: LocalDate, endDate: LocalDate): List<AerobicRecord> =
        dao.getRange(startDate.toEpochDay(), endDate.toEpochDay()).map { it.toDomain() }

    override suspend fun getById(id: Long): AerobicRecord? = dao.getById(id)?.toDomain()

    override suspend fun upsert(record: AerobicRecord): Long = dao.upsert(record.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

private fun AerobicRecordEntity.toDomain(): AerobicRecord = AerobicRecord(
    id = id,
    date = LocalDate.ofEpochDay(date),
    type = type,
    durationMinutes = durationMinutes,
    calories = calories,
    distanceKm = distanceKm,
    note = note,
)

private fun AerobicRecord.toEntity(): AerobicRecordEntity = AerobicRecordEntity(
    id = id,
    date = date.toEpochDay(),
    type = type,
    durationMinutes = durationMinutes,
    calories = calories,
    distanceKm = distanceKm,
    note = note,
)
