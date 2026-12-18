package com.example.gymlog.domain.model

import com.example.gymlog.data.local.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseMuscleGroupTest {
    @Test
    fun standardGroupsUseRequiredChineseLabelsInStableOrder() {
        assertEquals(
            listOf("胸", "背", "腿", "臀", "肩", "手臂", "核心", "有氧", "全身", "其他"),
            ExerciseMuscleGroup.entries.map { it.displayName },
        )
        assertEquals(10, ExerciseMuscleGroup.entries.size)
    }

    @Test
    fun mapsExistingEnglishBodyPartsAndTargetsToStandardGroups() {
        assertEquals(ExerciseMuscleGroup.CHEST, resolveExerciseMuscleGroup("chest", "pectorals"))
        assertEquals(ExerciseMuscleGroup.BACK, resolveExerciseMuscleGroup("back", "lats"))
        assertEquals(ExerciseMuscleGroup.SHOULDERS, resolveExerciseMuscleGroup("shoulders", "delts"))
        assertEquals(ExerciseMuscleGroup.ARMS, resolveExerciseMuscleGroup("upper arms", "biceps"))
        assertEquals(ExerciseMuscleGroup.ARMS, resolveExerciseMuscleGroup("lower arms", "forearms"))
        assertEquals(ExerciseMuscleGroup.CORE, resolveExerciseMuscleGroup("waist", "abs"))
        assertEquals(ExerciseMuscleGroup.CARDIO, resolveExerciseMuscleGroup("cardio", "cardiovascular system"))
        assertEquals(ExerciseMuscleGroup.FULL_BODY, resolveExerciseMuscleGroup("full body", null))
        assertEquals(ExerciseMuscleGroup.OTHER, resolveExerciseMuscleGroup("neck", "levator scapulae"))
    }

    @Test
    fun upperLegsGlutesSplitFromOtherLegTargets() {
        assertEquals(ExerciseMuscleGroup.GLUTES, resolveExerciseMuscleGroup("upper legs", "glutes"))
        assertEquals(ExerciseMuscleGroup.LEGS, resolveExerciseMuscleGroup("upper legs", "quads"))
        assertEquals(ExerciseMuscleGroup.LEGS, resolveExerciseMuscleGroup("upper legs", "hamstrings"))
        assertEquals(ExerciseMuscleGroup.LEGS, resolveExerciseMuscleGroup("lower legs", "calves"))
        assertEquals(ExerciseMuscleGroup.LEGS, resolveExerciseMuscleGroup("upper legs", "adductors"))
        assertEquals(ExerciseMuscleGroup.LEGS, resolveExerciseMuscleGroup("upper legs", "abductors"))
    }

    @Test
    fun legacyChineseCustomBodyPartsAndTargetsAreMapped() {
        assertEquals(ExerciseMuscleGroup.CHEST, resolveExerciseMuscleGroup("胸部", null))
        assertEquals(ExerciseMuscleGroup.GLUTES, resolveExerciseMuscleGroup("腿部", "臀肌"))
        assertEquals(ExerciseMuscleGroup.LEGS, resolveExerciseMuscleGroup("腿部", "股四头肌"))
        assertEquals(ExerciseMuscleGroup.ARMS, resolveExerciseMuscleGroup("手臂", null))
        assertEquals(ExerciseMuscleGroup.CORE, resolveExerciseMuscleGroup("核心", null))
        assertEquals(ExerciseMuscleGroup.BACK, resolveExerciseMuscleGroup(null, "背阔肌"))
        assertEquals(ExerciseMuscleGroup.SHOULDERS, resolveExerciseMuscleGroup(null, "三角肌"))
        assertEquals(ExerciseMuscleGroup.OTHER, resolveExerciseMuscleGroup("unknown-part", "unknown-target"))
        assertEquals(ExerciseMuscleGroup.OTHER, resolveExerciseMuscleGroup(null, null))
    }

    @Test
    fun storedFieldWinsThenFallbackResolvesOtherwise() {
        val stored = ExerciseEntity(
            id = 1,
            name = "custom glute bridge",
            bodyPart = "胸部",
            target = "pectorals",
            muscleGroup = ExerciseMuscleGroup.GLUTES.name,
        )
        assertEquals(ExerciseMuscleGroup.GLUTES, stored.resolvedMuscleGroup())

        val legacy = ExerciseEntity(id = 2, name = "legacy", bodyPart = "back", target = "lats")
        assertEquals(ExerciseMuscleGroup.BACK, legacy.resolvedMuscleGroup())

        val unknownStored = ExerciseEntity(
            id = 3,
            name = "legacy unknown",
            bodyPart = "waist",
            target = "abs",
            muscleGroup = "NOT_A_GROUP",
        )
        assertEquals(ExerciseMuscleGroup.CORE, unknownStored.resolvedMuscleGroup())
    }

    @Test
    fun filteringAndCountingUseResolvedClassificationWithAllZeroGroupsPresent() {
        val exercises = listOf(
            ExerciseEntity(id = 1, name = "squat", muscleGroup = ExerciseMuscleGroup.LEGS.name),
            ExerciseEntity(id = 2, name = "hip thrust", muscleGroup = ExerciseMuscleGroup.GLUTES.name),
            ExerciseEntity(id = 3, name = "legacy chest", bodyPart = "chest", target = "pectorals"),
            ExerciseEntity(id = 4, name = "legacy custom", bodyPart = "背部"),
        )
        assertEquals(
            listOf(2L),
            filterExercisesByMuscleGroup(exercises, ExerciseMuscleGroup.GLUTES).map { it.id },
        )
        assertEquals(exercises, filterExercisesByMuscleGroup(exercises, null))
        val counts = countExercisesByMuscleGroup(exercises)
        assertEquals(ExerciseMuscleGroup.entries.toSet(), counts.keys)
        assertEquals(1, counts[ExerciseMuscleGroup.LEGS])
        assertEquals(1, counts[ExerciseMuscleGroup.GLUTES])
        assertEquals(1, counts[ExerciseMuscleGroup.CHEST])
        assertEquals(1, counts[ExerciseMuscleGroup.BACK])
        assertEquals(0, counts[ExerciseMuscleGroup.ARMS])
        assertEquals(0, counts[ExerciseMuscleGroup.CARDIO])
        assertTrue(counts.values.sum() == exercises.size)
    }
}
