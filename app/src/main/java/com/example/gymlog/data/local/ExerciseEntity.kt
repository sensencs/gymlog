package com.example.gymlog.data.local

import androidx.room.Entity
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
)
