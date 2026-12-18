package com.example.gymlog.data.plan

import com.example.gymlog.data.local.PlanEntryEntity

/**
 * 找出替换某个计划动作时需要同步更新的当前/未来计划条目。
 * 规则：
 * 1. 当前日期：任意计划中同动作名（规范化后相同）或同动作库 id 的条目都移除旧动作；
 * 2. 未来日期：同一 planId 内匹配同动作名/同动作库 id，或同一模板位置
 *    （source 有 weekday 时：同 weekday + 同 itemOrder）；
 * 3. source 本身包含在内，只同步 source 所在日期起的条目。
 * 仅返回应更新的 plan_entries，不改动任何实际训练记录。
 */
internal fun findPlanEntriesToReplace(
    entries: List<PlanEntryEntity>,
    sourceEntry: PlanEntryEntity?,
    oldExerciseId: Long?,
): List<PlanEntryEntity> {
    if (sourceEntry == null) return emptyList()
    val oldKey = ExerciseNameMatcher.aliasKey(sourceEntry.exerciseName)
    return entries
        .filter { entry ->
            val sameDay = entry.workoutDate == sourceEntry.workoutDate
            val samePlanFuture = entry.planId == sourceEntry.planId &&
                entry.workoutDate >= sourceEntry.workoutDate
            if (!(sameDay || samePlanFuture)) return@filter false
            val sameName = oldKey.isNotEmpty() &&
                ExerciseNameMatcher.aliasKey(entry.exerciseName) == oldKey
            val sameId = oldExerciseId != null && entry.exerciseId == oldExerciseId
            val sameTemplateSlot = entry.planId == sourceEntry.planId &&
                sourceEntry.weekday != null &&
                entry.weekday == sourceEntry.weekday &&
                entry.itemOrder == sourceEntry.itemOrder
            if (sameDay) {
                sameName || sameId
            } else {
                sameName || sameId || sameTemplateSlot
            }
        }
        .sortedWith(
            compareBy<PlanEntryEntity> { it.workoutDate }
                .thenBy { it.planId }
                .thenBy { it.itemOrder }
                .thenBy { it.id },
        )
}

/**
 * 计算同一天、同一计划内上移/下移后的条目 id 顺序；越界返回 null。
 */
internal fun reorderedPlanEntryIds(
    entries: List<PlanEntryEntity>,
    planId: Long,
    entryId: Long,
    direction: Int,
): List<Long>? {
    val ordered = entries
        .filter { it.planId == planId }
        .sortedWith(compareBy<PlanEntryEntity> { it.itemOrder }.thenBy { it.id })
    val index = ordered.indexOfFirst { it.id == entryId }
    val target = index + direction
    if (index < 0 || target !in ordered.indices) return null
    val reordered = ordered.toMutableList().apply {
        val moved = removeAt(index)
        add(target, moved)
    }
    return reordered.map { it.id }
}
