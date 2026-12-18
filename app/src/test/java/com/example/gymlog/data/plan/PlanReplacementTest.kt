package com.example.gymlog.data.plan

import com.example.gymlog.data.local.PlanEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanReplacementTest {
    private fun entry(
        id: Long,
        planId: Long = 1L,
        date: Long,
        weekday: Int? = 1,
        name: String = "Bench Press",
        exerciseId: Long? = 10L,
        itemOrder: Int = 0,
        sets: Int = 4,
        weight: String = "60kg",
        notes: String = "pause",
    ) = PlanEntryEntity(
        id = id,
        planId = planId,
        planName = "Plan $planId",
        workoutDate = date,
        weekNumber = 1,
        weekday = weekday,
        exerciseName = name,
        targetSets = sets,
        targetReps = 8,
        targetWeightText = weight,
        notes = notes,
        itemOrder = itemOrder,
        exerciseId = exerciseId,
    )

    @Test
    fun replacementSyncsSameNameAndTemplateSlotInCurrentAndFutureWeeksOnlyForSamePlan() {
        val source = entry(id = 1, date = 100, weekday = 1, name = "Bench Press", itemOrder = 0)
        val entries = listOf(
            entry(id = 1, date = 100, weekday = 1, name = "Bench Press", itemOrder = 0),
            entry(id = 2, date = 107, weekday = 1, name = "Bench Press", itemOrder = 0),
            entry(id = 3, date = 114, weekday = 1, name = "Incline Press", exerciseId = 20, itemOrder = 0),
            entry(id = 4, date = 103, weekday = 4, name = "Bench Press", itemOrder = 2),
            entry(id = 5, date = 93, weekday = 1, name = "Bench Press", itemOrder = 0),
            entry(id = 6, planId = 2L, date = 107, weekday = 1, name = "Bench Press", itemOrder = 0),
            entry(id = 7, date = 107, weekday = 2, name = "Squat", exerciseId = 30, itemOrder = 0),
        )
        val targets = findPlanEntriesToReplace(entries, source, oldExerciseId = 10L)
        assertEquals(listOf(1L, 4L, 2L, 3L), targets.map { it.id })
        assertEquals(
            setOf(4, 8, "60kg", "pause"),
            targets.first { it.id == 2L }.let { setOf(it.targetSets, it.targetReps, it.targetWeightText, it.notes) },
        )
    }

    @Test
    fun sourceWithoutPlanEntryHasNoPlanSyncTargets() {
        val entries = listOf(entry(id = 1, date = 100))
        assertTrue(findPlanEntriesToReplace(entries, sourceEntry = null, oldExerciseId = 10L).isEmpty())
    }

    @Test
    fun sameDayOldActionIsRemovedAcrossPlansButFutureSyncStaysInSamePlan() {
        val source = entry(id = 1, planId = 1L, date = 100, name = "Bench Press")
        val entries = listOf(
            source,
            entry(id = 2, planId = 1L, date = 107, name = "Bench Press"),
            entry(id = 3, planId = 2L, date = 100, name = "Bench Press"),
            entry(id = 4, planId = 2L, date = 107, name = "Bench Press"),
        )
        val targets = findPlanEntriesToReplace(entries, source, oldExerciseId = 10L)
        assertEquals(listOf(1L, 3L, 2L), targets.map { it.id })
    }

    @Test
    fun planReorderingSwapsWithinSamePlanAndRejectsOutOfBounds() {
        val entries = listOf(
            entry(id = 1, date = 100, itemOrder = 0),
            entry(id = 2, date = 100, itemOrder = 1),
            entry(id = 3, date = 100, itemOrder = 2),
            entry(id = 4, planId = 2L, date = 100, itemOrder = 0),
        )
        assertEquals(listOf(2L, 1L, 3L), reorderedPlanEntryIds(entries, planId = 1L, entryId = 2L, direction = -1))
        assertEquals(listOf(1L, 3L, 2L), reorderedPlanEntryIds(entries, planId = 1L, entryId = 2L, direction = 1))
        assertNull(reorderedPlanEntryIds(entries, planId = 1L, entryId = 1L, direction = -1))
        assertNull(reorderedPlanEntryIds(entries, planId = 1L, entryId = 3L, direction = 1))
        assertNull(reorderedPlanEntryIds(entries, planId = 99L, entryId = 1L, direction = 1))
    }
}
