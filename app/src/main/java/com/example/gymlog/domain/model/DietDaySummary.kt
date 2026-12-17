package com.example.gymlog.domain.model

data class DietDaySummary(
    val dateEpochDay: Long,
    val meals: List<DietMealSection>,
    val totalCalories: Int,
    val totalProteinGrams: Double,
)
