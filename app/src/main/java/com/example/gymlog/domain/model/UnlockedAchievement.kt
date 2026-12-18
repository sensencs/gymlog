package com.example.gymlog.domain.model

/**
 * 已解锁成就（每个成就仅一条记录）：
 * - level：当前达到的最高等级
 * - unlockedAt：首次解锁时间，多等级升级时保持不变
 * - snapshotValue：达到当前等级/个人纪录时的最佳指标快照
 */
data class UnlockedAchievement(
    val id: Long = 0L,
    val achievementId: String,
    val level: Int,
    val unlockedAt: Long,
    val snapshotValue: Double,
)
