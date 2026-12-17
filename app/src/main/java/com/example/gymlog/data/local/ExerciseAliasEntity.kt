package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.gymlog.domain.model.ExerciseAliasSource

/**
 * 动作中文名/别名，独立于 exercises（自定义动作仍用 exercises.isCustom）和计划手动映射表。
 * exerciseId 可为空：词表已导入但还没匹配到预置动作。
 */
@Entity(
    tableName = "exercise_alias",
    indices = [
        Index(value = ["normalizedName"], unique = true),
        Index("exerciseId"),
    ],
)
data class ExerciseAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseId: Long? = null,
    val aliasName: String,
    val normalizedName: String,
    val source: ExerciseAliasSource,
    val isPrimary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
