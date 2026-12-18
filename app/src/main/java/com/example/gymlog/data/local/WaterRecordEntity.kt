package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 单日饮水记录：date 为 LocalDate.toEpochDay()，amountMl 为当天累计饮水量（毫升）。 */
@Entity(
    tableName = "water_record",
    indices = [Index(value = ["date"], unique = true)],
)
data class WaterRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: Long,
    val amountMl: Int,
    val timestamp: Long? = null,
)
