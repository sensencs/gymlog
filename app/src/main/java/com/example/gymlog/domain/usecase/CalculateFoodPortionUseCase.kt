package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.model.FoodPortionNutrition
import com.example.gymlog.domain.model.FoodPortionUnit
import kotlin.math.roundToInt

/** 每 100g 食物数据 + 用户份量 -> 本次摄入；计算全部在领域层，UI 只展示结果。 */
class CalculateFoodPortionUseCase {
    operator fun invoke(
        food: FoodNutritionEntry,
        amount: Double,
        unit: FoodPortionUnit,
    ): FoodPortionNutrition? {
        if (!amount.isFinite() || amount <= 0.0) return null
        val grams = amount * unit.gramsPerUnit
        if (!grams.isFinite() || grams <= 0.0 || grams > MAX_GRAMS) return null
        return FoodPortionNutrition(
            grams = grams,
            caloriesKcal = (food.kcalPer100g * grams / 100.0).roundToInt(),
            proteinGrams = roundOneDecimal(food.proteinPer100g * grams / 100.0),
            fatGrams = roundOneDecimal(food.fatPer100g * grams / 100.0),
            carbsGrams = roundOneDecimal(food.carbsPer100g * grams / 100.0),
        )
    }

    private fun roundOneDecimal(value: Double): Double =
        (value * 10.0).roundToInt() / 10.0

    private companion object {
        const val MAX_GRAMS = 100_000.0
    }
}
