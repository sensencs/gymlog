package com.example.gymlog.ui.calendar

import com.example.gymlog.data.local.DayTitleEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarDaySummaryTest {
    private val month = YearMonth.of(2026, 12)
    private val day = LocalDate.of(2026, 12, 17)
    private val nextDay = LocalDate.of(2026, 12, 18)

    private fun set(id: Long, date: LocalDate, exerciseId: Long, name: String) = WorkoutSetEntity(
        id = id,
        date = date.toEpochDay(),
        exerciseId = exerciseId,
        exerciseName = name,
        setType = SetType.DEFAULT,
        weightKg = 50.0,
        reps = 8,
        orderIndex = 0,
    )

    @Test
    fun dayTitleTakesPriorityOverActionNames() {
        val summaries = summarizeCalendarDays(
            month = month,
            records = listOf(
                set(1, day, 1, "Bench Press"),
                set(2, day, 2, "Row"),
                set(3, nextDay, 1, "Bench Press"),
            ),
            exercises = listOf(
                ExerciseEntity(id = 1, name = "Bench Press", bodyPart = "chest"),
                ExerciseEntity(id = 2, name = "Row", bodyPart = "back"),
            ),
            titles = listOf(DayTitleEntity(date = day.toEpochDay(), title = "CH3 拉-硬拉，后链，综合")),
        )
        assertEquals("CH3 拉-硬拉，后链，综合", summaries[day])
        assertEquals("Bench Press", summaries[nextDay])
    }

    @Test
    fun actionNamesAreDeduplicatedAndOutOfMonthDatesIgnored() {
        val summaries = summarizeCalendarDays(
            month = month,
            records = listOf(
                set(1, day, 1, "Bench Press"),
                set(2, day, 1, "Bench Press"),
                set(3, day, 2, "Row"),
                set(4, LocalDate.of(2027, 1, 1), 1, "Bench Press"),
            ),
            exercises = emptyList(),
            titles = emptyList(),
        )
        assertEquals(setOf(day), summaries.keys)
        assertEquals("Bench Press · Row", summaries[day])
        assertNull(summaries[LocalDate.of(2027, 1, 1)])
    }
}
