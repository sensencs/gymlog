package com.example.gymlog.data

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvExporterTest {
    @Test
    fun buildsHeaderAndSortsByDateThenId() {
        val records = listOf(
            workoutSet(id = 3, date = "2026-12-18", name = "deadlift", setType = SetType.DROP, weightKg = 100.0, reps = 5, done = true, note = "heavy", rpe = 8.5f),
            workoutSet(id = 1, date = "2026-12-17", name = "squat", weightKg = 80.0, reps = 10),
            workoutSet(id = 2, date = "2026-12-17", name = "bench press", setType = SetType.WARMUP, weightKg = 40.0, reps = 12),
        )

        val expected = listOf(
            "date,exercise,set_type,weight_kg,reps,done,rpe,note",
            "2026-12-17,squat,default,80,10,0,,",
            "2026-12-17,bench press,warmup,40,12,0,,",
            "2026-12-18,deadlift,drop,100,5,1,8.5,heavy",
        ).joinToString("\n")

        assertEquals(expected, CsvExporter.build(records))
    }

    @Test
    fun escapesCommasQuotesAndNewlines() {
        val name = "row, \"special\"\nname"
        val note = "line1\nline2, with \"quotes\""
        val csv = CsvExporter.build(
            listOf(workoutSet(id = 1, date = "1970-01-01", name = name, note = note)),
        )

        val expectedRow = "1970-01-01,\"row, \"\"special\"\"\nname\",default,80,10,0,," +
            "\"line1\nline2, with \"\"quotes\"\"\""
        assertEquals("date,exercise,set_type,weight_kg,reps,done,rpe,note\n$expectedRow", csv)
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
        assertEquals("date,exercise,set_type,weight_kg,reps,done,rpe,note", CsvExporter.build(emptyList()))
    }

    private fun workoutSet(
        id: Long,
        date: String,
        name: String,
        setType: SetType = SetType.DEFAULT,
        weightKg: Double = 80.0,
        reps: Int = 10,
        note: String? = null,
        done: Boolean = false,
        rpe: Float? = null,
    ) = WorkoutSetEntity(
        id = id,
        date = LocalDate.parse(date).toEpochDay(),
        exerciseId = 1,
        exerciseName = name,
        setType = setType,
        weightKg = weightKg,
        reps = reps,
        note = note,
        orderIndex = 0,
        done = done,
        rpe = rpe,
    )
}
