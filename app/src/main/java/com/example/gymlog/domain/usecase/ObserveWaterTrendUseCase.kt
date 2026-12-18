package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterDailyPoint
import com.example.gymlog.domain.model.WaterDailyTotal
import com.example.gymlog.domain.repository.WaterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 饮水趋势：按所选日期范围返回连续日期点；无记录天保留日期但值为 null（曲线断开，不画 0）。 */
class ObserveWaterTrendUseCase(
    private val repository: WaterRepository,
) {
    operator fun invoke(startDate: Long, endDate: Long): Flow<List<WaterDailyPoint>> =
        repository.observeDailyTotals(startDate, endDate).map { recorded ->
            buildWaterTrend(startDate, endDate, recorded)
        }
}

internal fun buildWaterTrend(
    startDate: Long,
    endDate: Long,
    recorded: List<WaterDailyTotal>,
): List<WaterDailyPoint> {
    if (startDate > endDate) return emptyList()
    val byDate = recorded.associate { it.date to it.amountMl }
    val result = ArrayList<WaterDailyPoint>((endDate - startDate + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    var day = startDate
    while (day <= endDate) {
        result += WaterDailyPoint(date = day, amountMl = byDate[day])
        day += 1
    }
    return result
}
