package com.example.gymlog.domain.model

/**
 * 中国食物成分表条目：所有营养值统一按每 100g 可食部存储。
 * code 使用上游 foodCode（仅用于候选去重/展示），name 为上游食物名。
 */
data class FoodNutritionEntry(
    val code: String,
    val name: String,
    val category: String,
    val englishName: String = "",
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
)
