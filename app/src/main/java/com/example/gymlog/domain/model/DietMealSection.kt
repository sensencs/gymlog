package com.example.gymlog.domain.model

data class DietMealSection(
    val mealType: MealType,
    val records: List<DietRecord>,
    val subtotalCalories: Int,
    val subtotalProteinGrams: Double,
    val subtotalFatGrams: Double = 0.0,
    val subtotalCarbsGrams: Double = 0.0,
    val subtotalFiberGrams: Double = 0.0,
    val subtotalSodiumMg: Double = 0.0,
)
