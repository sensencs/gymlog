package com.example.gymlog.domain.model

data class TodayWorkoutSummary(
    val totalSets: Int = 0,
    val doneSets: Int = 0,
    val progressPercent: Int = 0,
    val totalDurationMillis: Long = 0L,
)
