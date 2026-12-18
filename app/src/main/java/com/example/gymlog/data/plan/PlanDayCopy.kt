package com.example.gymlog.data.plan

import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity

/**
 * 复制一天计划时仅重设主键和日期，完整保留动作、目标组数/次数/重量、备注、
 * 动作库匹配、排序及计划归属等全部计划内容。
 */
internal fun copyPlanEntriesToDate(
    entries: List<PlanEntryEntity>,
    targetDateEpochDay: Long,
): List<PlanEntryEntity> = entries.map { entry ->
    entry.copy(
        id = 0L,
        workoutDate = targetDateEpochDay,
    )
}

internal fun copyPlanDaysToDate(
    days: List<PlanDayEntity>,
    targetDateEpochDay: Long,
): List<PlanDayEntity> = days.map { day ->
    day.copy(date = targetDateEpochDay)
}
