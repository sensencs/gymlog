package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 主页磁贴排序配置表：每行一个磁贴，position 从 0 开始。 */
@Entity(tableName = "home_tile_order")
data class HomeTileOrderEntity(
    @PrimaryKey val tileId: String,
    val position: Int,
)
