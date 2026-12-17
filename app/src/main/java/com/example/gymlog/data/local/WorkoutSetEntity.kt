package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 一条按组保存的训练记录。
 *
 * date 使用 LocalDate.toEpochDay()。exerciseName 是保存时的动作名快照，
 * 之后在动作库里删除该动作，历史训练记录仍然可以完整展示。
 * done 只用于界面上的完成勾选，不影响正式容量统计。
 */
@Entity(tableName = "workout_sets")
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val setType: SetType = SetType.DEFAULT,
    val weightKg: Double,
    val reps: Int,
    val done: Boolean = false,
    val orderIndex: Int = 0,
    val note: String? = null,
    val rpe: Float? = null,
) {
    /** 只有正式组（默认组）贡献容量：重量 × 次数。 */
    fun formalVolume(): Double =
        if (setType == SetType.DEFAULT) weightKg * reps else 0.0

    /** Epley 公式：weight × (1 + reps / 30)。 */
    fun estimatedOneRepMax(): Double =
        weightKg * (1.0 + reps / 30.0)
}
