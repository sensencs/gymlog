package com.example.gymlog.domain.model

/** 本地常见食物营养表条目（每 100g 估算值，servingGrams 为 1 份/个/杯等的估算克重）。 */
data class FoodNutritionEntry(
    val name: String,
    val aliases: List<String> = emptyList(),
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val servingGrams: Double,
    val fatPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
)
