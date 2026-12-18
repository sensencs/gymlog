package com.example.gymlog.domain.model

data class DietDaySummary(
    val dateEpochDay: Long,
    val meals: List<DietMealSection>,
    val totalCalories: Int,
    val totalProteinGrams: Double,
    val totalFatGrams: Double = 0.0,
    val totalCarbsGrams: Double = 0.0,
    val totalFiberGrams: Double = 0.0,
    val totalSodiumMg: Double = 0.0,
)
