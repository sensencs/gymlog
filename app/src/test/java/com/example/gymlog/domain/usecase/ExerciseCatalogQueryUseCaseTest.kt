package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.ExerciseCategoryFilter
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

    @Test
    fun categoryFilterEnumCoversAllStandardGroupsPlusCustom() {
        assertEquals(
            listOf("全部", "胸", "背", "腿", "臀", "肩", "手臂", "核心", "有氧", "全身", "其他", "自定义"),
            ExerciseCategoryFilter.entries.map { it.displayName },
        )
        assertEquals(12, ExerciseCategoryFilter.entries.size)
    }

    @Test
    fun customFilterSeparatesCustomActionsWhileStandardGroupStillContainsThem() {
        val withCustom = exercises + exercise(
            id = 6,
            name = "自定义背划船",
            group = ExerciseMuscleGroup.BACK,
            displayName = "自定义背划船",
        ).copy(isCustom = true)

        assertEquals(
            listOf(6L),
            useCase.filter(withCustom, ExerciseCategoryFilter.CUSTOM, "").map { it.id },
        )
        assertEquals(
            listOf(6L),
            useCase.filter(withCustom, ExerciseCategoryFilter.CUSTOM, "背划船").map { it.id },
        )
        assertEquals(
            listOf(3L, 6L),
            useCase.filter(withCustom, ExerciseCategoryFilter.BACK, "").map { it.id },
        )
        assertTrue(useCase.filter(withCustom, ExerciseCategoryFilter.CHEST, "背划船").isEmpty())

        val counts = useCase.countByCategory(withCustom)
        assertEquals(ExerciseCategoryFilter.entries.toSet(), counts.keys)
        assertEquals(6, counts[ExerciseCategoryFilter.ALL])
        assertEquals(1, counts[ExerciseCategoryFilter.CUSTOM])
        assertEquals(2, counts[ExerciseCategoryFilter.BACK])
        assertEquals(2, counts[ExerciseCategoryFilter.CHEST])
        assertEquals(1, counts[ExerciseCategoryFilter.ARMS])
        assertEquals(1, counts[ExerciseCategoryFilter.CORE])
        assertEquals(0, counts[ExerciseCategoryFilter.LEGS])
        assertEquals(0, counts[ExerciseCategoryFilter.OTHER])
    }
}
