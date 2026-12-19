package com.example.gymlog.domain.model

/**
 * 每日饮食目标：蛋白质/碳水/脂肪为 null 表示未设置（不显示进度）；
 * 饮水目标始终有效，默认 1700ml（与饮食页共用同一设置）。
 */
data class DietGoals(
    val proteinG: Int? = null,
    val carbsG: Int? = null,
    val fatG: Int? = null,
    val waterMl: Int = WaterAdjustment.DEFAULT_GOAL_ML,
)

/** 饮食目标规则常量：宏量目标范围与三大营养素换算系数（Atwater）。 */
object DietGoalRules {
    const val MIN_MACRO_GOAL_G = 1
    const val MAX_MACRO_GOAL_G = 1000
    const val KCAL_PER_GRAM_PROTEIN = 4
    const val KCAL_PER_GRAM_CARBS = 4
    const val KCAL_PER_GRAM_FAT = 9
}
