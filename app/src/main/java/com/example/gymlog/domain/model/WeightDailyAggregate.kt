package com.example.gymlog.domain.model

import java.time.LocalDate

/** 同一天多条体重记录的平均值及条数。 */
data class WeightDailyAggregate(
    val date: LocalDate,
    val averageWeightKg: Double,
    val entriesCount: Int,
)
