package com.example.gymlog.domain.model

/** 统计聚合需要持久化的非派生事件计数类型（其余指标从既有业务数据推导）。 */
enum class AchievementEventType(val eventKey: String) {
    AI_PLAN_SYNC("ai_plan_sync"),
    CSV_EXPORT("csv_export"),
}

/**
 * 评估写入成功后发给后续 UI 提示的事件。
 * 事件只描述发生了什么；展示需要的标题/奖励由 UI 根据 id 从集中定义读取，避免事件里重复文案。
 */
sealed interface AchievementEvent {
    val occurredAt: Long

    data class AchievementUnlocked(
        val achievementId: String,
        val level: Int,
        val value: Double,
        override val occurredAt: Long,
    ) : AchievementEvent

    data class AchievementLeveledUp(
        val achievementId: String,
        val level: Int,
        val value: Double,
        override val occurredAt: Long,
    ) : AchievementEvent

    data class AchievementRecordUpdated(
        val achievementId: String,
        val value: Double,
        override val occurredAt: Long,
    ) : AchievementEvent

    data class MonthlyChallengeCompleted(
        val monthKey: String,
        val templateId: String,
        override val occurredAt: Long,
    ) : AchievementEvent
}
