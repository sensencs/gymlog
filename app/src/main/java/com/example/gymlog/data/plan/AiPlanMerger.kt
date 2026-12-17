package com.example.gymlog.data.plan

import com.example.gymlog.data.local.PlanEntryEntity
import java.time.LocalDate

data class AiPlanUpdate(
    val existing: PlanEntryEntity,
    val draft: AiPlanDraft,
)

data class AiPlanMerge(
    val updates: List<AiPlanUpdate>,
    val inserts: List<AiPlanDraft>,
    val deletes: List<PlanEntryEntity>,
    val changes: List<AiPlanChange>,
)

/**
 * 纯函数合并：按日期 + 标准化动作名匹配已有计划条目。
 * APPEND: 命中的条目修改，其余新增，不删除；
 * OVERWRITE_PERIOD: 命中的修改、其余新增，未命中的已有时间段计划条目标记删除。
 */
fun mergeAiPlanDrafts(
    existingInRange: List<PlanEntryEntity>,
    drafts: List<AiPlanDraft>,
    mode: AiPlanApplyMode,
): AiPlanMerge {
    val existingByKey = existingInRange
        .groupBy { existingKey(it.workoutDate, it.exerciseName) }
        .mapValues { (_, entries) -> entries.sortedBy { it.id }.toMutableList() }
    val matchedIds = mutableSetOf<Long>()
    val updates = mutableListOf<AiPlanUpdate>()
    val inserts = mutableListOf<AiPlanDraft>()
    val changes = mutableListOf<AiPlanChange>()

    for (draft in drafts) {
        val key = existingKey(draft.date.toEpochDay(), draft.exerciseName)
        val existing = existingByKey[key]?.removeFirstOrNull()
        if (existing != null) {
            matchedIds += existing.id
            updates += AiPlanUpdate(existing, draft)
            changes += AiPlanChange(
                date = draft.date,
                exerciseName = draft.exerciseName,
                kind = AiPlanChangeKind.MODIFY,
                before = existingPlanSummary(existing),
                after = draftPlanSummary(draft),
            )
        } else {
            inserts += draft
            changes += AiPlanChange(
                date = draft.date,
                exerciseName = draft.exerciseName,
                kind = AiPlanChangeKind.ADD,
                before = null,
                after = draftPlanSummary(draft),
            )
        }
    }
    val deletes = if (mode == AiPlanApplyMode.OVERWRITE_PERIOD) {
        existingInRange.filter { it.id !in matchedIds }
    } else {
        emptyList()
    }
    for (entry in deletes) {
        changes += AiPlanChange(
            date = LocalDate.ofEpochDay(entry.workoutDate),
            exerciseName = entry.exerciseName,
            kind = AiPlanChangeKind.REMOVE,
            before = existingPlanSummary(entry),
            after = null,
        )
    }
    return AiPlanMerge(updates = updates, inserts = inserts, deletes = deletes, changes = changes)
}

private fun existingKey(dateEpochDay: Long, exerciseName: String): Pair<Long, String> =
    dateEpochDay to PlanTextParsing.normalizeName(exerciseName)

private fun existingPlanSummary(entry: PlanEntryEntity): String {
    val parts = mutableListOf<String>()
    val target = entry.targetRaw?.takeIf { it.isNotBlank() } ?: buildString {
        entry.targetSets?.let { append("$it 组") }
        entry.targetReps?.let { reps ->
            if (isNotEmpty()) append(" × ")
            append(if (entry.targetRepsMax != null) "$reps–${entry.targetRepsMax} 次" else "$reps 次")
        }
    }.ifBlank { "按计划" }
    parts += "目标 $target"
    val weight = entry.targetWeightText?.takeIf { it.isNotBlank() }
        ?: entry.targetWeightKg?.let { "${formatWeight(it)} kg" }
    if (weight != null) parts += "重量 $weight"
    return parts.joinToString(" · ")
}

private fun draftPlanSummary(draft: AiPlanDraft): String {
    val parts = mutableListOf<String>()
    val target = draft.targetRaw?.takeIf { it.isNotBlank() } ?: buildString {
        draft.targetSets?.let { append("$it 组") }
        draft.targetReps?.let { reps ->
            if (isNotEmpty()) append(" × ")
            append(if (draft.targetRepsMax != null) "$reps–${draft.targetRepsMax} 次" else "$reps 次")
        }
    }.ifBlank { "按计划" }
    parts += "目标 $target"
    val weight = draft.targetWeightText?.takeIf { it.isNotBlank() }
        ?: draft.targetWeightKg?.let { "${formatWeight(it)} kg" }
    if (weight != null) parts += "重量 $weight"
    return parts.joinToString(" · ")
}

private fun formatWeight(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
