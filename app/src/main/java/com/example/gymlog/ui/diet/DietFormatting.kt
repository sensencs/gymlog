package com.example.gymlog.ui.diet

import com.example.gymlog.domain.model.MealType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun formatDietDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA))

internal fun mealTitle(mealType: MealType): String = when (mealType) {
    MealType.BREAKFAST -> "早餐"
    MealType.LUNCH -> "午餐"
    MealType.DINNER -> "晚餐"
    MealType.SNACK -> "加餐"
}

internal fun formatProteinGrams(value: Double): String =
    java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

internal fun formatFoodNumber(value: Double): String =
    java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
