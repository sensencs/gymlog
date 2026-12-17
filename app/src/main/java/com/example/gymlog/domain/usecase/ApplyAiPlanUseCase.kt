package com.example.gymlog.domain.usecase

import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.data.plan.AiPlanApplyMode
import com.example.gymlog.data.plan.AiPlanApplyResult
import com.example.gymlog.data.plan.AiPlanDraft
import java.time.LocalDate

class ApplyAiPlanUseCase(private val trainingPlanRepository: TrainingPlanRepository) {
    suspend operator fun invoke(
        startDate: LocalDate,
        endDate: LocalDate,
        drafts: List<AiPlanDraft>,
        mode: AiPlanApplyMode,
    ): AiPlanApplyResult = trainingPlanRepository.applyAiPlanAdjustments(
        startDate = startDate,
        endDate = endDate,
        drafts = drafts,
        mode = mode,
    )
}
