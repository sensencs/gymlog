package com.example.gymlog.domain.usecase

import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.domain.model.AiAnalysisDateRange
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** 默认分析范围：有当前计划则用计划起止范围，否则最近 8 周（含今天）。 */
class ResolveAiAnalysisRangeUseCase(
    private val trainingPlanRepository: TrainingPlanRepository,
) {
    suspend operator fun invoke(): AiAnalysisDateRange {
        val entries = trainingPlanRepository.allEntries.first()
        if (entries.isNotEmpty()) {
            val dates = entries.map { it.workoutDate }
            return AiAnalysisDateRange(
                startDate = LocalDate.ofEpochDay(dates.min()),
                endDate = LocalDate.ofEpochDay(dates.max()),
            )
        }
        val today = LocalDate.now()
        return AiAnalysisDateRange(today.minusWeeks(8), today)
    }
}
