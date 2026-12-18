package com.example.gymlog.domain.model

import java.time.LocalDate

/** 体重区间曲线点：日期 + 当日平均体重（无记录日期不生成点）。 */
data class WeightCurvePoint(
    val date: LocalDate,
    val weightKg: Double,
)
