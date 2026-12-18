package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementCatalog
import com.example.gymlog.domain.model.AchievementDefinition
import com.example.gymlog.domain.model.AchievementEvaluation
import com.example.gymlog.domain.model.AchievementRuleType
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.UnlockedAchievement

/**
 * 数据驱动的成就评估器（纯函数）：
 * - FIXED_THRESHOLD：取满足的最高等级；已持久化等级只升不降，target 为下一级阈值；
 * - PERSONAL_RECORD：首次正有效值解锁，target 为上次最佳快照，超过快照才显示刷新；
 * 本类不写数据库；持久化/事件由 SyncAchievementProgressUseCase 负责。
 */
class AchievementEvaluator(
    private val definitions: List<AchievementDefinition> = AchievementCatalog.ALL,
) {
    fun evaluateAll(
        stats: AchievementStats,
        unlocked: Collection<UnlockedAchievement> = emptyList(),
    ): List<AchievementEvaluation> {
        val byId = unlocked.associateBy { it.achievementId }
        return definitions.map { definition ->
            evaluate(definition, stats, byId[definition.id])
        }
    }

    fun evaluate(
        definition: AchievementDefinition,
        stats: AchievementStats,
        unlocked: UnlockedAchievement? = null,
    ): AchievementEvaluation {
        val currentValue = stats.valueOf(definition.metric)
        return when (definition.ruleType) {
            AchievementRuleType.FIXED_THRESHOLD -> evaluateFixed(definition, currentValue, unlocked)
            AchievementRuleType.PERSONAL_RECORD -> evaluatePersonalRecord(definition, currentValue, unlocked)
        }
    }

    private fun evaluateFixed(
        definition: AchievementDefinition,
        currentValue: Double,
        unlocked: UnlockedAchievement?,
    ): AchievementEvaluation {
        val maxLevel = definition.levels.maxOfOrNull { it.level } ?: 0
        val reachedLevel = definition.levels
            .filter { currentValue >= it.threshold }
            .maxOfOrNull { it.level }
            ?: 0
        val currentLevel = maxOf(reachedLevel, unlocked?.level ?: 0).coerceAtMost(maxLevel)
        val nextLevel = definition.levels
            .filter { it.level > currentLevel }
            .minByOrNull { it.level }
        val targetValue = nextLevel?.threshold
            ?: definition.levels.maxOfOrNull { it.threshold }
            ?: 0.0
        val progress = when {
            maxLevel > 0 && currentLevel >= maxLevel -> 1f
            targetValue > 0.0 -> (currentValue / targetValue).coerceIn(0.0, 1.0).toFloat()
            currentValue > 0.0 -> 1f
            else -> 0f
        }
        return AchievementEvaluation(
            definition = definition,
            currentValue = currentValue,
            targetValue = targetValue,
            progress = progress,
            isUnlocked = currentLevel > 0,
            currentLevel = currentLevel,
            maxLevel = maxLevel,
            unlockedAt = unlocked?.unlockedAt,
        )
    }

    private fun evaluatePersonalRecord(
        definition: AchievementDefinition,
        currentValue: Double,
        unlocked: UnlockedAchievement?,
    ): AchievementEvaluation {
        val validValue = currentValue.isFinite() && currentValue > 0.0
        val storedBest = unlocked?.snapshotValue?.takeIf { it.isFinite() && it > 0.0 }
        val maxLevel = definition.levels.maxOfOrNull { it.level } ?: 1
        val hasAnyRecord = storedBest != null || validValue
        val currentLevel = if (hasAnyRecord) maxOf(1, unlocked?.level ?: 1).coerceAtMost(maxLevel) else 0
        val targetValue = storedBest ?: if (validValue) currentValue else 0.0
        val progress = when {
            currentLevel == 0 -> 0f
            storedBest == null -> 1f
            storedBest > 0.0 -> (currentValue / storedBest).coerceIn(0.0, 1.0).toFloat()
            else -> 0f
        }
        return AchievementEvaluation(
            definition = definition,
            currentValue = currentValue,
            targetValue = targetValue,
            progress = progress,
            isUnlocked = currentLevel > 0,
            currentLevel = currentLevel,
            maxLevel = maxLevel,
            unlockedAt = unlocked?.unlockedAt,
        )
    }
}
