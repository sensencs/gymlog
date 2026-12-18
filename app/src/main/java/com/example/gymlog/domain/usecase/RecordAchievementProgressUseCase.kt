package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementCatalog
import com.example.gymlog.domain.model.AchievementDefinition
import com.example.gymlog.domain.model.AchievementRuleType
import com.example.gymlog.domain.model.UnlockedAchievement
import com.example.gymlog.domain.repository.AchievementRepository

enum class AchievementProgressStatus {
    UNLOCKED,
    LEVELED_UP,
    RECORD_UPDATED,
    UNCHANGED,
    NOT_REACHED,
    UNKNOWN_ACHIEVEMENT,
}

data class AchievementProgressResult(
    val status: AchievementProgressStatus,
    val unlocked: UnlockedAchievement? = null,
)

/**
 * 按集中定义计算单个成就的达标等级并持久化：
 * - FIXED_THRESHOLD：只取达到的最高阈值等级，等级更高才写库；
 * - PERSONAL_RECORD：仅在指标值超过上次快照时更新，个人纪录只升不降；
 * 实际首次 IGNORE/升级/保留首次 unlockedAt 的原子条件由 Repository/DAO 事务兜底。
 */
class RecordAchievementProgressUseCase(
    private val repository: AchievementRepository,
    private val definitions: List<AchievementDefinition> = AchievementCatalog.ALL,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val definitionsById = definitions.associateBy { it.id }

    suspend operator fun invoke(
        achievementId: String,
        metricValue: Double,
    ): AchievementProgressResult {
        val definition = definitionsById[achievementId]
            ?: return AchievementProgressResult(AchievementProgressStatus.UNKNOWN_ACHIEVEMENT)
        if (!metricValue.isFinite() || metricValue < 0.0) {
            return AchievementProgressResult(AchievementProgressStatus.NOT_REACHED)
        }
        val candidateLevel = when (definition.ruleType) {
            AchievementRuleType.FIXED_THRESHOLD -> definition.levels
                .filter { metricValue >= it.threshold }
                .maxByOrNull { it.level }
                ?.level
                ?: return AchievementProgressResult(AchievementProgressStatus.NOT_REACHED)

            AchievementRuleType.PERSONAL_RECORD -> definition.levels.maxByOrNull { it.level }?.level
                ?: return AchievementProgressResult(AchievementProgressStatus.NOT_REACHED)
        }
        val existing = repository.getUnlocked(achievementId)
        val shouldWrite = when (definition.ruleType) {
            AchievementRuleType.FIXED_THRESHOLD -> existing == null || candidateLevel > existing.level
            AchievementRuleType.PERSONAL_RECORD -> existing == null || metricValue > existing.snapshotValue
        }
        if (!shouldWrite) {
            return AchievementProgressResult(AchievementProgressStatus.UNCHANGED, existing)
        }
        val nextLevel = when (definition.ruleType) {
            AchievementRuleType.FIXED_THRESHOLD -> candidateLevel
            AchievementRuleType.PERSONAL_RECORD -> maxOf(existing?.level ?: candidateLevel, candidateLevel)
        }
        val changed = repository.recordUnlock(
            achievementId = achievementId,
            level = nextLevel,
            snapshotValue = metricValue,
            timestamp = now(),
        )
        val updated = repository.getUnlocked(achievementId)
        val status = when {
            !changed -> AchievementProgressStatus.UNCHANGED
            existing == null -> AchievementProgressStatus.UNLOCKED
            nextLevel > existing.level -> AchievementProgressStatus.LEVELED_UP
            else -> AchievementProgressStatus.RECORD_UPDATED
        }
        return AchievementProgressResult(status, updated)
    }
}
