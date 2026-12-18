package com.example.gymlog.domain.model

/** 月度挑战模板：规则集中在这个数据结构，月度生成时只复制模板快照到 Room。 */
data class MonthlyChallengeTemplate(
    val templateId: String,
    val title: String,
    val description: String,
    val ruleType: AchievementRuleType,
    val targetValue: Double,
    val unit: String,
    val emoji: String,
    val rewardText: String,
    /** 指向与成就共用的统计指标，后续聚合按月份范围计算同一份值。 */
    val metric: AchievementMetric,
)

/** 某个月份已生成的挑战快照；完成后由后续评估步骤写 completed/completedAt。 */
data class MonthlyChallenge(
    val id: Long = 0L,
    val monthKey: String,
    val templateId: String,
    val title: String,
    val description: String,
    val targetValue: Double,
    val unit: String,
    val emoji: String,
    val completed: Boolean = false,
    val completedAt: Long? = null,
)

/** completeOnce 的结果：newlyCompleted 标明本次调用是否真正完成了挑战，用于事件只发一次。 */
data class MonthlyChallengeCompletion(
    val challenge: MonthlyChallenge,
    val newlyCompleted: Boolean,
)
