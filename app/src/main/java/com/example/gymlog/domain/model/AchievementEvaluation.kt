package com.example.gymlog.domain.model

/**
 * 单个成就的评估视图：UI/后续提示只消费此结果，不再自行比较阈值。
 * targetValue 为“当前等级之后的下一等级阈值”；满级时为最高阈值。
 * 固定成就的 currentLevel 只升不降；个人纪录的 targetValue 为上次最佳快照。
 */
data class AchievementEvaluation(
    val definition: AchievementDefinition,
    val currentValue: Double,
    val targetValue: Double,
    val progress: Float,
    val isUnlocked: Boolean,
    val currentLevel: Int,
    val maxLevel: Int,
    val unlockedAt: Long?,
)

/** 月度挑战评估视图；completed 可能是评估推导的达标或 Room 中已持久化的完成态。 */
data class MonthlyChallengeEvaluation(
    val challenge: MonthlyChallenge,
    val currentValue: Double,
    val targetValue: Double,
    val progress: Float,
    val completed: Boolean,
    val completedAt: Long?,
)
