package com.example.gymlog.domain.model

import java.time.LocalDate

/** 一条按日期保存的实际有氧运动记录。 */
data class AerobicRecord(
    val id: Long = 0L,
    val date: LocalDate,
    val type: String,
    val durationMinutes: Int,
    val calories: Int? = null,
    val distanceKm: Double? = null,
    val note: String? = null,
)

data class AerobicDailyTotal(
    val date: LocalDate,
    val durationMinutes: Int = 0,
    val count: Int = 0,
    val calories: Int = 0,
)

data class AerobicTypeTotal(
    val type: String,
    val durationMinutes: Int,
    val count: Int,
    val calories: Int,
)

data class AerobicStats(
    val totalDurationMinutes: Int = 0,
    val totalCount: Int = 0,
    val totalCalories: Int = 0,
    val hasCalories: Boolean = false,
    val averageDurationMinutes: Double = 0.0,
    val activeDays: Int = 0,
    val dailyTotals: List<AerobicDailyTotal> = emptyList(),
    val typeTotals: List<AerobicTypeTotal> = emptyList(),
)
