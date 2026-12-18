package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.repository.WeightRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 体重区间曲线：按天聚合平均体重，缺失日期不生成数据点。 */
class ObserveWeightCurveUseCase(private val repository: WeightRepository) {
    operator fun invoke(startDate: LocalDate, endDate: LocalDate): Flow<List<WeightCurvePoint>> =
        repository.observeDailyAggregates(startDate, endDate).map { aggregates ->
            aggregates.map { WeightCurvePoint(it.date, it.averageWeightKg) }
        }
}
