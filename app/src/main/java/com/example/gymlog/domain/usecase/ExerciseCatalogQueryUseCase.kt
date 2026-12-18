package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import com.example.gymlog.domain.model.ExerciseCategoryFilter
import com.example.gymlog.domain.model.ExerciseMuscleGroup
import com.example.gymlog.domain.model.countExercisesByCategory
import com.example.gymlog.domain.model.countExercisesByMuscleGroup
import com.example.gymlog.domain.model.filterExercisesByCategory
import com.example.gymlog.domain.model.filterExercisesByMuscleGroup

/**
 * 动作库查询用例：
 * - 分类筛选和分类+关键词搜索复用现有中文/别名搜索规则；
 * - 计数覆盖全部 10 个标准分类，无数据分类返回 0。
 */
class ExerciseCatalogQueryUseCase {
    fun filter(
        exercises: List<ExerciseEntity>,
        muscleGroup: ExerciseMuscleGroup?,
        query: String,
    ): List<ExerciseEntity> {
        val inGroup = filterExercisesByMuscleGroup(exercises, muscleGroup)
        val tokens = tokenizeExerciseQuery(query)
        return if (tokens.isEmpty()) inGroup else inGroup.filter { it.matchesExerciseTokens(tokens) }
    }

    fun countByMuscleGroup(
        exercises: List<ExerciseEntity>,
    ): Map<ExerciseMuscleGroup, Int> = countExercisesByMuscleGroup(exercises)

    fun filter(
        exercises: List<ExerciseEntity>,
        category: ExerciseCategoryFilter,
        query: String,
    ): List<ExerciseEntity> {
        val inCategory = filterExercisesByCategory(exercises, category)
        val tokens = tokenizeExerciseQuery(query)
        return if (tokens.isEmpty()) inCategory else inCategory.filter { it.matchesExerciseTokens(tokens) }
    }

    fun countByCategory(
        exercises: List<ExerciseEntity>,
    ): Map<ExerciseCategoryFilter, Int> = countExercisesByCategory(exercises)
}
