package com.example.gymlog.domain.usecase

import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.data.plan.AiPlanApplyMode
import com.example.gymlog.data.plan.AiPlanPreview
import com.example.gymlog.data.plan.AiPlanTextParser
import com.example.gymlog.data.plan.mergeAiPlanDrafts
import java.time.LocalDate

class PreviewAiPlanTextUseCase(private val trainingPlanRepository: TrainingPlanRepository) {
    suspend operator fun invoke(
        text: String,
        startDate: LocalDate,
        endDate: LocalDate,
        mode: AiPlanApplyMode,
    ): AiPlanPreview {
        val drafts = AiPlanTextParser.parse(text, startDate, endDate)
        val existing = trainingPlanRepository.getPlanEntriesBetween(startDate, endDate)
        val merge = mergeAiPlanDrafts(existing, drafts, mode)
        return AiPlanPreview(
            changes = merge.changes,
            addedCount = merge.inserts.size,
            modifiedCount = merge.updates.size,
            removedCount = merge.deletes.size,
            entries = drafts,
            mode = mode,
        )
    }
}
