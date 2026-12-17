package com.example.gymlog.data.plan

import java.time.LocalDate

enum class PlanImportMode {
    APPEND,
    OVERWRITE_FUTURE,
}

data class WorkbookSheet(
    val name: String,
    val rows: List<List<String>>,
)

data class ParsedWorkbook(
    val fileName: String,
    val sheets: List<WorkbookSheet>,
)

data class ParsedTarget(
    val sets: Int? = null,
    val reps: Int? = null,
    val repsMax: Int? = null,
    val durationSeconds: Int? = null,
    val distanceMeters: Int? = null,
)

data class ProgressionTarget(
    val weightKg: Double? = null,
    val weightText: String? = null,
    val targetRaw: String? = null,
    val parsed: ParsedTarget = ParsedTarget(),
)

data class DayFocus(
    val focus: String,
    val note: String? = null,
)

/** 解析后的计划模板（尚未排期）：周几/周数/日期还是原表语义。 */
data class PlanTemplate(
    val planName: String,
    val sourceFileName: String,
    val entries: List<PlanEntryDraft>,
    val dayFocusByWeekday: Map<Int, DayFocus> = emptyMap(),
    val progression: Map<String, Map<Int, ProgressionTarget>> = emptyMap(),
    val rulesText: String? = null,
    val totalWeeks: Int? = null,
    val detectedHeaders: List<String> = emptyList(),
    val sampleRows: List<List<String>> = emptyList(),
)

data class PlanEntryDraft(
    val date: LocalDate? = null,
    val weekNumber: Int? = null,
    val weekday: Int? = null,
    val exerciseName: String,
    val targetSets: Int? = null,
    val targetReps: Int? = null,
    val targetRepsMax: Int? = null,
    val targetDurationSeconds: Int? = null,
    val targetDistanceMeters: Int? = null,
    val targetRaw: String? = null,
    val targetWeightText: String? = null,
    val targetWeightKg: Double? = null,
    val notes: String? = null,
    val orderIndex: Int = 0,
    val exerciseId: Long? = null,
)

data class PlanDayDraft(
    val date: LocalDate? = null,
    val weekNumber: Int? = null,
    val weekday: Int? = null,
    val focus: String? = null,
    val notes: String? = null,
)

data class ScheduledPlan(
    val entries: List<PlanEntryDraft>,
    val days: List<PlanDayDraft>,
    val dates: List<LocalDate>,
) {
    val entryCount: Int get() = entries.size
    val dayCount: Int get() = dates.size
}
