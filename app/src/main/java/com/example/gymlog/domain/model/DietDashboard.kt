package com.example.gymlog.domain.model

/**
 * 主页饮食仪表盘单项进度。
 * - current：当日已摄入量（g 或 ml），无记录时为 0；
 * - goal：目标量，null 表示未设置目标（显示“--”，不计算比例）；
 * - fraction：环形进度，限制在 0..1；
 * - percent：完成百分比（可超过 100）。
 */
data class NutrientProgress(
    val current: Double,
    val goal: Double?,
    val fraction: Float,
    val percent: Int,
)

/** 主页饮食仪表盘快照：全天卡路里、三项宏量与饮水进度、推导出的卡路里目标。 */
data class DietDashboard(
    val calories: Int,
    val calorieGoalKcal: Int?,
    val protein: NutrientProgress,
    val carbs: NutrientProgress,
    val fat: NutrientProgress,
    val water: NutrientProgress,
)
