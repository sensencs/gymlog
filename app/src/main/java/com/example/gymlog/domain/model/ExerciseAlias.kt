package com.example.gymlog.domain.model

/**
 * 动作中文名/别名。exerciseId 为空表示该名称已导入词表但尚未匹配到预置动作，
 * 等待后续手动或自动匹配；自定义动作本身仍存放在 exercises 表（isCustom=true）。
 */
data class ExerciseAlias(
    val id: Long = 0L,
    val exerciseId: Long? = null,
    val aliasName: String,
    val normalizedName: String,
    val source: ExerciseAliasSource,
    val isPrimary: Boolean = false,
)
