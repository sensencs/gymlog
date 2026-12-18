package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.ExerciseMuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseCatalogQueryUseCaseTest {
    private val useCase = ExerciseCatalogQueryUseCase()
    private fun exercise(
        id: Long,
        name: String,
        group: ExerciseMuscleGroup,
        displayName: String? = null,
        bodyPart: String? = null,
    ) = ExerciseEntity(
        id = id,
        name = name,
        bodyPart = bodyPart,
        muscleGroup = group.name,
    ).also { it.displayName = displayName }

    private val exercises = listOf(
        exercise(1, "barbell bench press", ExerciseMuscleGroup.CHEST, "杠铃卧推", "chest"),
        exercise(2, "dumbbell fly", ExerciseMuscleGroup.CHEST, "哑铃飞鸟", "chest"),
        exercise(3, "lat pulldown", ExerciseMuscleGroup.BACK, "高位下拉", "back"),
        exercise(4, "barbell curl", ExerciseMuscleGroup.ARMS, "杠铃弯举", "upper arms"),
        exercise(5, "plank", ExerciseMuscleGroup.CORE, "平板支撑", "waist"),
    )

    @Test
    fun categoryFilterAndKeywordSearchCombineAndKeepCustomDisplays() {
        assertEquals(
            listOf(1L, 2L),
            useCase.filter(exercises, ExerciseMuscleGroup.CHEST, "").map { it.id },
        )
        assertEquals(
            listOf(1L),
            useCase.filter(exercises, ExerciseMuscleGroup.CHEST, "卧推").map { it.id },
        )
        assertEquals(
            listOf(1L),
            useCase.filter(exercises, null, "bench").map { it.id },
        )
        assertTrue(useCase.filter(exercises, ExerciseMuscleGroup.BACK, "卧推").isEmpty())
        assertTrue(useCase.filter(exercises, null, "不存在的关键词").isEmpty())
    }

    @Test
    fun searchMatchesStandardChineseMuscleGroupLabel() {
        assertEquals(
            listOf(4L),
            useCase.filter(exercises, null, "手臂").map { it.id },
        )
        assertEquals(
            listOf(5L),
            useCase.filter(exercises, null, "核心").map { it.id },
        )
        assertEquals(
            listOf(1L, 2L),
            useCase.filter(exercises, null, "胸").map { it.id },
        )
    }

    @Test
    fun countByMuscleGroupCoversAllTenGroupsIncludingZeroCounts() {
        val counts = useCase.countByMuscleGroup(exercises)
        assertEquals(ExerciseMuscleGroup.entries.toSet(), counts.keys)
        assertEquals(2, counts[ExerciseMuscleGroup.CHEST])
        assertEquals(1, counts[ExerciseMuscleGroup.BACK])
        assertEquals(1, counts[ExerciseMuscleGroup.ARMS])
        assertEquals(1, counts[ExerciseMuscleGroup.CORE])
        assertEquals(0, counts[ExerciseMuscleGroup.LEGS])
        assertEquals(0, counts[ExerciseMuscleGroup.GLUTES])
        assertEquals(0, counts[ExerciseMuscleGroup.SHOULDERS])
        assertEquals(0, counts[ExerciseMuscleGroup.CARDIO])
        assertEquals(0, counts[ExerciseMuscleGroup.FULL_BODY])
        assertEquals(0, counts[ExerciseMuscleGroup.OTHER])
        assertEquals(exercises.size, counts.values.sum())
    }
}
