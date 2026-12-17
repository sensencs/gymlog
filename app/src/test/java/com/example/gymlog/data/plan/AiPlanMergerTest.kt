package com.example.gymlog.data.plan

import com.example.gymlog.data.local.PlanEntryEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPlanMergerTest {
    private val date = LocalDate.of(2026, 12, 18)

    private fun existing(id: Long, name: String, sets: Int, reps: Int, weight: Double) =
        PlanEntryEntity(
            id = id,
            planId = 1L,
            planName = "8周计划",
            workoutDate = date.toEpochDay(),
            exerciseName = name,
            targetSets = sets,
            targetReps = reps,
            targetWeightKg = weight,
            itemOrder = id.toInt(),
        )

    private fun draft(name: String, sets: Int, reps: Int, weight: Double) = AiPlanDraft(
        date = date,
        exerciseName = name,
        targetSets = sets,
        targetReps = reps,
        targetWeightKg = weight,
        targetRaw = "$sets 组 × $reps 次",
    )

    @Test
    fun appendModifiesMatchedExerciseAndAddsNewExerciseWithoutDeletes() {
        val existing = listOf(
            existing(1, "杠铃卧推", 3, 10, 50.0),
            existing(2, "硬拉", 3, 5, 100.0),
        )
        val merge = mergeAiPlanDrafts(
            existingInRange = existing,
            drafts = listOf(draft("杠铃卧推", 4, 8, 60.0), draft("深蹲", 5, 5, 80.0)),
            mode = AiPlanApplyMode.APPEND,
        )
        assertEquals(1, merge.updates.size)
        assertEquals(1L, merge.updates[0].existing.id)
        assertEquals(60.0, merge.updates[0].draft.targetWeightKg!!, 0.001)
        assertEquals(1, merge.inserts.size)
        assertEquals("深蹲", merge.inserts[0].exerciseName)
        assertTrue(merge.deletes.isEmpty())
        assertEquals(2, merge.changes.size)
        assertEquals(AiPlanChangeKind.MODIFY, merge.changes[0].kind)
        assertTrue(merge.changes[0].before!!.contains("50"))
        assertTrue(merge.changes[0].after!!.contains("60"))
        assertEquals(AiPlanChangeKind.ADD, merge.changes[1].kind)
    }

    @Test
    fun overwritePeriodDeletesExistingEntriesNotPresentInPastedPlan() {
        val existing = listOf(
            existing(1, "杠铃卧推", 3, 10, 50.0),
            existing(2, "硬拉", 3, 5, 100.0),
        )
        val merge = mergeAiPlanDrafts(
            existingInRange = existing,
            drafts = listOf(draft("杠铃卧推", 4, 8, 60.0)),
            mode = AiPlanApplyMode.OVERWRITE_PERIOD,
        )
        assertEquals(1, merge.updates.size)
        assertTrue(merge.inserts.isEmpty())
        assertEquals(listOf(2L), merge.deletes.map { it.id })
        assertEquals(2, merge.changes.size)
        assertEquals(AiPlanChangeKind.REMOVE, merge.changes[1].kind)
        assertNull(merge.changes[1].after)
    }

    @Test
    fun normalizedExerciseNameMatchesAndDuplicateDraftUsesMultipleExistingRows() {
        val existing = listOf(
            existing(1, "Barbell Bench Press", 3, 10, 50.0),
            existing(2, "barbell bench press", 3, 10, 50.0),
        )
        val merge = mergeAiPlanDrafts(
            existingInRange = existing,
            drafts = listOf(draft("  barbell bench press ", 4, 8, 60.0), draft("barbell bench press", 5, 5, 70.0)),
            mode = AiPlanApplyMode.APPEND,
        )
        assertEquals(2, merge.updates.size)
        assertTrue(merge.inserts.isEmpty())
        assertTrue(merge.changes.all { it.kind == AiPlanChangeKind.MODIFY })
    }
}
