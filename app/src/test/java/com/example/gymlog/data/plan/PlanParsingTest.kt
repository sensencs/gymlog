package com.example.gymlog.data.plan

import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanParsingTest {
    @Test
    fun parsesCommonTargetAndWeightTexts() {
        val reps = PlanTextParsing.parseTarget("4×6–10")
        assertEquals(4, reps.sets)
        assertEquals(6, reps.reps)
        assertEquals(10, reps.repsMax)
        assertNull(reps.durationSeconds)
        assertNull(reps.distanceMeters)

        val distance = PlanTextParsing.parseTarget("3×30米")
        assertEquals(3, distance.sets)
        assertEquals(30, distance.distanceMeters)
        assertNull(distance.reps)

        val duration = PlanTextParsing.parseTarget("3×30秒")
        assertEquals(3, duration.sets)
        assertEquals(30, duration.durationSeconds)

        val mainPlan = PlanTextParsing.parseTarget("按8周主计划")
        assertNull(mainPlan.sets)
        assertNull(mainPlan.reps)

        assertNull(PlanTextParsing.parseSingleWeight("45–55kg"))
        assertNull(PlanTextParsing.parseSingleWeight("自重"))
        assertNull(PlanTextParsing.parseSingleWeight("按主计划"))
        assertEquals(60.0, PlanTextParsing.parseSingleWeight("60kg")!!, 0.001)
    }

    @Test
    fun parsesDatesWeekdaysAndWeekNumbers() {
        assertEquals(1, PlanTextParsing.parseWeekday("周一"))
        assertEquals(7, PlanTextParsing.parseWeekday("星期日"))
        assertEquals(4, PlanTextParsing.parseWeekday("周四"))
        assertEquals(LocalDate.of(2026, 12, 17), PlanTextParsing.parseDate("2026-12-17"))
        assertEquals(LocalDate.of(2026, 12, 17), PlanTextParsing.parseDate("2026/12/17"))
        assertEquals(LocalDate.of(2026, 12, 17), PlanTextParsing.parseDate("2026年12月17日"))
        assertEquals(3, PlanTextParsing.parseWeekNumber("第3周"))
        assertEquals(8, PlanTextParsing.parseWeekNumber("Week 8"))
        assertNull(PlanTextParsing.parseWeekNumber("周一"))
    }

    @Test
    fun csvParserHandlesBomQuotesAndChinese() {
        val file = File.createTempFile("gymlog-plan-test-", ".csv")
        try {
            val csv = "动作,日期,组数×次数,重量,备注\n" +
                "\"深蹲, 杠铃\",2026-12-17,4×4,100kg,\"line1\nline2, \"\"quoted\"\"\"\n"
            file.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + csv.toByteArray(Charsets.UTF_8))
            val sheet = CsvWorkbookReader.read(file, "plan")
            assertEquals(2, sheet.rows.size)
            assertEquals("深蹲, 杠铃", sheet.rows[1][0])
            assertEquals("2026-12-17", sheet.rows[1][1])
            assertEquals("line1\nline2, \"quoted\"", sheet.rows[1][4])
        } finally {
            file.delete()
        }
    }

    @Test
    fun genericCsvPlanAutoDetectsHeadersAndSchedulesWeeks() {
        val sheet = WorkbookSheet(
            name = "计划",
            rows = listOf(
                listOf("周数", "星期", "训练动作", "组数×次数", "起始重量", "执行要点"),
                listOf("1", "周一", "杠铃深蹲", "4×4", "100kg", "保持核心"),
                listOf("1", "周二", "卧推", "4×3", "80kg", "肩部无痛"),
                listOf("2", "周四", "硬拉", "3×30秒", "120kg", "注意恢复"),
            ),
        )
        val template = PlanWorkbookParser.parse(ParsedWorkbook("月度计划.csv", listOf(sheet)))
        assertEquals(3, template.entries.size)
        assertEquals(2, template.totalWeeks)
        assertEquals(4, template.entries[0].targetSets)
        assertEquals(4, template.entries[0].targetReps)
        assertEquals(100.0, template.entries[0].targetWeightKg!!, 0.001)
        assertEquals("保持核心", template.entries[0].notes)
        assertEquals(30, template.entries[2].targetDurationSeconds)

        val monday = LocalDate.of(2026, 12, 14)
        val scheduled = PlanScheduler.schedule(template, monday)
        assertEquals(listOf(monday, monday.plusDays(1), LocalDate.of(2026, 12, 24)), scheduled.dates)
        assertEquals(3, scheduled.entryCount)
        assertEquals(3, scheduled.days.size)

        val fromThursday = PlanScheduler.schedule(template, LocalDate.of(2026, 12, 17))
        assertEquals(listOf(LocalDate.of(2026, 12, 24)), fromThursday.dates)
    }

    @Test
    fun schedulerResolvesMainLiftProgressionPerWeek() {
        val template = PlanTemplate(
            planName = "测试计划",
            sourceFileName = "test.xlsx",
            entries = listOf(
                PlanEntryDraft(
                    weekday = 1,
                    exerciseName = "杠铃深蹲",
                    targetRaw = "按8周主计划",
                    targetWeightText = "按主计划",
                ),
                PlanEntryDraft(
                    weekday = 2,
                    exerciseName = "俯卧撑",
                    targetSets = 3,
                    targetReps = 12,
                    targetWeightText = "自重",
                ),
            ),
            progression = mapOf(
                "深蹲" to mapOf(
                    1 to ProgressionTarget(97.5, "97.5kg", "4×4", ParsedTarget(sets = 4, reps = 4)),
                    2 to ProgressionTarget(100.0, "100kg", "4×5", ParsedTarget(sets = 4, reps = 5)),
                ),
            ),
            totalWeeks = 2,
        )
        val monday = LocalDate.of(2026, 12, 14)
        val scheduled = PlanScheduler.schedule(template, monday)
        assertEquals(4, scheduled.entryCount)
        val week1Squat = scheduled.entries.first { it.date == monday && it.exerciseName == "杠铃深蹲" }
        assertEquals(4, week1Squat.targetSets)
        assertEquals(4, week1Squat.targetReps)
        assertEquals(97.5, week1Squat.targetWeightKg!!, 0.001)
        assertEquals("97.5kg", week1Squat.targetWeightText)
        assertEquals("4×5", scheduled.entries.first { it.date == monday.plusDays(7) }.targetRaw)
        assertEquals("自重", scheduled.entries.first { it.exerciseName == "俯卧撑" }.targetWeightText)

        val thursday = PlanScheduler.schedule(template, LocalDate.of(2026, 12, 17))
        assertTrue(thursday.dates.none { it < LocalDate.of(2026, 12, 17) })
        assertEquals(2, thursday.dayCount)
    }

    @Test
    fun xlsxReaderReadsSharedStringsAndExcelDates() {
        val file = File.createTempFile("gymlog-plan-test-", ".xlsx")
        try {
            val dateSerial = ChronoUnit.DAYS.between(LocalDate.of(1899, 12, 30), LocalDate.of(2026, 12, 14)).toString()
            val sharedStrings = listOf("日期", "训练动作", "组数×次数", "深蹲", "4×4")
            val sharedXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8"?><sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="5" uniqueCount="5">""")
                sharedStrings.forEach { append("<si><t>").append(it).append("</t></si>") }
                append("</sst>")
            }
            val sheetXml = """<?xml version="1.0" encoding="UTF-8"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>
                <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c></row>
                <row r="2"><c r="A2" s="1"><v>$dateSerial</v></c><c r="B2" t="s"><v>3</v></c><c r="C2" t="s"><v>4</v></c></row>
                </sheetData></worksheet>""".trimIndent()
            val workbookXml = """<?xml version="1.0" encoding="UTF-8"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                <sheets><sheet name="明细" sheetId="1" r:id="rId1"/></sheets></workbook>""".trimIndent()
            val relsXml = """<?xml version="1.0" encoding="UTF-8"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>""".trimIndent()
            val stylesXml = """<?xml version="1.0" encoding="UTF-8"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cellXfs count="2">
                <xf numFmtId="0"/><xf numFmtId="14"/></cellXfs></styleSheet>""".trimIndent()
            ZipOutputStream(file.outputStream()).use { zip ->
                fun put(name: String, content: String) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(content.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
                put("xl/workbook.xml", workbookXml)
                put("xl/_rels/workbook.xml.rels", relsXml)
                put("xl/sharedStrings.xml", sharedXml)
                put("xl/styles.xml", stylesXml)
                put("xl/worksheets/sheet1.xml", sheetXml)
            }
            val workbook = ParsedWorkbook("test.xlsx", XlsxWorkbookReader.read(file, "test.xlsx"))
            val sheet = workbook.sheets.single()
            assertEquals("明细", sheet.name)
            assertEquals(listOf("日期", "训练动作", "组数×次数"), sheet.rows[0].filter { it.isNotBlank() })
            assertEquals("2026-12-14", sheet.rows[1][0])
            assertEquals("深蹲", sheet.rows[1][1])
            val template = PlanWorkbookParser.parse(workbook)
            assertEquals(1, template.entries.size)
            assertEquals(LocalDate.of(2026, 12, 14), template.entries[0].date)
            assertEquals(4, template.entries[0].targetSets)
            assertEquals(4, template.entries[0].targetReps)
        } finally {
            file.delete()
        }
    }
}
