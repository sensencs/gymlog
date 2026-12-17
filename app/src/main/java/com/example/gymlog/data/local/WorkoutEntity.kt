package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 一条训练记录。
 *
 * exerciseName 是保存时的动作名快照：之后在动作库里删除该动作，
 * 历史训练记录仍然可以完整展示。exerciseId 只作关联参考，不设外键。
 */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val exerciseName: String,
    val dateEpochDay: Long,
    val sets: Int,
    val weightKg: Double,
    val reps: Int,
    val note: String? = null,
) {
    /** 单条容量 = 组数 × 重量(kg) × 次数。 */
    fun volume(): Double = sets * weightKg * reps
}
