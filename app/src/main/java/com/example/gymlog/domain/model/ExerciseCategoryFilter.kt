package com.example.gymlog.domain.model

import com.example.gymlog.data.local.ExerciseEntity

/** 动作库与动作选择器共享的顶部筛选分类；包含 10 个标准肌肉分类与“自定义”。 */
enum class ExerciseCategoryFilter(
    val displayName: String,
    val muscleGroup: ExerciseMuscleGroup? = null,
    val customOnly: Boolean = false,
) {
    ALL("全部"),
    CHEST("胸", ExerciseMuscleGroup.CHEST),
    BACK("背", ExerciseMuscleGroup.BACK),
    LEGS("腿", ExerciseMuscleGroup.LEGS),
    GLUTES("臀", ExerciseMuscleGroup.GLUTES),
    SHOULDERS("肩", ExerciseMuscleGroup.SHOULDERS),
    ARMS("手臂", ExerciseMuscleGroup.ARMS),
    CORE("核心", ExerciseMuscleGroup.CORE),
    CARDIO("有氧", ExerciseMuscleGroup.CARDIO),
    FULL_BODY("全身", ExerciseMuscleGroup.FULL_BODY),
    OTHER("其他", ExerciseMuscleGroup.OTHER),
    CUSTOM("自定义", customOnly = true),
}

/** 统一分类筛选规则；标准分类包含具有该分类的自定义动作，“自定义”只看 isCustom。 */
fun filterExercisesByCategory(
    exercises: List<ExerciseEntity>,
    category: ExerciseCategoryFilter,
): List<ExerciseEntity> = when {
    category == ExerciseCategoryFilter.ALL -> exercises
    category.customOnly -> exercises.filter { it.isCustom }
    else -> filterExercisesByMuscleGroup(exercises, category.muscleGroup)
}

fun countExercisesByCategory(
    exercises: List<ExerciseEntity>,
): Map<ExerciseCategoryFilter, Int> {
    val groupCounts = countExercisesByMuscleGroup(exercises)
    return ExerciseCategoryFilter.entries.associateWith { category ->
        when {
            category == ExerciseCategoryFilter.ALL -> exercises.size
            category.customOnly -> exercises.count { it.isCustom }
            else -> category.muscleGroup?.let { groupCounts[it] } ?: 0
        }
    }
}
