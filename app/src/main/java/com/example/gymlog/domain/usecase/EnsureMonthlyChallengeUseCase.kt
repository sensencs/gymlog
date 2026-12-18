package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.repository.MonthlyChallengeRepository

/**
 * 每月首次检查当月挑战：已有则原样返回；没有则按稳定模板生成并 INSERT OR IGNORE 写入 Room。
 * Room 的 monthKey 唯一索引 + IGNORE 保证并发/重复调用不会产生第二份挑战。
 */
class EnsureMonthlyChallengeUseCase(
    private val repository: MonthlyChallengeRepository,
    private val selectTemplate: SelectMonthlyChallengeTemplateUseCase = SelectMonthlyChallengeTemplateUseCase(),
) {
    suspend operator fun invoke(monthKey: String): MonthlyChallenge? {
        val month = parseMonthKey(monthKey) ?: return null
        val normalizedMonthKey = month.toString()
        repository.getByMonthKey(normalizedMonthKey)?.let { return it }
        val template = selectTemplate(normalizedMonthKey) ?: return null
        val candidate = MonthlyChallenge(
            monthKey = normalizedMonthKey,
            templateId = template.templateId,
            title = template.title,
            description = template.description,
            targetValue = template.targetValue,
            unit = template.unit,
            emoji = template.emoji,
            completed = false,
            completedAt = null,
        )
        return repository.insertIfAbsent(candidate)
    }
}
