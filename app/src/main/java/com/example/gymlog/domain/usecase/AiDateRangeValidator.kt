package com.example.gymlog.domain.usecase

import java.time.LocalDate

/** 校验 AI 分析日期范围：起止顺序错误或超出合理范围时返回友好提示，不抛异常。 */
object AiDateRangeValidator {
    private val MIN_DATE: LocalDate = LocalDate.of(2000, 1, 1)
    private val MAX_DATE: LocalDate = LocalDate.of(2100, 12, 31)

    fun validate(startDate: LocalDate, endDate: LocalDate): String? = when {
        startDate.isAfter(endDate) -> "开始日期不能晚于结束日期"
        startDate.isBefore(MIN_DATE) || endDate.isAfter(MAX_DATE) ->
            "日期范围需在 2000-01-01 ~ 2100-12-31 之间"
        else -> null
    }
}
