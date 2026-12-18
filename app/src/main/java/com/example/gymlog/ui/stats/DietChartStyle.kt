package com.example.gymlog.ui.stats

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.gymlog.R
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.ui.components.CurveAxisSide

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

/** 饮食图表唯一标签/单位/顺序定义；总曲线、分类曲线与总览共用。 */
val DIET_NUTRIENT_SPECS: List<DietNutrientSpec> = listOf(
    DietNutrientSpec(DietNutrient.CALORIES, R.string.stats_macro_calories),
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

fun DietDailyTotal.valueOf(nutrient: DietNutrient): Double = when (nutrient) {
    DietNutrient.CALORIES -> calories.toDouble()
    DietNutrient.PROTEIN -> proteinGrams
    DietNutrient.FAT -> fatGrams
    DietNutrient.CARBS -> carbsGrams
}

fun dietCategoryNutrient(metric: DietCategoryMetric): DietNutrient = when (metric) {
    DietCategoryMetric.PROTEIN -> DietNutrient.PROTEIN
    DietCategoryMetric.FAT -> DietNutrient.FAT
    DietCategoryMetric.CARBS -> DietNutrient.CARBS
}

fun dietNutrientAxis(nutrient: DietNutrient): CurveAxisSide = when (nutrient) {
    DietNutrient.CALORIES -> CurveAxisSide.LEFT
    DietNutrient.PROTEIN, DietNutrient.FAT, DietNutrient.CARBS -> CurveAxisSide.RIGHT
}
