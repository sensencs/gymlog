package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.FoodNutritionEntry

/** 本地食物成分库（assets 中的《中国食物成分表》JSON）；不访问网络。 */
interface FoodNutritionRepository {
    /** 首次访问时在 IO 线程解析 asset，之后返回缓存条目（全部为每 100g）。 */
    suspend fun getAll(): List<FoodNutritionEntry>
}
