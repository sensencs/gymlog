package com.example.gymlog.domain.model

/**
 * 一条饮食记录。date 与现有训练记录一致，使用 LocalDate.toEpochDay()。
 * calories 为空表示尚未填写；amount 保留用户输入的原始份量文本（如 "100g"、"1碗"）。
 */
data class DietRecord(
    val id: Long = 0L,
    val date: Long,
    val mealType: MealType,
    val foodName: String,
    val amount: String,
    val calories: Int? = null,
    val note: String? = null,
    val proteinGrams: Double? = null,
    val fatGrams: Double? = null,
    val carbsGrams: Double? = null,
    val fiberGrams: Double? = null,
    val sodiumMg: Double? = null,
)
