package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

/**
 * 一个训练动作。
 *
 * 预置数据来自开源动作库，只保留名称、身体部位、器械和目标肌群；
 * 用户手动新增的动作只有名称和可选的分类。
 */
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bodyPart: String? = null,
    val equipment: String? = null,
    val target: String? = null,
    val isCustom: Boolean = false,
    /** 标准中文肌肉分类枚举名（ExerciseMuscleGroup.name）；可空兼容旧数据，由迁移/Repository 回填。 */
    val muscleGroup: String? = null,
) {
    /** 仅由 Repository 从 exercise_alias / 中文翻译表填充，不落库。 */
    @Ignore
    var displayName: String? = null

    /** 搜索用别名集合（空格分隔），不落库。 */
    @Ignore
    var searchAliases: String = ""
}

/** UI 展示优先中文，没有中文别名时退回英文/自定义动作原名。 */
val ExerciseEntity.shownName: String
    get() = displayName?.takeIf { it.isNotBlank() } ?: name
