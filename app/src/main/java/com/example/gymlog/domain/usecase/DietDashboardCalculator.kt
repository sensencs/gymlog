package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietDashboard
import com.example.gymlog.domain.model.DietGoals
import com.example.gymlog.domain.model.DietGoalRules
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.NutrientProgress
import kotlin.math.roundToInt

/**
 * 主页饮食仪表盘纯计算：
 * - 当日摄入量从 diet_record 汇总（空值按 0 计入合计，与饮食页汇总口径一致）；
 * - 目标为空时进度为 0%、环形不填充；
 * - 卡路里目标仅在三项宏量目标都设置时按 蛋白质 4 / 碳水 4 / 脂肪 9 kcal/g 推导，否则为 null。
 */
object DietDashboardCalculator {
    fun calculate(records: List<DietRecord>, waterMl: Int, goals: DietGoals): DietDashboard {
        val calories = records.sumOf { it.calories ?: 0 }.coerceAtLeast(0)
        val proteinGrams = records.sumOf { it.proteinGrams ?: 0.0 }
        val carbsGrams = records.sumOf { it.carbsGrams ?: 0.0 }
        val fatGrams = records.sumOf { it.fatGrams ?: 0.0 }
        return DietDashboard(
            calories = calories,
            calorieGoalKcal = calorieGoalKcal(goals),
            protein = progress(proteinGrams, goals.proteinG),
            carbs = progress(carbsGrams, goals.carbsG),
            fat = progress(fatGrams, goals.fatG),
            water = progress(waterMl.toDouble(), goals.waterMl),
        )
    }

    fun calorieGoalKcal(goals: DietGoals): Int? {
        val protein = goals.proteinG ?: return null
        val carbs = goals.carbsG ?: return null
        val fat = goals.fatG ?: return null
        return protein * DietGoalRules.KCAL_PER_GRAM_PROTEIN +
            carbs * DietGoalRules.KCAL_PER_GRAM_CARBS +
            fat * DietGoalRules.KCAL_PER_GRAM_FAT
    }

    private fun progress(current: Double, goal: Int?): NutrientProgress {
        val safeCurrent = current.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val goalValue = goal?.takeIf { it > 0 }?.toDouble()
            ?: return NutrientProgress(current = safeCurrent, goal = null, fraction = 0f, percent = 0)
        val ratio = safeCurrent / goalValue
        return NutrientProgress(
            current = safeCurrent,
            goal = goalValue,
            fraction = ratio.coerceIn(0.0, 1.0).toFloat(),
            percent = (ratio * 100.0).roundToInt().coerceAtLeast(0),
        )
    }
}
