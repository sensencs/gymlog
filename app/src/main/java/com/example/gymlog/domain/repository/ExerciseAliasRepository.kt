package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.ExerciseAlias
import com.example.gymlog.domain.model.ExerciseAliasSource
import kotlinx.coroutines.flow.Flow

data class XunjiAliasImportSummary(
    val totalNames: Int,
    val matchedCount: Int,
    val unresolvedCount: Int,
    val datasetChineseCount: Int = 0,
)

interface ExerciseAliasRepository {
    fun observeAll(): Flow<List<ExerciseAlias>>

    fun observeByExercise(exerciseId: Long): Flow<List<ExerciseAlias>>

    /** normalizedName 使用 ExerciseNameMatcher.normalizeSimple（保留括号限定词）。 */
    suspend fun findByNormalizedName(normalizedName: String): ExerciseAlias?

    /** 保存/更新别名映射；source=MANUAL 时表示用户手动纠正。 */
    suspend fun saveAlias(
        aliasName: String,
        exerciseId: Long?,
        source: ExerciseAliasSource,
        isPrimary: Boolean = false,
    ): ExerciseAlias

    suspend fun deleteAlias(id: Long)

    /** 首次启动把 assets 的 1213 个训记标准中文名导入 exercise_alias（幂等）。 */
    suspend fun seedXunjiAliasesIfNeeded(): XunjiAliasImportSummary

    /** 重新尝试匹配尚未关联动作的别名。 */
    suspend fun rematchUnresolvedAliases(): Int
}
