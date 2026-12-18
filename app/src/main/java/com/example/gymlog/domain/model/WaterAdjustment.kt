package com.example.gymlog.domain.model

import kotlin.math.ceil
import kotlin.math.roundToInt

/** 饮水调整规则：滑块每格 50ml，单日总量 0–50000ml，所有入口共用同一套规则。 */
object WaterAdjustment {
    const val STEP_ML = 50
    const val MAX_DAY_TOTAL_ML = 50_000
    const val MIN_DAY_TOTAL_ML = 0
    private const val MIN_SLIDER_MAX_ML = 3_000

    fun snapSliderValue(rawMl: Float): Int {
        if (!rawMl.isFinite() || rawMl <= 0f) return 0
        return ((rawMl / STEP_ML).roundToInt() * STEP_ML)
            .coerceIn(MIN_DAY_TOTAL_ML, MAX_DAY_TOTAL_ML)
    }

    /** 滑块最大值按 50 向上取整，至少覆盖目标、当前累计及基础 3000ml 视野。 */
    fun sliderMaxMl(totalMl: Int, goalMl: Int): Int {
        val rawMax = maxOf(totalMl, goalMl, MIN_SLIDER_MAX_ML).coerceAtMost(MAX_DAY_TOTAL_ML)
        val rounded = (ceil(rawMax / STEP_ML.toDouble()).toInt() * STEP_ML).coerceAtLeast(STEP_ML)
        return rounded
    }

}
