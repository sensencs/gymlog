package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.model.MonthlyChallengeTemplate
import java.time.YearMonth
import java.time.format.DateTimeParseException
import java.util.regex.Pattern

/** 按 yyyy-MM 的月份序号取模选择模板：同一个月始终得到同一模板，跨月轮换可复现。 */
class SelectMonthlyChallengeTemplateUseCase(
    private val templates: List<MonthlyChallengeTemplate> = MonthlyChallengeCatalog.TEMPLATES,
) {
    operator fun invoke(monthKey: String): MonthlyChallengeTemplate? {
        val month = parseMonthKey(monthKey) ?: return null
        if (templates.isEmpty()) return null
        val monthIndex = month.year * 12 + (month.monthValue - 1)
        return templates[Math.floorMod(monthIndex, templates.size)]
    }
}

internal fun parseMonthKey(monthKey: String): YearMonth? {
    if (!MONTH_KEY_PATTERN.matcher(monthKey).matches()) return null
    return try {
        YearMonth.parse(monthKey)
    } catch (_: DateTimeParseException) {
        null
    }
}

private val MONTH_KEY_PATTERN: Pattern = Pattern.compile("\\d{4}-\\d{2}")
