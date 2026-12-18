package com.example.gymlog.domain.model

import java.time.LocalDate

/** 一条体重记录；date 对外使用 LocalDate，数据库按 yyyy-MM-dd 存储。 */
data class WeightRecord(
    val id: Long = 0L,
    val date: LocalDate,
    val weightKg: Double,
    val note: String? = null,
)
