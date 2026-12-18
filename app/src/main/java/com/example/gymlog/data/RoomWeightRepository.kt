package com.example.gymlog.data

import com.example.gymlog.data.local.WeightDailyAggregateRow
import com.example.gymlog.data.local.WeightRecordDao
import com.example.gymlog.data.local.WeightRecordEntity
import com.example.gymlog.domain.model.WeightDailyAggregate
import com.example.gymlog.domain.model.WeightRecord
import com.example.gymlog.domain.repository.WeightRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomWeightRepository(private val dao: WeightRecordDao) : WeightRepository {
    override fun observeAll(): Flow<List<WeightRecord>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<WeightRecord>> =
        dao.observeRange(startDate.toString(), endDate.toString())
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeDailyAggregates(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<WeightDailyAggregate>> =
        dao.observeDailyAggregates(startDate.toString(), endDate.toString())
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeLatest(): Flow<WeightRecord?> =
        dao.observeLatest().map { it?.toDomain() }

    override suspend fun getById(id: Long): WeightRecord? = dao.getById(id)?.toDomain()

    override suspend fun getRange(startDate: LocalDate, endDate: LocalDate): List<WeightRecord> =
        dao.getRange(startDate.toString(), endDate.toString()).map { it.toDomain() }

    override suspend fun getLatest(): WeightRecord? = dao.getLatest()?.toDomain()

    override suspend fun getDailyAggregates(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<WeightDailyAggregate> =
        dao.getDailyAggregates(startDate.toString(), endDate.toString())
            .map { it.toDomain() }

    override suspend fun insert(record: WeightRecord): Long =
        dao.insert(record.copy(id = 0L).toEntity())

    override suspend fun update(record: WeightRecord) {
        require(record.id > 0L) { "更新体重记录必须带有效 id" }
        dao.update(record.toEntity())
    }

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

private fun WeightRecordEntity.toDomain(): WeightRecord = WeightRecord(
    id = id,
    date = LocalDate.parse(date),
    weightKg = weightKg,
    note = note,
)

private fun WeightRecord.toEntity(): WeightRecordEntity = WeightRecordEntity(
    id = id,
    date = date.toString(),
    weightKg = weightKg,
    note = note,
)

private fun WeightDailyAggregateRow.toDomain(): WeightDailyAggregate = WeightDailyAggregate(
    date = LocalDate.parse(date),
    averageWeightKg = averageWeightKg,
    entriesCount = entriesCount,
)
