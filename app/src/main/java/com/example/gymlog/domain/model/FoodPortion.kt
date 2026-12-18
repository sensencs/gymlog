package com.example.gymlog.domain.model

/**
 * 用户填写的份量单位。
 * 食物成分表只有每 100g 数据，因此这里约定 1 份 = 100g，并在 UI 中明确提示。
 */
enum class FoodPortionUnit(val gramsPerUnit: Double) {
    GRAMS(1.0),
    SERVINGS(100.0),
}

/** 选定食物 + 份量后，按每 100g 数据自动计算的本次摄入量。 */
data class FoodPortionNutrition(
    val grams: Double,
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val fatGrams: Double,
    val carbsGrams: Double,
)
