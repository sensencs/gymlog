package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 成就统计用的非派生事件计数器：每种事件一行，key 为 AchievementEventType.eventKey。 */
@Entity(tableName = "achievement_event_counter")
data class AchievementEventEntity(
    @PrimaryKey val eventKey: String,
    val count: Int,
    val lastAt: Long,
)
