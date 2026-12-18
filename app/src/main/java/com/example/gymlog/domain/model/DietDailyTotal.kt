package com.example.gymlog.domain.model

/** 按天聚合的卡路里（用于周/月统计）。 */
data class DietDailyTotal(
    val date: Long,
    val calories: Int,
    val proteinGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val sodiumMg: Double = 0.0,
)
