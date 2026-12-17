package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.FoodNutritionEntry

interface FoodNutritionRepository {
    fun find(foodName: String): FoodNutritionEntry?
}
