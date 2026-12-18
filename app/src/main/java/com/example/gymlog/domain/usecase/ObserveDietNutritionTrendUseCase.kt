package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.repository.DietRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 每日营养趋势：按日期区间返回连续日期序列；缺记录日期以 hasRecords=false 标记，
 * 数值虽为 0 但统计图/日均必须跳过，不能当成真实摄入。
 */
class ObserveDietNutritionTrendUseCase(private val repository: DietRepository) {
    operator fun invoke(startDateEpochDay: Long, endDateEpochDay: Long): Flow<List<DietDailyTotal>> =
        repository.observeDailyTotals(startDateEpochDay, endDateEpochDay).map { rows ->
            fillMissingDietDays(startDateEpochDay, endDateEpochDay, rows)
        }
}

internal fun fillMissingDietDays(
    startDateEpochDay: Long,
    endDateEpochDay: Long,
    rows: List<DietDailyTotal>,
): List<DietDailyTotal> {
    if (endDateEpochDay < startDateEpochDay) return emptyList()
    val byDate = rows.filter { it.date in startDateEpochDay..endDateEpochDay }.associateBy { it.date }
    return (startDateEpochDay..endDateEpochDay).map { date ->
        byDate[date] ?: DietDailyTotal(date = date, calories = 0, hasRecords = false)
    }
}
