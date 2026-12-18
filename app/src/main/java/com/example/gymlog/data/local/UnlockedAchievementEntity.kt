package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 已解锁成就表。achievementId 唯一：每个成就一行；
 * unlockedAt 记录首次解锁时间，多等级升级只更新 level/snapshotValue。
 */
@Entity(
    tableName = "unlocked_achievement",
    indices = [Index(value = ["achievementId"], unique = true)],
)
data class UnlockedAchievementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val achievementId: String,
    val level: Int,
    val unlockedAt: Long,
    val snapshotValue: Double,
)
