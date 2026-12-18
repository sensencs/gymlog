package com.example.gymlog.domain.model

enum class AchievementCategory {
    STREAK,
    VOLUME,
    STRENGTH,
    HABIT,
    FUN,
    PERSONAL_RECORD,
}

enum class AchievementRuleType {
    /** 固定阈值，可挂 1..N 个等级；达到最高阈值即最高等级。 */
    FIXED_THRESHOLD,

    /** 个人历史最佳，动态对比上次快照；仅刷新纪录时更新。 */
    PERSONAL_RECORD,
}

/**
 * 单个等级的可达阈值。
 * analogy 按等级补充类比文案（如累计吨位每档对应不同事物）。
 */
data class AchievementLevel(
    val level: Int,
    val threshold: Double,
    val analogy: String = "",
)

/**
 * 成就定义；所有预置项集中在 AchievementCatalog，不允许 UI 按 id 写分支。
 * metric 指向成就/挑战共用的统计指标；ruleType 决定达标与升级方式。
 */
data class AchievementDefinition(
    val id: String,
    val title: String,
    val category: AchievementCategory,
    val description: String,
    val ruleType: AchievementRuleType,
    val levels: List<AchievementLevel>,
    val unit: String,
    val emoji: String,
    val analogy: String,
    val metric: AchievementMetric,
)
