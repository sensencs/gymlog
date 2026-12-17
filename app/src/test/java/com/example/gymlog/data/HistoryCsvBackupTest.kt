package com.example.gymlog.data

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.plan.CsvWorkbookReader
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryCsvBackupTest {
    private val day = LocalDate.of(2026, 12, 17).toEpochDay()

    @Test
    fun exportedCsvRoundTripsThroughParser() {
        val sets = listOf(
            WorkoutSetEntity(
                id = 1,
                date = day,
                exerciseId = 2,
                exerciseName = "Bench, \"Press\"",
                setType = SetType.DEFAULT,
                weightKg = 80.0,
                reps = 10,
                done = true,
                orderIndex = 0,
                note = "line1\nline2, with \"quotes\"",
                rpe = 8.5f,
            ),
            WorkoutSetEntity(
                id = 2,
                date = day,
                exerciseId = 2,
                exerciseName = "Bench, \"Press\"",
                setType = SetType.WARMUP,
                weightKg = 40.0,
                reps = 12,
                done = false,
                orderIndex = 1,
            ),
            WorkoutSetEntity(
                id = 3,
                date = day + 1,
                exerciseId = 1,
                exerciseName = "深蹲",
                setType = SetType.DROP,
                weightKg = 100.5,
                reps = 5,
                done = true,
                orderIndex = 0,
                note = "第二组, 递减",
            ),
        )
        val csv = CsvExporter.buildForFile(sets)
        assertTrue(csv.startsWith(CsvExporter.UTF8_BOM + CsvExporter.HEADER + "\n"))
        val file = File.createTempFile("gymlog-backup-roundtrip-", ".csv")
        try {
            file.writeBytes(csv.toByteArray(Charsets.UTF_8))
            val sheet = CsvWorkbookReader.read(file, "gymlog_backup_20261217.csv")
            val parsed = HistoryCsvParser.parseRows(sheet.rows, "gymlog_backup_20261217.csv")
            assertEquals(3, parsed.records.size)
            assertEquals(LocalDate.of(2026, 12, 17), parsed.records[0].date)
            assertEquals("Bench, \"Press\"", parsed.records[0].exerciseName)
            assertEquals(SetType.DEFAULT, parsed.records[0].setType)
            assertEquals(80.0, parsed.records[0].weightKg, 0.0001)
            assertEquals(10, parsed.records[0].reps)
            assertTrue(parsed.records[0].done)
            assertEquals(8.5f, parsed.records[0].rpe!!, 0.0001f)
            assertEquals("line1\nline2, with \"quotes\"", parsed.records[0].note)
            assertEquals(SetType.WARMUP, parsed.records[1].setType)
            assertFalse(parsed.records[1].done)
            assertNull(parsed.records[1].rpe)
            assertNull(parsed.records[1].note)
            assertEquals(SetType.DROP, parsed.records[2].setType)
            assertEquals("深蹲", parsed.records[2].exerciseName)
            assertEquals(LocalDate.of(2026, 12, 18), parsed.records[2].date)
            assertEquals(
                LocalDate.of(2026, 12, 17) to LocalDate.of(2026, 12, 18),
                parsed.dateRange,
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun exportSortsByDateThenExerciseAndSetOrder() {
        val sets = listOf(
            set(id = 1, exerciseId = 2, orderIndex = 1, name = "B"),
            set(id = 2, exerciseId = 1, orderIndex = 2, name = "A"),
            set(id = 3, exerciseId = 1, orderIndex = 0, name = "A"),
            set(id = 4, date = day + 1, exerciseId = 1, orderIndex = 0, name = "A"),
        )
        val lines = CsvExporter.build(sets).split("\n")
        assertEquals(CsvExporter.HEADER, lines[0])
        assertTrue(lines[1].startsWith("2026-12-17,A,default,"))
        assertTrue(lines[2].startsWith("2026-12-17,A,default,"))
        assertTrue(lines[3].startsWith("2026-12-17,B,default,"))
        assertTrue(lines[4].startsWith("2026-12-18,A,default,"))
    }

    @Test
    fun missingColumnsGiveClearError() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            HistoryCsvParser.parseRows(
                listOf(listOf("date", "exercise", "weight_kg")),
                "bad.csv",
            )
        }
        assertTrue(error.message!!.contains("set_type"))
        assertTrue(error.message!!.contains("reps"))
        assertTrue(error.message!!.contains("required", ignoreCase = true).not())
        assertTrue(error.message!!.contains("缺少必需列"))
    }

    @Test
    fun invalidRowsGiveRowNumberAndFieldMessage() {
        val header = HistoryCsvParser.REQUIRED_HEADERS
        fun assertBad(column: String, value: String, expectedField: String = column) {
            val row = mutableListOf(
                "2026-12-17", "深蹲", "default", "80", "10", "1", "", "note",
            )
            row[HistoryCsvParser.REQUIRED_HEADERS.indexOf(column)] = value
            val error = assertThrows(IllegalArgumentException::class.java) {
                HistoryCsvParser.parseRows(listOf(header, row), "bad.csv")
            }
            assertTrue(error.message!!.contains("第 2 行"))
            assertTrue(error.message!!.contains(expectedField))
        }
        assertBad("date", "2026/13/40")
        assertBad("exercise", "   ")
        assertBad("set_type", "invalid")
        assertBad("weight_kg", "abc")
        assertBad("reps", "-1")
        assertBad("done", "yes")
        assertBad("rpe", "12")
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCsvParser.parseRows(listOf(header), "empty.csv")
        }
    }

    @Test
    fun acceptsBomHeaderAndOptionalEmptyFields() {
        val rows = listOf(
            listOf("\uFEFFdate", "exercise", "set_type", "weight_kg", "reps", "done", "rpe", "note"),
            listOf("2026-12-17", "Squat", "default", "100", "5", "0", "", ""),
        )
        val parsed = HistoryCsvParser.parseRows(rows, "x.csv")
        assertEquals(1, parsed.records.size)
        assertNull(parsed.records[0].rpe)
        assertNull(parsed.records[0].note)
    }

    private fun set(
        id: Long,
        exerciseId: Long,
        orderIndex: Int,
        name: String,
        date: Long = day,
    ) = WorkoutSetEntity(
        id = id,
        date = date,
        exerciseId = exerciseId,
        exerciseName = name,
        setType = SetType.DEFAULT,
        weightKg = 80.0,
        reps = 10,
        done = false,
        orderIndex = orderIndex,
    )
}
