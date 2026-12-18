package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.model.MonthlyChallengeEvaluation
import com.example.gymlog.domain.model.MonthlyChallengeTemplate

/**
 * 月度挑战纯评估器：用模板的 metric 从 stats.monthlyValueOf 读取当月值（不拿全局累计），
 * 与挑战快照 targetValue 比较计算进度与完成状态。完成后只记录一次的持久化由后续 UseCase/DAO 处理。
 */
class MonthlyChallengeEvaluator(
    private val templates: Map<String, MonthlyChallengeTemplate> = MonthlyChallengeCatalog.byTemplateId,
) {
    fun evaluate(
        stats: AchievementStats,
        challenge: MonthlyChallenge,
    ): MonthlyChallengeEvaluation {
        val template = templates[challenge.templateId]
        val currentValue = template?.let { stats.monthlyValueOf(it.metric) } ?: 0.0
        val targetValue = challenge.targetValue
        val progress = when {
            targetValue > 0.0 -> (currentValue / targetValue).coerceIn(0.0, 1.0).toFloat()
            currentValue >= targetValue -> 1f
            else -> 0f
        }
        val reachedNow = template != null && currentValue >= targetValue
        return MonthlyChallengeEvaluation(
            challenge = challenge,
            currentValue = currentValue,
            targetValue = targetValue,
            progress = progress,
            completed = challenge.completed || reachedNow,
            completedAt = challenge.completedAt,
        )
    }
}
