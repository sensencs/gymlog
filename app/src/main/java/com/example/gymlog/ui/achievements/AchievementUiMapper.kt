package com.example.gymlog.ui.achievements

import com.example.gymlog.domain.model.AchievementCategory
import com.example.gymlog.domain.model.AchievementEvaluation
import com.example.gymlog.domain.model.AchievementRuleType
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.model.MonthlyChallengeEvaluation
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 纯 UI 数据映射：把评估结果转换为展示模型；不计算阈值，不访问 Repository/Android。
 */
object AchievementUiMapper {
    fun toWallItem(evaluation: AchievementEvaluation): AchievementWallItem {
        val definition = evaluation.definition
        val maxLevel = evaluation.maxLevel.coerceAtLeast(1)
        val currentLevel = evaluation.currentLevel.coerceIn(0, maxLevel)
        val focusLevel = if (maxLevel > 1) {
            if (currentLevel >= maxLevel) maxLevel else (currentLevel + 1).coerceAtLeast(1)
        } else {
            1
        }
        val levelAnalogy = definition.levels
            .firstOrNull { it.level == focusLevel }
            ?.analogy
            ?.takeIf { it.isNotBlank() }
        return AchievementWallItem(
            id = definition.id,
            title = definition.title,
            category = definition.category,
            emoji = definition.emoji,
            description = definition.description,
            analogy = levelAnalogy ?: definition.analogy,
            unit = definition.unit,
            ruleType = definition.ruleType,
            currentValue = evaluation.currentValue,
            targetValue = evaluation.targetValue,
            progress = evaluation.progress.coerceIn(0f, 1f),
            currentLevel = currentLevel,
            maxLevel = maxLevel,
            isUnlocked = evaluation.isUnlocked,
            unlockedAt = evaluation.unlockedAt,
            progressText = progressText(evaluation, definition.ruleType, maxLevel, currentLevel),
        )
    }

    fun toWallItems(evaluations: List<AchievementEvaluation>): List<AchievementWallItem> =
        evaluations.map(::toWallItem)

    fun filterItems(
        items: List<AchievementWallItem>,
        category: AchievementWallCategory,
    ): List<AchievementWallItem> = when (category) {
        AchievementWallCategory.ALL -> items
        AchievementWallCategory.MONTHLY_CHALLENGE -> emptyList()
        AchievementWallCategory.STREAK -> items.filter { it.category == AchievementCategory.STREAK }
        AchievementWallCategory.VOLUME -> items.filter { it.category == AchievementCategory.VOLUME }
        AchievementWallCategory.STRENGTH -> items.filter { it.category == AchievementCategory.STRENGTH }
        AchievementWallCategory.HABIT -> items.filter { it.category == AchievementCategory.HABIT }
        AchievementWallCategory.FUN -> items.filter { it.category == AchievementCategory.FUN }
        AchievementWallCategory.PERSONAL_RECORD ->
            items.filter { it.category == AchievementCategory.PERSONAL_RECORD }
    }

    fun recentUnlocked(items: List<AchievementWallItem>, limit: Int = 2): List<AchievementWallItem> =
        items.asSequence()
            .filter { it.isUnlocked && it.unlockedAt != null }
            .sortedWith(
                compareByDescending<AchievementWallItem> { it.unlockedAt }
                    .thenByDescending { it.currentLevel }
                    .thenBy { it.id },
            )
            .take(limit.coerceAtLeast(0))
            .toList()

    fun toMonthlyChallenge(
        evaluation: MonthlyChallengeEvaluation,
        today: java.time.LocalDate = java.time.LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): MonthlyChallengeUi {
        val challenge = evaluation.challenge
        val month = runCatching { YearMonth.parse(challenge.monthKey) }.getOrNull()
        val remainingDays = month
            ?.let { ChronoUnit.DAYS.between(today, it.atEndOfMonth()).coerceAtLeast(0).toInt() }
            ?: 0
        val reward = MonthlyChallengeCatalog.byTemplateId[challenge.templateId]?.rewardText.orEmpty()
        return MonthlyChallengeUi(
            monthKey = challenge.monthKey,
            monthLabel = month?.let { "${it.year}年${it.monthValue}月" } ?: challenge.monthKey,
            templateId = challenge.templateId,
            title = challenge.title,
            description = challenge.description,
            emoji = challenge.emoji,
            unit = challenge.unit,
            currentValue = evaluation.currentValue,
            targetValue = evaluation.targetValue,
            currentValueText = formatAchievementValue(evaluation.currentValue, challenge.unit),
            targetValueText = formatAchievementValue(evaluation.targetValue, challenge.unit),
            progress = evaluation.progress.coerceIn(0f, 1f),
            completed = evaluation.completed,
            completedAt = evaluation.completedAt,
            completedDateText = evaluation.completedAt?.let { formatAchievementDate(it, zoneId) },
            remainingDays = remainingDays,
            rewardText = reward,
        )
    }

    private fun progressText(
        evaluation: AchievementEvaluation,
        ruleType: AchievementRuleType,
        maxLevel: Int,
        currentLevel: Int,
    ): String = when (ruleType) {
        AchievementRuleType.PERSONAL_RECORD ->
            "当前最佳 ${formatAchievementValue(evaluation.currentValue, evaluation.definition.unit)}"

        AchievementRuleType.FIXED_THRESHOLD -> {
            val current = formatAchievementValue(evaluation.currentValue, evaluation.definition.unit)
            val target = formatAchievementValue(evaluation.targetValue, evaluation.definition.unit)
            if (maxLevel > 1) {
                if (currentLevel >= maxLevel) {
                    "已满级 · $current"
                } else {
                    "Lv $currentLevel/$maxLevel · $current / $target"
                }
            } else if (currentLevel >= 1) {
                "已达成 · $current"
            } else {
                "$current / $target"
            }
        }
    }
}
