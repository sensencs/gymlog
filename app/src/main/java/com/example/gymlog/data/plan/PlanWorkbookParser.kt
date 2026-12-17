package com.example.gymlog.data.plan

import java.util.Locale

/**
 * 把任意 xlsx/csv 工作表转换成统一的计划模板：
 * - 明细表：识别日期/星期、周数、动作、组×次、重量、执行要点
 * - 进阶表：识别周数以及各动作的重量/组次，用于替换 “按主计划” 这类占位目标
 * - 总览表：识别每天训练重点/备注
 * - 其余表：作为计划规则/备注保存
 */
object PlanWorkbookParser {
    private data class DetailMapping(
        val headerRow: Int,
        val dateColumn: Int? = null,
        val weekdayColumn: Int? = null,
        val weekColumn: Int? = null,
        val exerciseColumn: Int? = null,
        val targetColumn: Int? = null,
        val setsColumn: Int? = null,
        val repsColumn: Int? = null,
        val weightColumn: Int? = null,
        val notesColumn: Int? = null,
    )

    private data class OverviewMapping(
        val headerRow: Int,
        val weekdayColumn: Int? = null,
        val focusColumn: Int? = null,
        val notesColumn: Int? = null,
    )

    private data class ProgressionColumn(
        val name: String,
        val weightColumn: Int,
        val targetColumn: Int? = null,
    )

    private data class ProgressionSheet(
        val headerRow: Int,
        val weekColumn: Int,
        val columns: List<ProgressionColumn>,
    )

    fun parse(workbook: ParsedWorkbook): PlanTemplate {
        val entries = mutableListOf<PlanEntryDraft>()
        val focusByWeekday = linkedMapOf<Int, DayFocus>()
        val progression = linkedMapOf<String, MutableMap<Int, ProgressionTarget>>()
        val notes = mutableListOf<String>()
        var detectedHeaders: List<String> = emptyList()
        var sampleRows: List<List<String>> = emptyList()
        var totalWeeks: Int? = null
        var sawDetailTable = false
        var itemOrder = 0

        for (sheet in workbook.sheets) {
            val progressionSheet = detectProgression(sheet)
            if (progressionSheet != null) {
                val parsed = parseProgression(sheet, progressionSheet)
                if (parsed.isNotEmpty()) {
                    parsed.forEach { (key, byWeek) ->
                        progression.getOrPut(key) { linkedMapOf() }.putAll(byWeek)
                        val maxWeek = byWeek.keys.maxOrNull()
                        if (maxWeek != null) totalWeeks = maxOf(totalWeeks ?: 0, maxWeek)
                    }
                    addPreambleNotes(sheet, progressionSheet.headerRow, notes)
                    continue
                }
            }

            val detail = detectDetail(sheet)
            if (detail != null) {
                sawDetailTable = true
                val header = sheet.rows[detail.headerRow]
                if (detectedHeaders.isEmpty()) {
                    detectedHeaders = header.mapIndexedNotNull { index, value ->
                        value.trim().takeIf { it.isNotEmpty() }
                    }
                }
                val parsedEntries = parseDetailRows(sheet, detail)
                if (sampleRows.isEmpty()) {
                    val start = detail.headerRow + 1
                    sampleRows = sheet.rows.drop(start)
                        .asSequence()
                        .filter { row -> row.any { it.isNotBlank() } }
                        .take(4)
                        .map { row -> row.map { it.trim() }.filter { it.isNotEmpty() } }
                        .toList()
                }
                parsedEntries.forEach { draft ->
                    entries.add(draft.copy(orderIndex = itemOrder))
                    itemOrder += 1
                    val week = draft.weekNumber
                    if (week != null) totalWeeks = maxOf(totalWeeks ?: 0, week)
                }
                continue
            }

            val overview = detectOverview(sheet)
            if (overview != null) {
                parseOverview(sheet, overview, focusByWeekday)
                addPreambleNotes(sheet, overview.headerRow, notes)
                continue
            }

            // 说明/规则类工作表：按行拼成可阅读的计划备注。
            sheet.rows.drop(1).forEach { row ->
                val cells = row.map { it.trim() }.filter { it.isNotEmpty() }
                if (cells.isNotEmpty()) notes.add(cells.joinToString(" | "))
            }
        }

        if (entries.isEmpty()) {
            if (sawDetailTable) {
                error("识别到表头，但没有读到可排期的训练行。请检查动作、星期/日期列是否有内容。")
            }
            error(
                "没有识别到训练动作表头。请确认文件中至少包含" +
                    "「动作/训练动作」以及「星期」或「日期」列（可同时包含周数、组数×次数、重量、执行要点）。",
            )
        }

        val titleCandidate = workbook.sheets.asSequence()
            .flatMap { it.rows.take(2).asSequence() }
            .mapNotNull { row ->
                val nonBlank = row.filter { it.isNotBlank() }
                nonBlank.singleOrNull()?.trim()
            }
            .firstOrNull { candidate ->
                candidate.length in 2..100 &&
                    PlanTextParsing.parseWeekday(candidate) == null &&
                    PlanTextParsing.parseDate(candidate) == null &&
                    !candidate.contains("动作") && !candidate.contains("组数")
            }
        val baseName = workbook.fileName.substringBeforeLast('.').ifBlank { "训练计划" }
        return PlanTemplate(
            planName = titleCandidate ?: baseName,
            sourceFileName = workbook.fileName,
            entries = entries,
            dayFocusByWeekday = focusByWeekday,
            progression = progression,
            rulesText = notes.filter { it.isNotBlank() }.distinct().joinToString("\n").takeIf { it.isNotBlank() },
            totalWeeks = totalWeeks,
            detectedHeaders = detectedHeaders,
            sampleRows = sampleRows,
        )
    }

    private fun cell(row: List<String>, column: Int?): String =
        if (column == null || column !in row.indices) "" else row[column].trim()

    private fun normalizeHeader(raw: String): String =
        raw.trim().lowercase(Locale.ROOT)
            .replace(" ", "")
            .replace("\t", "")
            .replace("\n", "")
            .replace("（", "(")
            .replace("）", ")")

    private fun isDateHeader(header: String): Boolean =
        header.contains("日期") || header.contains("date") || header == "训练日"

    private fun isWeekdayHeader(header: String): Boolean =
        header.contains("星期") || header.contains("周几") || header.contains("礼拜") ||
            header.contains("weekday") || header == "day"

    private fun isWeekHeader(header: String): Boolean =
        header.contains("周数") || header.contains("周次") || header.contains("第几周") ||
            header.contains("week") || header == "周"

    private fun isExerciseHeader(header: String): Boolean =
        header.contains("动作") || header.contains("exercise") || header.contains("训练项目") ||
            header.contains("动作名称") || header.contains("运动项目") || header.contains("movement")

    private fun isSetRepsHeader(header: String): Boolean {
        if (header.contains("组数") && (header.contains("次") || header.contains("×") || header.contains("x"))) return true
        if (header.contains("组×") || header.contains("组x") || header.contains("组次") || header.contains("组/次")) return true
        if (header.contains("sets") && (header.contains("rep") || header.contains("×") || header.contains("x"))) return true
        return header.contains("组数×次数") || header.contains("组数x次数") || header.contains("组数/次数")
    }

    private fun isSetsOnlyHeader(header: String): Boolean =
        !isSetRepsHeader(header) &&
            (header.contains("组数") || header == "组" || header == "sets" || header == "set")

    private fun isRepsOnlyHeader(header: String): Boolean =
        !isSetRepsHeader(header) &&
            (header.contains("次数") || header.contains("reps") || header == "rep" || header.contains("每组次数"))

    private fun isWeightHeader(header: String): Boolean =
        header.contains("重量") || header.contains("负荷") || header.contains("weight") ||
            header.contains("load") || header.contains("阻力")

    private fun isNotesHeader(header: String): Boolean =
        header.contains("要点") || header.contains("备注") || header.contains("说明") ||
            header.contains("注意") || header.contains("提示") || header.contains("要求") ||
            header.contains("notes") || header.contains("note")

    private fun isFocusHeader(header: String): Boolean =
        header.contains("训练重点") || header.contains("重点") || header.contains("focus") ||
            header.contains("主题")

    private fun isTargetHeader(header: String): Boolean =
        isSetRepsHeader(header) || header.contains("次数") || header.contains("组数") ||
            header.contains("组×") || header.contains("组x")

    private fun detectDetail(sheet: WorkbookSheet): DetailMapping? {
        var best: DetailMapping? = null
        var bestScore = 0
        val limit = minOf(sheet.rows.size, 50)
        for (rowIndex in 0 until limit) {
            val row = sheet.rows[rowIndex]
            if (row.count { it.isNotBlank() } < 2) continue
            var date: Int? = null
            var weekday: Int? = null
            var week: Int? = null
            var exercise: Int? = null
            var target: Int? = null
            var sets: Int? = null
            var reps: Int? = null
            var weight: Int? = null
            var notes: Int? = null
            row.forEachIndexed { column, raw ->
                val header = normalizeHeader(raw)
                if (header.isEmpty()) return@forEachIndexed
                when {
                    isExerciseHeader(header) && exercise == null -> exercise = column
                    isSetRepsHeader(header) && target == null -> target = column
                    isWeightHeader(header) && weight == null -> weight = column
                    isNotesHeader(header) && notes == null -> notes = column
                    isDateHeader(header) && date == null -> date = column
                    isWeekdayHeader(header) && weekday == null -> weekday = column
                    isWeekHeader(header) && week == null -> week = column
                    isSetsOnlyHeader(header) && sets == null -> sets = column
                    isRepsOnlyHeader(header) && reps == null -> reps = column
                }
            }
            if (exercise == null || (date == null && weekday == null)) continue
            var score = 6
            if (date != null) score += 3
            if (weekday != null) score += 3
            if (week != null) score += 2
            if (target != null) score += 3
            if (sets != null) score += 2
            if (reps != null) score += 2
            if (weight != null) score += 2
            if (notes != null) score += 1
            if (score > bestScore) {
                bestScore = score
                best = DetailMapping(
                    headerRow = rowIndex,
                    dateColumn = date,
                    weekdayColumn = weekday,
                    weekColumn = week,
                    exerciseColumn = exercise,
                    targetColumn = target,
                    setsColumn = sets,
                    repsColumn = reps,
                    weightColumn = weight,
                    notesColumn = notes,
                )
            }
        }
        return best
    }

    private fun parseDetailRows(sheet: WorkbookSheet, mapping: DetailMapping): List<PlanEntryDraft> {
        val result = mutableListOf<PlanEntryDraft>()
        for (rowIndex in mapping.headerRow + 1 until sheet.rows.size) {
            val row = sheet.rows[rowIndex]
            if (row.all { it.isBlank() }) continue
            val exercise = cell(row, mapping.exerciseColumn)
            if (exercise.isEmpty()) continue
            val date = PlanTextParsing.parseDate(cell(row, mapping.dateColumn))
            val weekday = PlanTextParsing.parseWeekday(cell(row, mapping.weekdayColumn))
                ?: date?.dayOfWeek?.value
            if (date == null && weekday == null) continue
            val week = PlanTextParsing.parseWeekNumber(cell(row, mapping.weekColumn))
            val rawTarget = targetText(row, mapping)
            val parsedTarget = PlanTextParsing.parseTarget(rawTarget)
            val weightRaw = cell(row, mapping.weightColumn)
            val notes = cell(row, mapping.notesColumn).takeIf { it.isNotEmpty() }
            result.add(
                PlanEntryDraft(
                    date = date,
                    weekNumber = week,
                    weekday = weekday,
                    exerciseName = exercise,
                    targetSets = parsedTarget.sets,
                    targetReps = parsedTarget.reps,
                    targetRepsMax = parsedTarget.repsMax,
                    targetDurationSeconds = parsedTarget.durationSeconds,
                    targetDistanceMeters = parsedTarget.distanceMeters,
                    targetRaw = rawTarget.takeIf { it.isNotEmpty() },
                    targetWeightText = weightRaw.takeIf { it.isNotEmpty() },
                    targetWeightKg = PlanTextParsing.parseSingleWeight(weightRaw),
                    notes = notes,
                ),
            )
        }
        return result
    }

    private fun targetText(row: List<String>, mapping: DetailMapping): String {
        val combined = cell(row, mapping.targetColumn)
        if (combined.isNotEmpty()) return combined
        val sets = cell(row, mapping.setsColumn)
        val reps = cell(row, mapping.repsColumn)
        return when {
            sets.isNotEmpty() && reps.isNotEmpty() -> "${sets}×${reps}"
            sets.isNotEmpty() -> "${sets}组"
            reps.isNotEmpty() -> reps
            else -> ""
        }
    }

    private fun addPreambleNotes(sheet: WorkbookSheet, headerRow: Int, notes: MutableList<String>) {
        if (headerRow <= 1) return
        for (index in 1 until headerRow) {
            val cells = sheet.rows[index].map { it.trim() }.filter { it.isNotEmpty() }
            if (cells.isNotEmpty()) notes.add(cells.joinToString(" | "))
        }
    }

    private fun detectOverview(sheet: WorkbookSheet): OverviewMapping? {
        var best: OverviewMapping? = null
        var bestScore = 0
        val limit = minOf(sheet.rows.size, 40)
        for (rowIndex in 0 until limit) {
            val row = sheet.rows[rowIndex]
            if (row.count { it.isNotBlank() } < 2) continue
            var weekday: Int? = null
            var focus: Int? = null
            var notes: Int? = null
            row.forEachIndexed { column, raw ->
                val header = normalizeHeader(raw)
                if (header.isEmpty()) return@forEachIndexed
                when {
                    isWeekdayHeader(header) && weekday == null -> weekday = column
                    isFocusHeader(header) && focus == null -> focus = column
                    isNotesHeader(header) && notes == null -> notes = column
                }
            }
            if (weekday == null || (focus == null && notes == null)) continue
            // 明细表也有星期列；如果同时有动作表头，应交给 detectDetail。
            if (isExerciseHeader(normalizeHeader(row[0])) || row.any { isExerciseHeader(normalizeHeader(it)) }) continue
            val score = 4 + (if (focus != null) 3 else 0) + (if (notes != null) 1 else 0)
            if (score > bestScore) {
                bestScore = score
                best = OverviewMapping(rowIndex, weekday, focus, notes)
            }
        }
        return best
    }

    private fun parseOverview(
        sheet: WorkbookSheet,
        mapping: OverviewMapping,
        focusByWeekday: MutableMap<Int, DayFocus>,
    ) {
        for (rowIndex in mapping.headerRow + 1 until sheet.rows.size) {
            val row = sheet.rows[rowIndex]
            val weekday = PlanTextParsing.parseWeekday(cell(row, mapping.weekdayColumn)) ?: continue
            val focus = cell(row, mapping.focusColumn)
            val note = cell(row, mapping.notesColumn).takeIf { it.isNotEmpty() }
            if (focus.isNotEmpty()) {
                focusByWeekday[weekday] = DayFocus(focus = focus, note = note)
            }
        }
    }

    private fun detectProgression(sheet: WorkbookSheet): ProgressionSheet? {
        val limit = minOf(sheet.rows.size, 30)
        for (rowIndex in 0 until limit) {
            val row = sheet.rows[rowIndex]
            val weekColumn = row.indexOfFirst { isWeekHeader(normalizeHeader(it)) }
            if (weekColumn < 0) continue
            val columns = mutableListOf<ProgressionColumn>()
            var column = 0
            while (column < row.size) {
                if (column == weekColumn || row[column].isBlank()) {
                    column += 1
                    continue
                }
                val header = normalizeHeader(row[column])
                if (
                    isTargetHeader(header) ||
                    isWeekdayHeader(header) ||
                    isDateHeader(header) ||
                    isExerciseHeader(header) ||
                    isWeightHeader(header) ||
                    isNotesHeader(header) ||
                    isWeekHeader(header)
                ) {
                    column += 1
                    continue
                }
                var targetColumn: Int? = null
                if (column + 1 < row.size) {
                    val nextHeader = normalizeHeader(row[column + 1])
                    if (nextHeader.isNotEmpty() && isTargetHeader(nextHeader)) {
                        targetColumn = column + 1
                    }
                }
                columns.add(ProgressionColumn(row[column].trim(), column, targetColumn))
                column = if (targetColumn != null) targetColumn + 1 else column + 1
            }
            if (columns.isEmpty()) continue
            val hasWeekData = sheet.rows.drop(rowIndex + 1).any { row ->
                PlanTextParsing.parseWeekNumber(cell(row, weekColumn)) != null
            }
            if (!hasWeekData) continue
            return ProgressionSheet(headerRow = rowIndex, weekColumn = weekColumn, columns = columns)
        }
        return null
    }

    private fun parseProgression(
        sheet: WorkbookSheet,
        progression: ProgressionSheet,
    ): Map<String, Map<Int, ProgressionTarget>> {
        val result = linkedMapOf<String, MutableMap<Int, ProgressionTarget>>()
        for (rowIndex in progression.headerRow + 1 until sheet.rows.size) {
            val row = sheet.rows[rowIndex]
            if (row.all { it.isBlank() }) continue
            val week = PlanTextParsing.parseWeekNumber(cell(row, progression.weekColumn)) ?: continue
            for (column in progression.columns) {
                val key = PlanTextParsing.normalizeName(PlanTextParsing.baseExerciseName(column.name))
                if (key.isEmpty()) continue
                val rawWeight = cell(row, column.weightColumn)
                val rawTarget = cell(row, column.targetColumn)
                if (rawWeight.isEmpty() && rawTarget.isEmpty()) continue
                val numericWeight = PlanTextParsing.parseSingleWeight(rawWeight)
                val weightText = when {
                    rawWeight.isEmpty() -> null
                    numericWeight != null && Regex("kg|公斤|千克", RegexOption.IGNORE_CASE).containsMatchIn(rawWeight) ->
                        rawWeight
                    numericWeight != null -> PlanTextParsing.formatWeight(numericWeight) + "kg"
                    else -> rawWeight
                }
                result.getOrPut(key) { linkedMapOf() }[week] = ProgressionTarget(
                    weightKg = numericWeight,
                    weightText = weightText,
                    targetRaw = rawTarget.takeIf { it.isNotEmpty() },
                    parsed = PlanTextParsing.parseTarget(rawTarget),
                )
            }
        }
        return result
    }
}
