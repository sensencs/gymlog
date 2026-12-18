package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.FoodNutritionEstimate
import com.example.gymlog.domain.repository.FoodNutritionRepository
import kotlin.math.roundToInt

/**
 * 按本地常见食物表估算卡路里、蛋白质、脂肪与碳水：
 * - 食物名匹配精确名/别名，或输入中包含的食物名（如 "水煮鸡胸肉"）
 * - 份量支持 g/kg/ml/克/千克/毫升；碗/杯/个/片/份等按食物表 servingGrams 估算；
 *   支持小数、范围均值、半/一/两等中文数字；空份量按 1 份。
 * 匹配/份量无法识别时返回 null，让用户手填。
 */
class EstimateFoodNutritionUseCase(private val repository: FoodNutritionRepository) {
    operator fun invoke(foodName: String, amount: String): FoodNutritionEstimate? {
        val entry = repository.find(foodName) ?: return null
        val grams = estimateGrams(amount, entry.servingGrams) ?: return null
        val calories = (entry.kcalPer100g * grams / 100.0).roundToInt()
        val protein = (entry.proteinPer100g * grams / 100.0 * 10.0).roundToInt() / 10.0
        val fat = (entry.fatPer100g * grams / 100.0 * 10.0).roundToInt() / 10.0
        val carbs = (entry.carbsPer100g * grams / 100.0 * 10.0).roundToInt() / 10.0
        return FoodNutritionEstimate(
            matchedFoodName = entry.name,
            estimatedGrams = grams,
            caloriesKcal = calories,
            proteinGrams = protein,
            fatGrams = fat,
            carbsGrams = carbs,
        )
    }
}

internal fun estimateGrams(amount: String, servingGrams: Double): Double? {
    if (servingGrams <= 0.0) return null
    val raw = amount.trim().lowercase()
    if (raw.isEmpty()) return servingGrams
    val normalized = raw
        .replace("半", "0.5")
        .replace("两", "2")
        .replace("一", "1")
        .replace("二", "2")
        .replace("三", "3")
        .replace("四", "4")
        .replace("五", "5")
        .replace("六", "6")
        .replace("七", "7")
        .replace("八", "8")
        .replace("九", "9")
        .replace("十", "10")
        .replace(",", ".")
        .replace("，", ".")

    val range = Regex("(\\d+(?:\\.\\d+)?)\\s*[-~–—到至]\\s*(\\d+(?:\\.\\d+)?)").find(normalized)
    val value = if (range != null) {
        val a = range.groupValues[1].toDoubleOrNull()
        val b = range.groupValues[2].toDoubleOrNull()
        if (a != null && b != null) (a + b) / 2.0 else null
    } else {
        Regex("\\d+(?:\\.\\d+)?").find(normalized)?.value?.toDoubleOrNull()
    } ?: return servingGrams

    return when {
        "kg" in normalized || "千克" in normalized || "公斤" in normalized -> value * 1000.0
        "g" in normalized || "克" in normalized -> value
        "ml" in normalized || "毫升" in normalized -> value
        else -> value * servingGrams
    }.takeIf { it > 0.0 }
}
