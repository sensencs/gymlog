package com.example.gymlog.domain.usecase

import org.junit.Assert.assertTrue
import org.junit.Test

class BuildAiSendPromptUseCaseTest {
    @Test
    fun promptAppendsExplicitParseablePlanAdjustmentInstructions() {
        val prompt = BuildAiSendPromptUseCase()("===== GymCat AI 分析输入 =====\n实际训练记录")
        assertTrue(prompt.startsWith("===== GymCat AI 分析输入 ====="))
        listOf(
            "系统提示词",
            "计划调整数据",
            "```csv",
            "date,week,weekday,exercise,sets,reps,weight_kg,notes",
            "日期或周数/星期",
            "组数×次数",
            "目标重量",
            "备注",
            "无需调整计划",
        ).forEach { expected -> assertTrue("Missing: $expected", prompt.contains(expected)) }
    }
}
