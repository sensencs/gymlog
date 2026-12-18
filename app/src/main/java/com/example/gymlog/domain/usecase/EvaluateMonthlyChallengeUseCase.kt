package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementEvent
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.MonthlyChallengeEvaluation
import com.example.gymlog.domain.repository.MonthlyChallengeRepository

/**
 * 月度挑战评估 + 持久化：
 * - 复用 EnsureMonthlyChallengeUseCase 保证当月模板快照已生成且同月稳定；
 * - 评估达标后仅首次写入 completed/completedAt，并只发布一次完成事件；
 * - 已完成的挑战再次评估保持 completedAt，不重复发事件。
 */
class EvaluateMonthlyChallengeUseCase(
    private val repository: MonthlyChallengeRepository,
    private val evaluator: MonthlyChallengeEvaluator = MonthlyChallengeEvaluator(),
    private val eventBus: AchievementEventBus,
    private val ensureChallenge: EnsureMonthlyChallengeUseCase = EnsureMonthlyChallengeUseCase(repository),
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(
        monthKey: String,
        stats: AchievementStats,
    ): MonthlyChallengeEvaluation? {
        val challenge = ensureChallenge(monthKey) ?: return null
        val evaluation = evaluator.evaluate(stats, challenge)
        if (evaluation.completed && !challenge.completed) {
            val completedAt = now()
            val completion = repository.completeOnce(challenge.monthKey, completedAt) ?: return evaluation
            if (completion.newlyCompleted) {
                eventBus.publish(
                    AchievementEvent.MonthlyChallengeCompleted(
                        monthKey = completion.challenge.monthKey,
                        templateId = completion.challenge.templateId,
                        occurredAt = completion.challenge.completedAt ?: completedAt,
                    ),
                )
            }
            return evaluator.evaluate(stats, completion.challenge)
        }
        return evaluation
    }
}
