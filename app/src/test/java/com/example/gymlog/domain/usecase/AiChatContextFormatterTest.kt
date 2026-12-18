package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AerobicDailyTotal
import com.example.gymlog.domain.model.AerobicStats
import com.example.gymlog.domain.model.AerobicTypeTotal
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightRecord
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatContextFormatterTest {
    private val start = LocalDate.of(2026, 12, 14)
    private val end = LocalDate.of(2026, 12, 20)

    @Test
    fun contextContainsTrainingReportAndDietWeightAerobicAggregates() {
        val text = buildAiChatContextText(
            startDate = start,
            endDate = end,
            trainingReport = "===== GymLog AI 分析输入 =====\n实际训练记录：杠铃卧推 60kg×8",
            dietTotals = DietMacroTotals(
                calories = 700,
                proteinGrams = 70.0,
                fatGrams = 20.0,
                carbsGrams = 100.0,
                fiberGrams = 10.0,
                sodiumMg = 1000.0,
            ),
            dietTrend = listOf(
                DietDailyTotal(date = LocalDate.of(2026, 12, 15).toEpochDay(), calories = 700, proteinGrams = 70.0, fatGrams = 20.0, carbsGrams = 100.0),
                DietDailyTotal(date = LocalDate.of(2026, 12, 16).toEpochDay(), calories = 0),
            ),
            weightPoints = listOf(
                WeightCurvePoint(LocalDate.of(2026, 12, 14), 60.0),
                WeightCurvePoint(LocalDate.of(2026, 12, 20), 59.0),
            ),
            latestWeight = WeightRecord(date = LocalDate.of(2026, 12, 20), weightKg = 59.0),
            aerobicStats = AerobicStats(
                totalDurationMinutes = 75,
                totalCount = 2,
                totalCalories = 500,
                hasCalories = true,
                averageDurationMinutes = 37.5,
                activeDays = 2,
                dailyTotals = listOf(
                    AerobicDailyTotal(LocalDate.of(2026, 12, 15), 30, 1, 300),
                    AerobicDailyTotal(LocalDate.of(2026, 12, 16), 45, 1, 200),
                ),
                typeTotals = listOf(
                    AerobicTypeTotal("跑步", 45, 1, 300),
                    AerobicTypeTotal("骑行", 30, 1, 200),
                ),
            ),
        )
        listOf(
            "实际训练记录：杠铃卧推 60kg×8",
            "## 饮食记录与统计（时间范围内）",
            "区间汇总：总热量 700 kcal；蛋白质 70 g；脂肪 20 g；碳水 100 g；纤维 10 g；钠 1000 mg。",
            "按自然日日均：热量 100 kcal/天；蛋白质 10 g/天；脂肪 2.86 g/天；碳水 14.29 g/天。",
            "- 2026-12-15 | 热量 700 kcal | 蛋白质 70 g | 脂肪 20 g | 碳水 100 g",
            "## 体重记录与统计（时间范围内）",
            "区间内称重天数：2 天。",
            "区间变化：60 kg → 59 kg（-1 kg）。",
            "当前最新体重：59 kg（2026-12-20）。",
            "## 有氧运动统计（时间范围内）",
            "汇总：总时长 75 分钟；次数 2 次；平均时长 37.5 分钟/次；有记录天数 2 天。总卡路里 500 kcal。",
            "- 跑步：1 次，45 分钟，300 kcal",
            "- 骑行：1 次，30 分钟，200 kcal",
            "- 2026-12-15 | 1 次 | 30 分钟 | 300 kcal",
            "数据说明：上述统计仅覆盖 2026-12-14 ~ 2026-12-20",
        ).forEach { expected ->
            assertTrue("Missing: $expected\n$text", text.contains(expected))
        }
        assertFalse(text.contains("2026-12-16 | 热量 0 kcal"))
    }

    @Test
    fun emptyDataSectionsAreSafeAndExplicit() {
        val text = buildAiChatContextText(
            startDate = start,
            endDate = end,
            trainingReport = "===== GymLog AI 分析输入 =====",
            dietTotals = DietMacroTotals(),
            dietTrend = emptyList(),
            weightPoints = emptyList(),
            latestWeight = null,
            aerobicStats = AerobicStats(),
        )
        listOf(
            "该时间段没有饮食记录。",
            "该时间段没有体重记录。",
            "当前最新体重：暂无记录。",
            "该时间段没有有氧运动记录。",
        ).forEach { expected ->
            assertTrue("Missing: $expected\n$text", text.contains(expected))
        }
    }

    @Test
    fun singleWeightPointDoesNotClaimRangeChange() {
        val text = formatAiWeightContext(
            points = listOf(WeightCurvePoint(LocalDate.of(2026, 12, 18), 60.0)),
            latestWeight = WeightRecord(date = LocalDate.of(2026, 12, 18), weightKg = 60.0),
        )
        assertTrue(text.contains("仅 1 次称重，无法计算区间变化"))
        assertTrue(text.contains("当前最新体重：60 kg（2026-12-18）"))
    }
}
