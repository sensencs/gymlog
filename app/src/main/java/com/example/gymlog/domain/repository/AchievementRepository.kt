package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.UnlockedAchievement
import kotlinx.coroutines.flow.Flow

interface AchievementRepository {
    fun observeUnlocked(): Flow<List<UnlockedAchievement>>

    suspend fun getUnlocked(achievementId: String): UnlockedAchievement?

    /**
     * 持久化解锁/升级：首次使用 INSERT OR IGNORE 保留首次解锁；
     * 已存在时仅当等级更高，或同等级（个人最佳）快照值更高才更新 level/snapshotValue，
     * unlockedAt 始终保留首次解锁时间。返回是否发生写入。
     */
    suspend fun recordUnlock(
        achievementId: String,
        level: Int,
        snapshotValue: Double,
        timestamp: Long,
    ): Boolean
}
