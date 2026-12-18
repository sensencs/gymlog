package com.example.gymlog.domain.model

/** 现有内置有氧类型；用户自定义类型存入 aerobic_type 表。 */
val DEFAULT_AEROBIC_TYPES: List<String> = listOf("跑步", "骑行", "游泳", "快走")

data class AerobicType(
    val id: Long = 0L,
    val name: String,
    val createdAt: Long = 0L,
)
