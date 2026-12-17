package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_config")
data class AiConfigEntity(
    @PrimaryKey val id: Int = 1,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
)
