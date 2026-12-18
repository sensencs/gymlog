package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementEvaluation
import com.example.gymlog.domain.model.AchievementEvent
import com.example.gymlog.domain.model.AchievementRuleType
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.repository.AchievementRepository
import kotlinx.coroutines.flow.first

/**
 * 评估并持久化全部成就：
 * - 先读已解锁快照，再由 AchievementEvaluator 做数据驱动评估；
 * - 仅新解锁/更高等级/更高个人纪录才写 Repository；
 * - 每次成功写入发布一条 UI 提示事件；无变化不写不发。
 * 首次 unlockedAt 保留与升级原子条件由 Room DAO 事务兜底。
 */
class SyncAchievementProgressUseCase(
    private val repository: AchievementRepository,
    private val evaluator: AchievementEvaluator = AchievementEvaluator(),
    private val eventBus: AchievementEventBus,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(stats: AchievementStats): List<AchievementEvaluation> {
        val stored = repository.observeUnlocked().first().associateBy { it.achievementId }
        val evaluations = evaluator.evaluateAll(stats, stored.values)
        val updated = stored.toMutableMap()

        for (evaluation in evaluations) {
            val definition = evaluation.definition
            val previous = stored[definition.id]
            val shouldWrite = when (definition.ruleType) {
                AchievementRuleType.FIXED_THRESHOLD ->
                    evaluation.currentLevel > (previous?.level ?: 0)

                AchievementRuleType.PERSONAL_RECORD ->
                    evaluation.currentValue.isFinite() &&
                        evaluation.currentValue > 0.0 &&
                        evaluation.currentValue > (previous?.snapshotValue ?: 0.0)
            }
            if (!shouldWrite) continue

            val timestamp = now()
            val nextLevel = when (definition.ruleType) {
                AchievementRuleType.FIXED_THRESHOLD -> evaluation.currentLevel
                AchievementRuleType.PERSONAL_RECORD ->
                    maxOf(previous?.level ?: 1, evaluation.currentLevel.coerceAtLeast(1))
            }
            val changed = repository.recordUnlock(
                achievementId = definition.id,
                level = nextLevel,
                snapshotValue = evaluation.currentValue,
                timestamp = timestamp,
            )
            if (!changed) continue
            repository.getUnlocked(definition.id)?.let { updated[definition.id] = it }
            val event: AchievementEvent = when {
                previous == null -> AchievementEvent.AchievementUnlocked(
                    achievementId = definition.id,
                    level = nextLevel,
                    value = evaluation.currentValue,
                    occurredAt = timestamp,
                )

                nextLevel > previous.level -> AchievementEvent.AchievementLeveledUp(
                    achievementId = definition.id,
                    level = nextLevel,
                    value = evaluation.currentValue,
                    occurredAt = timestamp,
                )

                else -> AchievementEvent.AchievementRecordUpdated(
                    achievementId = definition.id,
                    value = evaluation.currentValue,
                    occurredAt = timestamp,
                )
            }
            eventBus.publish(event)
        }
        return evaluator.evaluateAll(stats, updated.values)
    }
}
