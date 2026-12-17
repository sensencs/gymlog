package com.example.gymlog.domain.model

data class DietMealSection(
    val mealType: MealType,
    val records: List<DietRecord>,
    val subtotalCalories: Int,
    val subtotalProteinGrams: Double,
)
