package com.example.gymlog.ui.stats

import com.example.gymlog.data.local.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsFocusTest {
    @Test
    fun defaultFocusSelectsSquatDeadliftAndBenchInOrder() {
        val exercises = listOf(
            ExerciseEntity(id = 10, name = "barbell bench press"),
            ExerciseEntity(id = 20, name = "barbell deadlift"),
            ExerciseEntity(id = 30, name = "barbell bench squat"),
            ExerciseEntity(id = 40, name = "barbell curl"),
        )
        assertEquals(listOf(30L, 20L, 10L), resolveDefaultFocusExerciseIds(exercises))
    }

    @Test
    fun defaultFocusFallsBackToFullSquatWhenBenchSquatMissing() {
        val exercises = listOf(
            ExerciseEntity(id = 1, name = "barbell full squat"),
            ExerciseEntity(id = 2, name = "barbell deadlift"),
            ExerciseEntity(id = 3, name = "barbell bench press"),
        )
        assertEquals(listOf(1L, 2L, 3L), resolveDefaultFocusExerciseIds(exercises))
        assertTrue(resolveDefaultFocusExerciseIds(emptyList()).isEmpty())
    }
}
