package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UnlockedAchievementDao {
    @Query("SELECT * FROM unlocked_achievement ORDER BY unlockedAt DESC, achievementId ASC")
    abstract fun observeAll(): Flow<List<UnlockedAchievementEntity>>

    @Query("SELECT * FROM unlocked_achievement WHERE achievementId = :achievementId LIMIT 1")
    abstract suspend fun getByAchievementId(achievementId: String): UnlockedAchievementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIgnore(entity: UnlockedAchievementEntity): Long

    @Query(
        """
        UPDATE unlocked_achievement
        SET level = :level, snapshotValue = :snapshotValue
        WHERE achievementId = :achievementId
        """,
    )
    protected abstract suspend fun updateProgress(achievementId: String, level: Int, snapshotValue: Double): Int

    /**
     * 事务内首次解锁/升级：
     * - 无记录：INSERT OR IGNORE 写入首次解锁时间；
     * - 已有更高等级或同等级更高个人纪录：仅更新 level/snapshotValue，unlockedAt 保持首次解锁时间；
     * - 未超过：不改写。
     */
    @Transaction
    open suspend fun recordUnlock(
        achievementId: String,
        level: Int,
        snapshotValue: Double,
        timestamp: Long,
    ): Boolean {
        val existing = getByAchievementId(achievementId)
        if (existing == null) {
            return insertIgnore(
                UnlockedAchievementEntity(
                    achievementId = achievementId,
                    level = level,
                    unlockedAt = timestamp,
                    snapshotValue = snapshotValue,
                ),
            ) > 0L
        }
        val shouldUpdate = level > existing.level ||
            (level == existing.level && snapshotValue > existing.snapshotValue)
        if (!shouldUpdate) return false
        updateProgress(achievementId, level, snapshotValue)
        return true
    }
}
