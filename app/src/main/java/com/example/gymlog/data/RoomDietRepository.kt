package com.example.gymlog.data

import com.example.gymlog.data.local.DietRecordDao
import com.example.gymlog.data.local.DietRecordEntity
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.repository.DietRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomDietRepository(private val dao: DietRecordDao) : DietRepository {
    override fun observeAll(): Flow<List<DietRecord>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeByDate(date: Long): Flow<List<DietRecord>> =
        dao.observeByDate(date).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: Long): DietRecord? = dao.getById(id)?.toDomain()

    override suspend fun insert(record: DietRecord): Long =
        dao.insert(record.copy(id = 0L).toEntity())

    override suspend fun update(record: DietRecord) {
        require(record.id > 0L) { "更新饮食记录必须带有效 id" }
        dao.update(record.toEntity())
    }

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

private fun DietRecordEntity.toDomain(): DietRecord = DietRecord(
    id = id,
    date = date,
    mealType = mealType,
    foodName = foodName,
    amount = amount,
    calories = calories,
    note = note,
)

private fun DietRecord.toEntity(): DietRecordEntity = DietRecordEntity(
    id = id,
    date = date,
    mealType = mealType,
    foodName = foodName,
    amount = amount,
    calories = calories,
    note = note,
)
