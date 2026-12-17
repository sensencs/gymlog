package com.example.gymlog.data.plan

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPlanTextParserTest {
    private val start = LocalDate.of(2026, 12, 1)
    private val end = LocalDate.of(2026, 12, 31)

    @Test
    fun parsesCsvWithEnglishHeaderAndRepsRange() {
        val text = listOf(
            "date,exercise,target_sets,target_reps,target_weight_kg,notes",
            "2026-12-18,杠铃卧推,4,8-10,60.5,注意肩胛稳定",
            "2026-12-19,深蹲,5,5,100kg,",
        ).joinToString("\n")
        val drafts = AiPlanTextParser.parse(text, start, end)
        assertEquals(2, drafts.size)
        val bench = drafts[0]
        assertEquals(LocalDate.of(2026, 12, 18), bench.date)
        assertEquals("杠铃卧推", bench.exerciseName)
        assertEquals(4, bench.targetSets)
        assertEquals(8, bench.targetReps)
        assertEquals(10, bench.targetRepsMax)
        assertEquals(60.5, bench.targetWeightKg!!, 0.001)
        assertEquals("注意肩胛稳定", bench.notes)
        val squat = drafts[1]
        assertEquals(100.0, squat.targetWeightKg!!, 0.001)
        assertEquals("100kg", squat.targetWeightText)
        assertNull(squat.notes)
    }

    @Test
    fun parsesPastedPipeLinesWithoutHeader() {
        val text = "2026-12-18 | 杠铃卧推 | 4组x8次 | 60kg | 备注内容\n" +
            "2026-12-19 | 深蹲 | 5x5 | 100kg"
        val drafts = AiPlanTextParser.parse(text, start, end)
        assertEquals(2, drafts.size)
        val first = drafts[0]
        assertEquals("杠铃卧推", first.exerciseName)
        assertEquals(4, first.targetSets)
        assertEquals(8, first.targetReps)
        assertEquals(60.0, first.targetWeightKg!!, 0.001)
        assertEquals("备注内容", first.notes)
        assertEquals("4组x8次", first.targetRaw)
        assertEquals(5, drafts[1].targetSets)
        assertEquals(5, drafts[1].targetReps)
    }

    @Test
    fun parsesKeyValueStructuredLines() {
        val text = "日期：2026-12-19 | 动作：深蹲 | 组数：5 | 次数：5 | 重量：100kg | 备注：加重"
        val drafts = AiPlanTextParser.parse(text, start, end)
        assertEquals(1, drafts.size)
        assertEquals(LocalDate.of(2026, 12, 19), drafts[0].date)
        assertEquals("深蹲", drafts[0].exerciseName)
        assertEquals(5, drafts[0].targetSets)
        assertEquals(5, drafts[0].targetReps)
        assertEquals(100.0, drafts[0].targetWeightKg!!, 0.001)
        assertEquals("加重", drafts[0].notes)
    }

    @Test
    fun parsesWeekAndWeekdayColumnsAndLabeledWeekRows() {
        val start = LocalDate.of(2026, 12, 14)
        val end = LocalDate.of(2026, 12, 31)
        val csv = "week,weekday,exercise,sets,reps,weight_kg,notes\n" +
            "2,周五,深蹲,5,5,100kg,加重"
        val fromCsv = AiPlanTextParser.parse(csv, start, end)
        assertEquals(LocalDate.of(2026, 12, 25), fromCsv[0].date)
        assertEquals("深蹲", fromCsv[0].exerciseName)

        val labeled = AiPlanTextParser.parse(
            "周数：2 | 星期：周一 | 动作：罗马尼亚硬拉 | 组数：3 | 次数：8-10 | 重量：70kg | 备注：控制离心",
            start, end,
        )
        assertEquals(LocalDate.of(2026, 12, 21), labeled[0].date)
        assertEquals("罗马尼亚硬拉", labeled[0].exerciseName)
        assertEquals(3, labeled[0].targetSets)
        assertEquals(8, labeled[0].targetReps)
        assertEquals(10, labeled[0].targetRepsMax)
    }

    @Test
    fun invalidOrOutOfRangeRowsGiveFriendlyErrors() {
        val empty = assertThrows(IllegalArgumentException::class.java) {
            AiPlanTextParser.parse("   ", start, end)
        }
        assertTrue(empty.message!!.contains("粘贴"))

        val badDate = assertThrows(IllegalArgumentException::class.java) {
            AiPlanTextParser.parse(
                "date,exercise,sets,reps,weight\nbad-date,深蹲,4,8,60kg",
                start, end,
            )
        }
        assertTrue(badDate.message!!.contains("第 2 行"))
        assertTrue(badDate.message!!.contains("日期"))

        val outside = assertThrows(IllegalArgumentException::class.java) {
            AiPlanTextParser.parse(
                "date,exercise,sets,reps,weight\n2027-01-01,深蹲,4,8,60kg",
                start, end,
            )
        }
        assertTrue(outside.message!!.contains("不在所选日期范围内"))

        val badSets = assertThrows(IllegalArgumentException::class.java) {
            AiPlanTextParser.parse(
                "date,exercise,sets,reps,weight\n2026-12-18,深蹲,abc,8,60kg",
                start, end,
            )
        }
        assertTrue(badSets.message!!.contains("组数"))
    }
}
