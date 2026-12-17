package com.example.gymlog.data.plan

import java.time.LocalDate

enum class AiPlanApplyMode {
    APPEND,
    OVERWRITE_PERIOD,
}

enum class AiPlanChangeKind {
    ADD,
    MODIFY,
    REMOVE,
}

/** 从 AI 建议 CSV/结构化文本解析出的一条计划目标。 */
data class AiPlanDraft(
    val date: LocalDate,
    val exerciseName: String,
    val targetSets: Int? = null,
    val targetReps: Int? = null,
    val targetRepsMax: Int? = null,
    val targetWeightKg: Double? = null,
    val targetWeightText: String? = null,
    val targetRaw: String? = null,
    val notes: String? = null,
)

data class AiPlanChange(
    val date: LocalDate,
    val exerciseName: String,
    val kind: AiPlanChangeKind,
    val before: String? = null,
    val after: String? = null,
)

data class AiPlanPreview(
    val changes: List<AiPlanChange>,
    val addedCount: Int,
    val modifiedCount: Int,
    val removedCount: Int,
    val entries: List<AiPlanDraft>,
    val mode: AiPlanApplyMode,
)

data class AiPlanApplyResult(
    val addedCount: Int,
    val modifiedCount: Int,
    val removedCount: Int,
    val newPlanName: String? = null,
)
