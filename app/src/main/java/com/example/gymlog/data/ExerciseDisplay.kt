package com.example.gymlog.data

import com.example.gymlog.data.local.ExerciseAliasEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.ExerciseAliasSource

/** 与 exercise_media.json / exercise_zh.json / xunji_alias_map.json 共用的动作唯一 key。 */
fun exerciseAssetKey(
    name: String,
    bodyPart: String?,
    equipment: String?,
    target: String?,
): String = listOf(name, bodyPart.orEmpty(), equipment.orEmpty(), target.orEmpty())
    .joinToString("|") { it.trim().lowercase() }

fun ExerciseEntity.assetKey(): String =
    exerciseAssetKey(name, bodyPart, equipment, target)

/**
 * 给 Room 返回的动作补上仅展示/搜索用的中文名与别名（@Ignore 字段），
 * 不改数据库中的英文 name，媒体映射仍使用英文原键。
 */
fun enrichExercisesWithAliases(
    exercises: List<ExerciseEntity>,
    aliases: List<ExerciseAliasEntity>,
): List<ExerciseEntity> {
    val aliasesByExercise = aliases
        .filter { it.exerciseId != null }
        .groupBy { it.exerciseId }
    return exercises.map { exercise ->
        val rows = aliasesByExercise[exercise.id].orEmpty()
        val displayName = rows.firstOrNull { it.isPrimary }?.aliasName
            ?: rows.firstOrNull { it.source == ExerciseAliasSource.DATASET_ZH }?.aliasName
            ?: rows.firstOrNull()?.aliasName
        exercise.copy().also { enriched ->
            enriched.displayName = displayName
            enriched.searchAliases = rows.joinToString(" ") { it.aliasName }
        }
    }
}
