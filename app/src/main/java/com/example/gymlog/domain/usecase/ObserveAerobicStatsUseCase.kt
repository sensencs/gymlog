package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AerobicDailyTotal
import com.example.gymlog.domain.model.AerobicRecord
import com.example.gymlog.domain.model.AerobicStats
import com.example.gymlog.domain.model.AerobicTypeTotal
import com.example.gymlog.domain.repository.AerobicRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 统计页有氧聚合：总时长/次数/卡路里/平均时长、连续每日趋势、按类型汇总。 */
class ObserveAerobicStatsUseCase(private val repository: AerobicRepository) {
    operator fun invoke(startDate: LocalDate, endDate: LocalDate): Flow<AerobicStats> =
        repository.observeRange(startDate, endDate).map { records ->
            computeAerobicStats(records, startDate, endDate)
        }
}

internal fun computeAerobicStats(
    records: List<AerobicRecord>,
    startDate: LocalDate,
    endDate: LocalDate,
): AerobicStats {
    if (endDate.isBefore(startDate)) return AerobicStats()
    val startEpoch = startDate.toEpochDay()
    val endEpoch = endDate.toEpochDay()
    val inRange = records
        .filter { it.date.toEpochDay() in startEpoch..endEpoch }
        .filter { it.durationMinutes >= 0 }
        .sortedWith(compareBy<AerobicRecord> { it.date }.thenBy { it.id })
    val byDate = inRange.groupBy { it.date }
    val dailyTotals = (startEpoch..endEpoch).map { epoch ->
        val date = LocalDate.ofEpochDay(epoch)
        val dayRecords = byDate[date].orEmpty()
        AerobicDailyTotal(
            date = date,
            durationMinutes = dayRecords.sumOf { it.durationMinutes },
            count = dayRecords.size,
            calories = dayRecords.sumOf { it.calories ?: 0 },
        )
    }
    val totals = inRange.map { it.calories }.filterNotNull()
    val typeTotals = inRange
        .groupBy { it.type.trim().ifBlank { "其他" } }
        .map { (type, typeRecords) ->
            AerobicTypeTotal(
                type = type,
                durationMinutes = typeRecords.sumOf { it.durationMinutes },
                count = typeRecords.size,
                calories = typeRecords.sumOf { it.calories ?: 0 },
            )
        }
        .sortedWith(
            compareByDescending<AerobicTypeTotal> { it.durationMinutes }
                .thenByDescending { it.count }
                .thenBy { it.type },
        )
    val totalDuration = inRange.sumOf { it.durationMinutes }
    return AerobicStats(
        totalDurationMinutes = totalDuration,
        totalCount = inRange.size,
        totalCalories = totals.sum(),
        hasCalories = totals.isNotEmpty(),
        averageDurationMinutes = if (inRange.isEmpty()) 0.0 else totalDuration.toDouble() / inRange.size,
        activeDays = dailyTotals.count { it.count > 0 },
        dailyTotals = dailyTotals,
        typeTotals = typeTotals,
    )
}
