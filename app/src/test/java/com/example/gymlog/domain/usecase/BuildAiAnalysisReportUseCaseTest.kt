package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.domain.model.UserProfile
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildAiAnalysisReportUseCaseTest {
    private val start = LocalDate.of(2026, 12, 14)
    private val end = LocalDate.of(2026, 12, 20)

    @Test
    fun reportContainsUserPlanActualSetsCompletionAndVolume() {
        val benchDay = LocalDate.of(2026, 12, 18).toEpochDay()
        val squatDay = LocalDate.of(2026, 12, 19).toEpochDay()
        val profile = UserProfile(name = "小红", age = 28, heightCm = 165.5, weightKg = 52.4)
        val records = listOf(
            WorkoutSetEntity(
                id = 1, date = benchDay, exerciseId = 1, exerciseName = "Bench Press",
                setType = SetType.DEFAULT, weightKg = 60.0, reps = 8, done = true,
                orderIndex = 0, note = "肩胛稳定", rpe = 8.0f,
            ),
            WorkoutSetEntity(
                id = 2, date = benchDay, exerciseId = 1, exerciseName = "Bench Press",
                setType = SetType.WARMUP, weightKg = 40.0, reps = 10, done = true,
                orderIndex = 1,
            ),
            WorkoutSetEntity(
                id = 3, date = squatDay, exerciseId = 2, exerciseName = "Squat",
                setType = SetType.DEFAULT, weightKg = 100.0, reps = 5, done = false,
                orderIndex = 0, note = "腰背不适", rpe = 9.5f,
            ),
        )
        val planEntries = listOf(
            PlanEntryEntity(
                id = 1, planId = 1, planName = "8周计划", workoutDate = benchDay,
                exerciseName = "杠铃卧推", targetSets = 4, targetReps = 8,
                targetWeightKg = 60.0, completed = true, itemOrder = 0,
            ),
            PlanEntryEntity(
                id = 2, planId = 1, planName = "8周计划", workoutDate = squatDay,
                exerciseName = "深蹲", targetSets = 5, targetReps = 5,
                targetWeightKg = 100.0, completed = false, itemOrder = 0,
            ),
        )
        val planDays = listOf(
            PlanDayEntity(planId = 1, planName = "8周计划", date = squatDay, focus = "腿部", notes = "注意膝盖"),
        )
        val text = buildAiAnalysisReportText(
            startDate = start,
            endDate = end,
            profile = profile,
            records = records,
            planEntries = planEntries,
            planDays = planDays,
            actionNames = mapOf(1L to "杠铃卧推", 2L to "深蹲"),
        )
        listOf(
            "分析日期范围：2026-12-14 ~ 2026-12-20（7 天）",
            "## 一、用户信息",
            "名字：小红",
            "身高：165.5 cm",
            "体重：52.4 kg",
            "## 二、训练计划（时间范围内）",
            "2026-12-18 | 杠铃卧推 | 目标 4 组 × 8 次 | 重量 60 kg | 计划状态=已完成",
            "重点：腿部 | 备注：注意膝盖",
            "## 三、实际训练记录（时间范围内）",
            "2026-12-18 | 杠铃卧推 | 第1组 | 类型=default | 60 kg × 8 次 | 完成=是 | RPE=8 | 备注=肩胛稳定",
            "2026-12-18 | 杠铃卧推 | 第2组 | 类型=warmup | 40 kg × 10 次 | 完成=是 | RPE=— | 备注=—",
            "2026-12-19 | 深蹲 | 第1组 | 类型=default | 100 kg × 5 次 | 完成=否 | RPE=9.5 | 备注=腰背不适",
            "实际组完成率：66.7%（2/3 组）",
            "计划动作完成率：50.0%（1/2 个动作）",
            "正式组容量（default 组 重量×次数之和）：980 kg",
            "- 深蹲：500 kg",
            "- 杠铃卧推：480 kg",
        ).forEach { expected -> assertTrue("Missing: $expected\n$text", text.contains(expected)) }
    }

    @Test
    fun emptyPeriodReportsNoDataAndNoProfile() {
        val text = buildAiAnalysisReportText(
            startDate = start,
            endDate = end,
            profile = null,
            records = emptyList(),
            planEntries = emptyList(),
            planDays = emptyList(),
            actionNames = emptyMap(),
        )
        assertTrue(text.contains("未填写用户信息"))
        assertTrue(text.contains("该时间段没有训练计划条目"))
        assertTrue(text.contains("该时间段没有实际训练记录"))
        assertTrue(text.contains("实际组完成率：—（无数据）（0/0 组）"))
    }
}
