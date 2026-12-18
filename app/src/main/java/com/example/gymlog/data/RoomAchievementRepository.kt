package com.example.gymlog.data

import com.example.gymlog.data.local.UnlockedAchievementDao
import com.example.gymlog.data.local.UnlockedAchievementEntity
import com.example.gymlog.domain.model.UnlockedAchievement
import com.example.gymlog.domain.repository.AchievementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomAchievementRepository(
    private val dao: UnlockedAchievementDao,
) : AchievementRepository {
    override fun observeUnlocked(): Flow<List<UnlockedAchievement>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getUnlocked(achievementId: String): UnlockedAchievement? =
        dao.getByAchievementId(achievementId)?.toDomain()

    override suspend fun recordUnlock(
        achievementId: String,
        level: Int,
        snapshotValue: Double,
        timestamp: Long,
    ): Boolean = dao.recordUnlock(achievementId, level, snapshotValue, timestamp)
}

private fun UnlockedAchievementEntity.toDomain(): UnlockedAchievement = UnlockedAchievement(
    id = id,
    achievementId = achievementId,
    level = level,
    unlockedAt = unlockedAt,
    snapshotValue = snapshotValue,
)
