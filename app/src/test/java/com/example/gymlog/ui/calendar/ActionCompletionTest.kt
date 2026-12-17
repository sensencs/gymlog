package com.example.gymlog.ui.calendar

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionCompletionTest {
    private fun set(id: Long, done: Boolean) = WorkoutSetEntity(
        id = id,
        date = 20_804L,
        exerciseId = 1L,
        exerciseName = "Bench Press",
        setType = SetType.DEFAULT,
        weightKg = 60.0,
        reps = 8,
        done = done,
        orderIndex = (id - 1).toInt(),
    )

    @Test
    fun groupCompletionIsDerivedOnlyFromSetDone() {
        val partial = ExerciseGroup(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(set(1, true), set(2, false), set(3, true)),
        )
        assertEquals(2, partial.doneSetCount)
        assertFalse(partial.isCompleted)

        val completed = partial.copy(sets = listOf(set(1, true), set(2, true), set(3, true)))
        assertEquals(3, completed.doneSetCount)
        assertTrue(completed.isCompleted)

        assertFalse(completed.copy(sets = emptyList()).isCompleted)
    }

    @Test
    fun dayActionCompletionIsDerivedFromActualSetsAndDoneCount() {
        val empty = CalendarDayAction(key = "plan-1", actualSets = 0, actualDone = 0)
        assertFalse(empty.isCompleted)
        val partial = CalendarDayAction(key = "actual-1", actualSets = 3, actualDone = 2)
        assertFalse(partial.isCompleted)
        val done = CalendarDayAction(key = "actual-1", actualSets = 3, actualDone = 3)
        assertTrue(done.isCompleted)
    }
}
