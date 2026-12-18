package com.example.gymlog.ui.achievements

import com.example.gymlog.domain.model.AchievementCategory
import com.example.gymlog.domain.model.AchievementRuleType

enum class AchievementWallCategory {
    ALL,
    STREAK,
    VOLUME,
    STRENGTH,
    HABIT,
    FUN,
    PERSONAL_RECORD,
    MONTHLY_CHALLENGE,
}

/** 成就墙/主页共用的只读卡片模型；展示字段均由 UiMapper 从评估结果映射。 */
data class AchievementWallItem(
    val id: String,
    val title: String,
    val category: AchievementCategory,
    val emoji: String,
    val description: String,
    val analogy: String,
    val unit: String,
    val ruleType: AchievementRuleType,
    val currentValue: Double,
    val targetValue: Double,
    val progress: Float,
    val currentLevel: Int,
    val maxLevel: Int,
    val isUnlocked: Boolean,
    val unlockedAt: Long?,
    val progressText: String,
)

data class MonthlyChallengeUi(
    val monthKey: String,
    val monthLabel: String,
    val templateId: String,
    val title: String,
    val description: String,
    val emoji: String,
    val unit: String,
    val currentValue: Double,
    val targetValue: Double,
    val currentValueText: String,
    val targetValueText: String,
    val progress: Float,
    val completed: Boolean,
    val completedAt: Long?,
    val completedDateText: String?,
    val remainingDays: Int,
    val rewardText: String,
)

data class AchievementSummaryUi(
    val unlockedCount: Int,
    val totalCount: Int,
    val recentUnlocked: List<AchievementWallItem>,
)

enum class AchievementNotificationKind {
    UNLOCKED,
    LEVELED_UP,
    RECORD_UPDATED,
    MONTHLY_CHALLENGE_COMPLETED,
}

/** 共享提示队列项：只携带展示数据，不包含阈值判断。 */
data class AchievementNotification(
    val id: Long,
    val kind: AchievementNotificationKind,
    val dedupeKey: String,
    val title: String,
    val emoji: String,
    val level: Int = 1,
    val value: Double = 0.0,
    val unit: String = "",
    val detail: String = "",
    val monthKey: String? = null,
)

/**
 * 主页与成就墙唯一的 UiState。
 * visibleItems 为 ViewModel 按 selectedCategory 过滤后的结果，UI 不重新按分类判断。
 */
data class AchievementUiState(
    val isLoading: Boolean = true,
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val recentUnlocked: List<AchievementWallItem> = emptyList(),
    val monthlyChallenge: MonthlyChallengeUi? = null,
    val selectedCategory: AchievementWallCategory = AchievementWallCategory.ALL,
    val allItems: List<AchievementWallItem> = emptyList(),
    val visibleItems: List<AchievementWallItem> = emptyList(),
    val notifications: List<AchievementNotification> = emptyList(),
    val errorMessage: String? = null,
)
