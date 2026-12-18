package com.example.gymlog.ui.diet

import com.example.gymlog.domain.model.MealType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

internal fun formatDietDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA))

internal fun mealTitle(mealType: MealType): String = when (mealType) {
    MealType.BREAKFAST -> "早餐"
    MealType.LUNCH -> "午餐"
    MealType.DINNER -> "晚餐"
    MealType.SNACK -> "加餐"
}

/**
 * 饮食汇总/记录共用的克数格式：最多 1 位小数（HALF_UP），无长小数、无空值破折号；
 * null/NaN/无穷回退为 0，由调用方统一追加 g。
 */
internal fun formatMacroGrams(value: Double?): String {
    val safe = value?.takeIf { it.isFinite() } ?: 0.0
    return BigDecimal.valueOf(safe)
        .setScale(1, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}

internal fun formatFoodNumber(value: Double): String =
    java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
