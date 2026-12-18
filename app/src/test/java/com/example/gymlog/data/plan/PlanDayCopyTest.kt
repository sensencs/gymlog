package com.example.gymlog.data.plan

import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PlanDayCopyTest {
    @Test
    fun copiedEntriesPreserveAllPlanContentAndOnlyResetIdAndDate() {
        val original = PlanEntryEntity(
            id = 42L,
            planId = 7L,
            planName = "8周增肌",
            workoutDate = 100L,
            weekNumber = 3,
            weekday = 2,
            exerciseName = "杠铃卧推",
            targetSets = 4,
            targetReps = 6,
            targetRepsMax = 8,
            targetDurationSeconds = 90,
            targetDistanceMeters = 1200,
            targetRaw = "4×6–8 @RPE8",
            targetWeightText = "80–85kg",
            targetWeightKg = 82.5,
            notes = "保持肩部稳定",
            completed = true,
            itemOrder = 5,
            exerciseId = 99L,
        )
        val copied = copyPlanEntriesToDate(listOf(original), targetDateEpochDay = 130L)
        assertEquals(1, copied.size)
        val entry = copied.single()
        assertEquals(0L, entry.id)
        assertEquals(130L, entry.workoutDate)
        assertEquals(original.copy(id = 0L, workoutDate = 130L), entry)
        assertEquals(original, original)
    }

    @Test
    fun copiedPlanDayPreservesFocusNotesAndPlanMetadata() {
        val original = PlanDayEntity(
            planId = 7L,
            planName = "8周增肌",
            date = 100L,
            weekNumber = 3,
            weekday = 2,
            focus = "推日 · 卧推容量",
            notes = "肩部无症状前提下完成",
        )
        val copied = copyPlanDaysToDate(listOf(original), targetDateEpochDay = 130L)
        assertEquals(original.copy(date = 130L), copied.single())
    }

    @Test
    fun multipleEntriesKeepOrderingAndContent() {
        val entries = listOf(
            PlanEntryEntity(id = 1, planId = 7, workoutDate = 100, exerciseName = "A", targetSets = 3, itemOrder = 0),
            PlanEntryEntity(id = 2, planId = 7, workoutDate = 100, exerciseName = "B", targetSets = 5, itemOrder = 1),
        )
        val copied = copyPlanEntriesToDate(entries, 130L)
        assertEquals(listOf(0L, 0L), copied.map { it.id })
        assertEquals(listOf(130L, 130L), copied.map { it.workoutDate })
        assertEquals(listOf("A", "B"), copied.map { it.exerciseName })
        assertEquals(listOf(3, 5), copied.map { it.targetSets })
        assertEquals(listOf(0, 1), copied.map { it.itemOrder })
    }
}
