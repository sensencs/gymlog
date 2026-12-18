package com.example.gymlog.domain.model

/** 饮食日均：分母仅为有饮食记录的天数，没有记录时为 0 而不是按区间天数稀释。 */
data class DietDailyAverages(
    val calories: Double = 0.0,
    val proteinGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
)

fun calculateDietDailyAverages(
    totals: DietMacroTotals,
    recordedDays: Int,
): DietDailyAverages {
    if (recordedDays <= 0) return DietDailyAverages()
    val days = recordedDays.toDouble()
    return DietDailyAverages(
        calories = totals.calories / days,
        proteinGrams = totals.proteinGrams / days,
        fatGrams = totals.fatGrams / days,
        carbsGrams = totals.carbsGrams / days,
    )
}
