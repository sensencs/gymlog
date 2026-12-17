package com.example.gymlog.data

import com.example.gymlog.data.local.DayTitleDao
import com.example.gymlog.data.local.DayTitleEntity
import com.example.gymlog.domain.repository.DayTitleRepository
import kotlinx.coroutines.flow.Flow

class RoomDayTitleRepository(private val dao: DayTitleDao) : DayTitleRepository {
    override val all: Flow<List<DayTitleEntity>> = dao.observeAll()

    override suspend fun upsert(date: Long, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            dao.deleteByDate(date)
        } else {
            dao.upsert(DayTitleEntity(date = date, title = trimmed))
        }
    }

    override suspend fun deleteByDate(date: Long) = dao.deleteByDate(date)
}
