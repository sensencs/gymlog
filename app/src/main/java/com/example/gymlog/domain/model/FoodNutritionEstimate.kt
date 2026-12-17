package com.example.gymlog.domain.model

data class FoodNutritionEstimate(
    val matchedFoodName: String,
    val estimatedGrams: Double,
    val caloriesKcal: Int,
    val proteinGrams: Double,
)
