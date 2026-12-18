package com.example.gymlog.data

import com.example.gymlog.data.local.AchievementEventDao
import com.example.gymlog.domain.model.AchievementEventType
import com.example.gymlog.domain.repository.AchievementEventRepository
import kotlinx.coroutines.flow.Flow

class RoomAchievementEventRepository(
    private val dao: AchievementEventDao,
) : AchievementEventRepository {
    override fun observeCount(type: AchievementEventType): Flow<Int> =
        dao.observeCount(type.eventKey)

    override suspend fun getAllCounts(): Map<AchievementEventType, Int> {
        val byKey = dao.getAll().associate { it.eventKey to it.count }
        return AchievementEventType.entries.associateWith { byKey[it.eventKey] ?: 0 }
    }

    override suspend fun increment(type: AchievementEventType, at: Long): Int =
        dao.increment(type.eventKey, at)
}
