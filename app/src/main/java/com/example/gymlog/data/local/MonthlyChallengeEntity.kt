package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 已生成的当月挑战快照；monthKey 唯一，monthly_challenge 每月最多一行。 */
@Entity(
    tableName = "monthly_challenge",
    indices = [Index(value = ["monthKey"], unique = true)],
)
data class MonthlyChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthKey: String,
    val templateId: String,
    val title: String,
    val description: String,
    val targetValue: Double,
    val unit: String,
    val emoji: String,
    val completed: Boolean = false,
    val completedAt: Long? = null,
)
