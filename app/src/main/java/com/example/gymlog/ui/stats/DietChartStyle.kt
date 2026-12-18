package com.example.gymlog.ui.stats

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.gymlog.R
import com.example.gymlog.domain.model.DietDailyTotal

enum class DietNutrient(val unit: String) {
    CALORIES("kcal"),
    PROTEIN("g"),
    FAT("g"),
    CARBS("g"),
}

data class DietNutrientSpec(
    val nutrient: DietNutrient,
    @StringRes val labelRes: Int,
)

/** 总曲线图仅展示三大宏量营养素，统一使用 g；卡路里单独在首个趋势图展示。 */
val DIET_MACRO_SPECS: List<DietNutrientSpec> = listOf(
    DietNutrientSpec(DietNutrient.PROTEIN, R.string.stats_macro_protein),
    DietNutrientSpec(DietNutrient.FAT, R.string.stats_macro_fat),
    DietNutrientSpec(DietNutrient.CARBS, R.string.stats_macro_carbs),
)

/**
 * 饮食曲线统一配色：只在此处定义，UI 其他位置一律通过 dietNutrientColor 取色。
 * 颜色在深/浅色背景均有足够区分度。
 */
private val DIET_NUTRIENT_COLORS: Map<DietNutrient, Color> = mapOf(
    DietNutrient.CALORIES to Color(0xFFFFB74D),
    DietNutrient.PROTEIN to Color(0xFF64B5F6),
    DietNutrient.FAT to Color(0xFFE57373),
    DietNutrient.CARBS to Color(0xFF81C784),
)

fun dietNutrientColor(nutrient: DietNutrient): Color =
    DIET_NUTRIENT_COLORS.getValue(nutrient)

/** 总曲线图序列下标（0=蛋白质,1=脂肪,2=碳水）；卡路里不属于该图，返回 null。 */
fun dietMacroSeriesIndex(nutrient: DietNutrient?): Int? =
    DIET_MACRO_SPECS.indexOfFirst { it.nutrient == nutrient }.takeIf { it >= 0 }

fun DietDailyTotal.valueOf(nutrient: DietNutrient): Double = when (nutrient) {
    DietNutrient.CALORIES -> calories.toDouble()
    DietNutrient.PROTEIN -> proteinGrams
    DietNutrient.FAT -> fatGrams
    DietNutrient.CARBS -> carbsGrams
}
