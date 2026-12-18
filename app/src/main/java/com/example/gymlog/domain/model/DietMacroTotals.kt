package com.example.gymlog.domain.model

/** 饮食宏量营养汇总（单日或日期区间）。 */
data class DietMacroTotals(
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val sodiumMg: Double = 0.0,
)
