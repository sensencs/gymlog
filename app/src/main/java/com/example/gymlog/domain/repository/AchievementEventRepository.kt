package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.AchievementEventType
import kotlinx.coroutines.flow.Flow

/** 无法从既有业务表直接推导的习惯事件计数：AI 计划同步、CSV 导出。 */
interface AchievementEventRepository {
    fun observeCount(type: AchievementEventType): Flow<Int>

    suspend fun getAllCounts(): Map<AchievementEventType, Int>

    suspend fun increment(type: AchievementEventType, at: Long = System.currentTimeMillis()): Int
}
