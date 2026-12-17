package com.example.gymlog.data.plan

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPlanResponseExtractorTest {
    private val start = LocalDate.of(2026, 12, 14)
    private val end = LocalDate.of(2026, 12, 31)

    @Test
    fun extractsFencedCsvFromFullNaturalLanguageAiResponse() {
        val text = """
            你的训练计划整体不错，建议下周卧推略微加重并减少一点组数。

            ## 计划调整数据
            ```csv
            date,week,weekday,exercise,sets,reps,weight_kg,notes
            2026-12-18,,,杠铃卧推,4,8,62.5,保持肩胛后缩
            2026-12-19,,,深蹲,5,5,105,注意腰背中立
            ```

            以上调整请根据恢复情况执行。
        """.trimIndent()
        val drafts = AiPlanResponseExtractor.extract(text, start, end)
        assertEquals(2, drafts.size)
        assertEquals(LocalDate.of(2026, 12, 18), drafts[0].date)
        assertEquals("杠铃卧推", drafts[0].exerciseName)
        assertEquals(4, drafts[0].targetSets)
        assertEquals(8, drafts[0].targetReps)
        assertEquals(62.5, drafts[0].targetWeightKg!!, 0.001)
        assertEquals("保持肩胛后缩", drafts[0].notes)
        assertEquals(LocalDate.of(2026, 12, 19), drafts[1].date)
        assertEquals(105.0, drafts[1].targetWeightKg!!, 0.001)
    }

    @Test
    fun extractsMarkdownTableWithDateOrWeekAndWeekday() {
        val dateTable = """
            建议如下：
            | 日期 | 动作 | 组数×次数 | 目标重量 | 备注 |
            | --- | --- | --- | --- | --- |
            | 2026-12-18 | 杠铃卧推 | 4组×8次 | 60kg | 注意肩胛 |
            | 2026-12-19 | 深蹲 | 5×5 | 100kg | 加重 |
        """.trimIndent()
        val dated = AiPlanResponseExtractor.extract(dateTable, start, end)
        assertEquals(2, dated.size)
        assertEquals(4, dated[0].targetSets)
        assertEquals(8, dated[0].targetReps)
        assertEquals(60.0, dated[0].targetWeightKg!!, 0.001)
        assertEquals("杠铃卧推", dated[0].exerciseName)

        val weekTable = """
            | 周数 | 星期 | 动作 | 组数×次数 | 目标重量 | 备注 |
            | --- | --- | --- | --- | --- | --- |
            | 2 | 周五 | 深蹲 | 5×5 | 100kg | 加重 |
        """.trimIndent()
        val weekly = AiPlanResponseExtractor.extract(weekTable, start, end)
        assertEquals(1, weekly.size)
        // week 1 从 2026-12-14 开始，第 2 周周五 = 2026-12-25。
        assertEquals(LocalDate.of(2026, 12, 25), weekly[0].date)
        assertEquals("深蹲", weekly[0].exerciseName)
        assertEquals(5, weekly[0].targetSets)
        assertEquals(5, weekly[0].targetReps)
    }

    @Test
    fun extractsLooseBulletLinesWithDateOrWeekAndWeekday() {
        val text = """
            可以尝试下面的调整：
            - 2026-12-18 杠铃卧推 4组×8次 60kg 注意肩胛稳定
            - 第2周 周一 罗马尼亚硬拉 3组×8-10次 70kg 控制离心
        """.trimIndent()
        val drafts = AiPlanResponseExtractor.extract(text, start, end)
        assertEquals(2, drafts.size)
        assertEquals(LocalDate.of(2026, 12, 18), drafts[0].date)
        assertEquals("杠铃卧推", drafts[0].exerciseName)
        assertEquals(4, drafts[0].targetSets)
        assertEquals(8, drafts[0].targetReps)
        assertEquals(60.0, drafts[0].targetWeightKg!!, 0.001)
        assertEquals("注意肩胛稳定", drafts[0].notes)
        assertEquals(LocalDate.of(2026, 12, 21), drafts[1].date)
        assertEquals("罗马尼亚硬拉", drafts[1].exerciseName)
        assertEquals(3, drafts[1].targetSets)
        assertEquals(8, drafts[1].targetReps)
        assertEquals(10, drafts[1].targetRepsMax)
        assertEquals(70.0, drafts[1].targetWeightKg!!, 0.001)
        assertEquals("控制离心", drafts[1].notes)
    }

    @Test
    fun partialTableSkipsMalformedRowsButKeepsValidRows() {
        val text = """
            ```csv
            date,exercise,sets,reps,weight
            2026-12-18,杠铃卧推,abc,8,60kg
            2026-12-19,深蹲,5,5,100kg
            ```
        """.trimIndent()
        val drafts = AiPlanResponseExtractor.extract(text, start, end)
        assertEquals(1, drafts.size)
        assertEquals("深蹲", drafts[0].exerciseName)
        assertEquals(LocalDate.of(2026, 12, 19), drafts[0].date)
    }

    @Test
    fun noRecognizablePlanDataGivesFriendlyError() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            AiPlanResponseExtractor.extract(
                "你的训练很努力，继续保持！建议多睡一会儿，暂时不用调整计划。",
                start, end,
            )
        }
        assertTrue(error.message!!.contains("没有识别到可同步的计划调整数据"))
        val blank = assertThrows(IllegalArgumentException::class.java) {
            AiPlanResponseExtractor.extract("   ", start, end)
        }
        assertTrue(blank.message!!.contains("请先粘贴"))
    }
}
