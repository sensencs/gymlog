package com.example.gymlog.data.plan

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * 把计划模板按用户选择的开始日期排成具体日期：
 * 第 1 周从开始日期所在自然周的周一开始，早于开始日期的星期几自动跳过；
 * 没有日期/周数的明细行按周重复，主项占位目标用进阶表逐周解析。
 */
object PlanScheduler {
    fun schedule(template: PlanTemplate, startDate: LocalDate): ScheduledPlan {
        val monday = startDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val explicitMaxWeek = template.entries
            .mapNotNull { it.weekNumber }
            .maxOrNull() ?: 1
        val totalWeeks = maxOf(template.totalWeeks ?: 1, explicitMaxWeek)
        val dateOrder = mutableMapOf<LocalDate, Int>()
        val scheduled = mutableListOf<PlanEntryDraft>()

        fun addForDate(source: PlanEntryDraft, weekNumber: Int, date: LocalDate) {
            val order = dateOrder.getOrDefault(date, 0)
            dateOrder[date] = order + 1
            val resolved = resolveMainLift(source, weekNumber, template.progression)
            scheduled.add(
                resolved.copy(
                    date = date,
                    weekNumber = weekNumber,
                    weekday = date.dayOfWeek.value,
                    orderIndex = order,
                ),
            )
        }

        for (entry in template.entries) {
            val explicitDate = entry.date
            if (explicitDate != null) {
                val week = entry.weekNumber ?: run {
                    val diff = ChronoUnit.DAYS.between(monday, explicitDate)
                    ((diff / 7) + 1).toInt().coerceAtLeast(1)
                }
                addForDate(entry, week, explicitDate)
                continue
            }
            val weekday = entry.weekday ?: continue
            val explicitWeek = entry.weekNumber
            if (explicitWeek != null) {
                val date = monday.plusDays(((explicitWeek - 1) * 7L + (weekday - 1)))
                if (!date.isBefore(startDate)) addForDate(entry, explicitWeek, date)
            } else {
                for (week in 1..totalWeeks) {
                    val date = monday.plusDays(((week - 1) * 7L + (weekday - 1)))
                    if (!date.isBefore(startDate)) addForDate(entry, week, date)
                }
            }
        }

        val orderedEntries = scheduled.sortedWith(
            compareBy<PlanEntryDraft> { it.date }.thenBy { it.orderIndex },
        )
        val days = orderedEntries
            .groupBy { it.date!! }
            .map { (date, entries) ->
                val focus = template.dayFocusByWeekday[date.dayOfWeek.value]
                PlanDayDraft(
                    date = date,
                    weekNumber = entries.first().weekNumber,
                    weekday = date.dayOfWeek.value,
                    focus = focus?.focus,
                    notes = focus?.note,
                )
            }
            .sortedBy { it.date }
        return ScheduledPlan(
            entries = orderedEntries,
            days = days,
            dates = days.mapNotNull { it.date },
        )
    }

    private fun resolveMainLift(
        entry: PlanEntryDraft,
        weekNumber: Int,
        progression: Map<String, Map<Int, ProgressionTarget>>,
    ): PlanEntryDraft {
        if (progression.isEmpty()) return entry
        val rawTexts = listOfNotNull(entry.targetRaw, entry.targetWeightText)
        val usesMainPlan = rawTexts.any { text ->
            Regex("主计划|主项计划|按表|进阶|见.*计划", RegexOption.IGNORE_CASE).containsMatchIn(text)
        }
        if (!usesMainPlan) return entry
        val exerciseKey = PlanTextParsing.normalizeName(entry.exerciseName)
        if (exerciseKey.isEmpty()) return entry
        val matched = progression.entries
            .filter { (key, _) -> key.isNotEmpty() && (exerciseKey.contains(key) || key.contains(exerciseKey)) }
            .maxByOrNull { it.key.length }
            ?: return entry
        val weekTarget = matched.value[weekNumber] ?: return entry
        return entry.copy(
            targetSets = weekTarget.parsed.sets ?: entry.targetSets,
            targetReps = weekTarget.parsed.reps ?: entry.targetReps,
            targetRepsMax = weekTarget.parsed.repsMax ?: entry.targetRepsMax,
            targetDurationSeconds = weekTarget.parsed.durationSeconds ?: entry.targetDurationSeconds,
            targetDistanceMeters = weekTarget.parsed.distanceMeters ?: entry.targetDistanceMeters,
            targetRaw = weekTarget.targetRaw ?: entry.targetRaw,
            targetWeightText = weekTarget.weightText ?: entry.targetWeightText,
            targetWeightKg = weekTarget.weightKg ?: entry.targetWeightKg,
        )
    }
}
