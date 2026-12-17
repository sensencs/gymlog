package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room 的最小占位实体。
 * 当前阶段还没有训练记录业务，仅用于验证 Room + KSP 链路已接通。
 */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long = 0,
    val exerciseName: String = "",
    val sets: Int = 0,
    val reps: Int = 0,
    val weightKg: Double? = null,
)
