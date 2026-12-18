package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AerobicStats
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightRecord
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * AI 对话上下文纯文本格式化：
 * 训练/计划部分复用 BuildAiAnalysisReportUseCase 的输出，
 * 此处仅把饮食、体重、有氧的已有聚合结果格式化为可读上下文，不查询数据库。
 */
internal fun buildAiChatContextText(
    startDate: LocalDate,
    endDate: LocalDate,
    trainingReport: String,
    dietTotals: DietMacroTotals,
    dietTrend: List<DietDailyTotal>,
    weightPoints: List<WeightCurvePoint>,
    latestWeight: WeightRecord?,
    aerobicStats: AerobicStats,
): String {
    val rangeDays = (ChronoUnit.DAYS.between(startDate, endDate) + 1).toInt().coerceAtLeast(1)
    return buildString {
        append(trainingReport.trimEnd())
        append("\n\n")
        append(formatAiDietContext(dietTotals, dietTrend, rangeDays))
        append("\n\n")
        append(formatAiWeightContext(weightPoints, latestWeight))
        append("\n\n")
        append(formatAiAerobicContext(aerobicStats))
        append("\n\n")
        append("数据说明：上述统计仅覆盖 $startDate ~ $endDate；请综合分析训练负荷、饮食营养、体重变化与有氧运动，给出具体可执行建议。")
    }
}

internal fun formatAiDietContext(
    totals: DietMacroTotals,
    trend: List<DietDailyTotal>,
    rangeDays: Int,
): String = buildString {
    appendLine("## 饮食记录与统计（时间范围内）")
    val hasAnyData = totals.calories != 0 ||
        totals.proteinGrams != 0.0 ||
        totals.fatGrams != 0.0 ||
        totals.carbsGrams != 0.0 ||
        totals.fiberGrams != 0.0 ||
        totals.sodiumMg != 0.0 ||
        trend.any {
            it.calories != 0 || it.proteinGrams != 0.0 || it.fatGrams != 0.0 ||
                it.carbsGrams != 0.0 || it.fiberGrams != 0.0 || it.sodiumMg != 0.0
        }
    if (!hasAnyData) {
        append("该时间段没有饮食记录。")
        return@buildString
    }
    val days = rangeDays.coerceAtLeast(1)
    appendLine(
        "区间汇总：总热量 ${totals.calories} kcal；蛋白质 ${aiNumber(totals.proteinGrams)} g；" +
            "脂肪 ${aiNumber(totals.fatGrams)} g；碳水 ${aiNumber(totals.carbsGrams)} g；" +
            "纤维 ${aiNumber(totals.fiberGrams)} g；钠 ${aiNumber(totals.sodiumMg)} mg。",
    )
    appendLine(
        "按自然日日均：热量 ${aiNumber(totals.calories.toDouble() / days)} kcal/天；" +
            "蛋白质 ${aiNumber(totals.proteinGrams / days)} g/天；" +
            "脂肪 ${aiNumber(totals.fatGrams / days)} g/天；" +
            "碳水 ${aiNumber(totals.carbsGrams / days)} g/天。",
    )
    val recordedDays = trend
        .filter {
            it.calories != 0 || it.proteinGrams != 0.0 || it.fatGrams != 0.0 ||
                it.carbsGrams != 0.0 || it.fiberGrams != 0.0 || it.sodiumMg != 0.0
        }
        .sortedBy { it.date }
    if (recordedDays.isEmpty()) {
        append("暂无每日饮食明细。")
    } else {
        appendLine("每日摄入明细（仅有记录的日期）：")
        for (day in recordedDays) {
            appendLine(
                "- ${LocalDate.ofEpochDay(day.date)} | 热量 ${day.calories} kcal | " +
                    "蛋白质 ${aiNumber(day.proteinGrams)} g | 脂肪 ${aiNumber(day.fatGrams)} g | " +
                    "碳水 ${aiNumber(day.carbsGrams)} g",
            )
        }
    }
}.trimEnd()

internal fun formatAiWeightContext(
    points: List<WeightCurvePoint>,
    latestWeight: WeightRecord?,
): String = buildString {
    appendLine("## 体重记录与统计（时间范围内）")
    if (points.isEmpty()) {
        appendLine("该时间段没有体重记录。")
    } else {
        val ordered = points.sortedBy { it.date }
        appendLine("区间内称重天数：${ordered.size} 天。")
        appendLine("每日平均体重：")
        for (point in ordered) {
            appendLine("- ${point.date} | ${aiNumber(point.weightKg)} kg")
        }
        if (ordered.size >= 2) {
            val change = ordered.last().weightKg - ordered.first().weightKg
            appendLine(
                "区间变化：${aiNumber(ordered.first().weightKg)} kg → ${aiNumber(ordered.last().weightKg)} kg" +
                    "（${if (change > 0) "+" else ""}${aiNumber(change)} kg）。",
            )
        } else {
            appendLine("区间变化：仅 1 次称重，无法计算区间变化。")
        }
    }
    if (latestWeight == null) {
        append("当前最新体重：暂无记录。")
    } else {
        append("当前最新体重：${aiNumber(latestWeight.weightKg)} kg（${latestWeight.date}）。")
    }
}.trimEnd()

internal fun formatAiAerobicContext(stats: AerobicStats): String = buildString {
    appendLine("## 有氧运动统计（时间范围内）")
    if (stats.totalCount == 0) {
        append("该时间段没有有氧运动记录。")
        return@buildString
    }
    appendLine(
        "汇总：总时长 ${stats.totalDurationMinutes} 分钟；次数 ${stats.totalCount} 次；" +
            "平均时长 ${aiNumber(stats.averageDurationMinutes)} 分钟/次；" +
            "有记录天数 ${stats.activeDays} 天。" +
            if (stats.hasCalories) "总卡路里 ${stats.totalCalories} kcal。" else "",
    )
    if (stats.typeTotals.isNotEmpty()) {
        appendLine("按有氧类型：")
        for (type in stats.typeTotals) {
            appendLine(
                "- ${type.type}：${type.count} 次，${type.durationMinutes} 分钟" +
                    if (stats.hasCalories) "，${type.calories} kcal" else "",
            )
        }
    }
    val activeDays = stats.dailyTotals.filter { it.count > 0 }.sortedBy { it.date }
    if (activeDays.isNotEmpty()) {
        appendLine("每日有氧（仅有记录的日期）：")
        for (day in activeDays) {
            appendLine(
                "- ${day.date} | ${day.count} 次 | ${day.durationMinutes} 分钟" +
                    if (stats.hasCalories) " | ${day.calories} kcal" else "",
            )
        }
    }
}.trimEnd()

private fun aiNumber(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
