package com.example.gymlog.domain.model

import kotlin.math.roundToInt

/** 饮水调整规则：水杯拖动/数字编辑每格 50ml，单日总量 0–50000ml，水位比例由领域统一计算。 */
object WaterAdjustment {
    const val STEP_ML = 50
    const val MAX_DAY_TOTAL_ML = 50_000
    const val MIN_DAY_TOTAL_ML = 0
    const val DEFAULT_GOAL_ML = 1700
    const val MIN_GOAL_ML = 500
    const val MAX_GOAL_ML = 10_000

    /** 将任意 ml 值取整到最近的 50ml 格子，并钳制在单日合法范围内。 */
    fun snapToStep(rawMl: Float): Int {
        if (!rawMl.isFinite() || rawMl <= 0f) return 0
        return ((rawMl / STEP_ML).roundToInt() * STEP_ML)
            .coerceIn(MIN_DAY_TOTAL_ML, MAX_DAY_TOTAL_ML)
    }

    /** 水位高度 = 今日饮水量 / 目标饮水量，限制在 0..1，避免超过目标时溢出杯子。 */
    fun fillFraction(totalMl: Int, goalMl: Int): Float {
        if (goalMl <= 0) return 0f
        return (totalMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)
    }
}
