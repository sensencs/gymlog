package com.example.gymlog.data

import com.example.gymlog.data.local.WorkoutEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvExporterTest {
    @Test
    fun buildsHeaderAndSortsByDateThenId() {
        val records = listOf(
            record(id = 3, date = "2026-12-18", name = "deadlift", weightKg = 100.0, reps = 5, note = "heavy"),
            record(id = 1, date = "2026-12-17", name = "squat", weightKg = 80.0, reps = 10),
            record(id = 2, date = "2026-12-17", name = "bench press", sets = 5, weightKg = 62.5, reps = 5),
        )

        val expected = listOf(
            "date,exercise,sets,weight_kg,reps,note",
            "2026-12-17,squat,3,80,10,",
            "2026-12-17,bench press,5,62.5,5,",
            "2026-12-18,deadlift,3,100,5,heavy",
        ).joinToString("\n")

        assertEquals(expected, CsvExporter.build(records))
    }

    @Test
    fun escapesCommasQuotesAndNewlines() {
        val name = "row, \"special\"\nname"
        val note = "line1\nline2, with \"quotes\""
        val csv = CsvExporter.build(
            listOf(record(id = 1, date = "1970-01-01", name = name, note = note)),
        )

        val expectedRow = "1970-01-01,\"row, \"\"special\"\"\nname\",3,80,10," +
            "\"line1\nline2, with \"\"quotes\"\"\""
        assertEquals("date,exercise,sets,weight_kg,reps,note\n$expectedRow", csv)
    }

    @Test
    fun escapeFieldOnlyQuotesWhenNeeded() {
        assertEquals("plain", CsvExporter.escapeField("plain"))
        assertEquals("\"a,b\"", CsvExporter.escapeField("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escapeField("say \"hi\""))
        assertEquals("\"line1\r\nline2\"", CsvExporter.escapeField("line1\r\nline2"))
    }

    @Test
    fun emptyLibraryStillProducesTheHeader() {
        assertEquals("date,exercise,sets,weight_kg,reps,note", CsvExporter.build(emptyList()))
    }

    private fun record(
        id: Long,
        date: String,
        name: String,
        sets: Int = 3,
        weightKg: Double = 80.0,
        reps: Int = 10,
        note: String? = null,
    ) = WorkoutEntity(
        id = id,
        exerciseId = 1,
        exerciseName = name,
        dateEpochDay = LocalDate.parse(date).toEpochDay(),
        sets = sets,
        weightKg = weightKg,
        reps = reps,
        note = note,
    )
}
