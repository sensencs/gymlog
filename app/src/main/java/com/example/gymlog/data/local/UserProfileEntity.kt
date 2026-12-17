package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 单行用户信息表（id 固定为 1）；字段可空以支持只填写其中几项。 */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String? = null,
    val age: Int? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
)
