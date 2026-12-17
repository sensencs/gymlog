package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 某天训练会话的时间边界，仅用于今日汇总的“总时长”，与 workout_sets 分开存储。
 * startedAt/lastActivityAt 为 System.currentTimeMillis()。
 */
@Entity(tableName = "workout_session")
data class WorkoutSessionEntity(
    @PrimaryKey val date: Long,
    val startedAt: Long,
    val lastActivityAt: Long,
)
