package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.WaterRangeSummary
import com.example.gymlog.domain.model.WaterDailyTotal
import kotlinx.coroutines.flow.Flow

interface WaterRepository {
    fun observeDayTotal(date: Long): Flow<Int>

    fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<WaterDailyTotal>>

    fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary>

    /** 对某天累计量做增量调整（负数可减少，结果不低于 0），返回调整后的总量。 */
    suspend fun adjustDayTotal(date: Long, deltaMl: Int, timestamp: Long? = null): Int

    /** 直接设置某天总量（0 表示清除当天记录），返回最终总量。 */
    suspend fun setDayTotal(date: Long, totalMl: Int, timestamp: Long? = null): Int
}
