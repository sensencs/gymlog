package com.example.gymlog.data.plan

import java.time.LocalDate

/**
 * 解析粘贴给 AI 的调整后计划，支持：
 * 1) CSV（带表头或默认列 date,exercise,sets,reps,weight,notes）；
 * 2) 管道/分号分隔的简单行：2026-12-18 | 杠铃卧推 | 4组x8次 | 60kg | 备注；
 * 3) 键值格式：日期：... | 动作：... | 组数：... | 次数：... | 重量：... | 备注：...
 * 解析失败/日期超范围抛出带行号的 IllegalArgumentException。
 */
object AiPlanTextParser {
    private const val LABEL_PATTERN =
        "日期|date|周数|week|星期|weekday|周几|动作名称|动作名|动作|exercise|action|" +
            "组数×次数|组数x次数|组数|sets|次数|reps|最大次数|reps_max|" +
            "目标重量|重量|weight|备注|执行要点|要点|notes|目标|target"
    private val labeledValueRegex =
        Regex("($LABEL_PATTERN)\\s*[:：]\\s*(.*?)(?=\\s*(?:[|;；]|(?:$LABEL_PATTERN)\\s*[:：])|$)", RegexOption.IGNORE_CASE)

    fun parse(text: String, rangeStart: LocalDate, rangeEnd: LocalDate): List<AiPlanDraft> {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) throw IllegalArgumentException("请粘贴 AI 建议或调整后的计划")
        return try {
            if (lines.any(::looksLikeKeyValueLine)) {
                parseKeyValueLines(lines, rangeStart, rangeEnd)
            } else {
                parseTable(text, rangeStart, rangeEnd)
            }
        } catch (error: IllegalArgumentException) {
            throw error
        } catch (error: Exception) {
            throw IllegalArgumentException("解析失败：${error.message ?: "文本格式无法识别"}", error)
        }
    }

    private fun looksLikeKeyValueLine(line: String): Boolean {
        val hasColon = ':' in line || '：' in line
        val lower = line.lowercase()
        return hasColon && (("日期" in line || "date" in lower || "周" in line || "week" in lower || "星期" in line) &&
            ("动作" in line || "exercise" in lower || "action" in lower))
    }

    /** 从 "日期：... | 动作：... | 组数：..." 这类带标签文本提取字段；供 AI 返回提取复用。 */
    internal fun extractLabeledFields(line: String): Map<String, String> {
        val values = linkedMapOf<String, String>()
        for (match in labeledValueRegex.findAll(line)) {
            val key = mapKey(normalizeHeader(match.groupValues[1])) ?: continue
            val value = match.groupValues[2].trim().trim(',', '，', ';', '；', '|').trim()
            if (value.isNotEmpty()) values[key] = value
        }
        return values
    }

    private fun parseKeyValueLines(
        lines: List<String>,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
    ): List<AiPlanDraft> {
        val drafts = mutableListOf<AiPlanDraft>()
        for ((index, line) in lines.withIndex()) {
            val values = extractLabeledFields(line)
            val hasSchedule = !values["date"].isNullOrBlank() ||
                !values["week"].isNullOrBlank() || !values["weekday"].isNullOrBlank()
            if (!hasSchedule || values["exercise"].isNullOrBlank()) {
                throw IllegalArgumentException("第 ${index + 1} 行需要包含日期（或周数/星期）和动作")
            }
            drafts += buildDraft(
                rowNumber = index + 1,
                dateText = values["date"].orEmpty(),
                exerciseName = values["exercise"].orEmpty(),
                setsText = values["sets"].orEmpty(),
                repsText = values["reps"].orEmpty(),
                repsMaxText = values["repsMax"].orEmpty(),
                weightText = values["weight"].orEmpty(),
                targetText = values["target"].orEmpty(),
                notes = values["notes"]?.takeIf { it.isNotBlank() },
                rangeStart = rangeStart,
                rangeEnd = rangeEnd,
                weekText = values["week"].orEmpty(),
                weekdayText = values["weekday"].orEmpty(),
            )
        }
        if (drafts.isEmpty()) throw IllegalArgumentException("没有解析到任何计划行")
        return drafts
    }

    private fun parseTable(
        text: String,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
    ): List<AiPlanDraft> {
        val sheet = CsvWorkbookReader.parseText(text)
        val rows = sheet.rows.filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) throw IllegalArgumentException("没有解析到任何计划行")
        val first = rows.first()
        val headerMap = first.mapIndexedNotNull { index, cell -> mapKey(normalizeHeader(cell))?.let { it to index } }.toMap()
        val hasHeader = "exercise" in headerMap &&
            ("date" in headerMap || "week" in headerMap || "weekday" in headerMap)
        val drafts = mutableListOf<AiPlanDraft>()
        val dataRows = if (hasHeader) rows.drop(1) else rows
        for ((index, row) in dataRows.withIndex()) {
            val lineNumber = if (hasHeader) index + 2 else index + 1
            fun cell(key: String): String =
                headerMap[key]?.let { row.getOrNull(it).orEmpty() }.orEmpty()
            if (hasHeader) {
                drafts += buildDraft(
                    rowNumber = lineNumber,
                    dateText = cell("date"),
                    exerciseName = cell("exercise"),
                    setsText = cell("sets"),
                    repsText = cell("reps"),
                    repsMaxText = cell("repsMax"),
                    weightText = cell("weight"),
                    targetText = cell("target"),
                    notes = cell("notes").takeIf { it.isNotBlank() },
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    weekText = cell("week"),
                    weekdayText = cell("weekday"),
                )
            } else {
                drafts += parseHeaderlessRow(row, lineNumber, rangeStart, rangeEnd)
            }
        }
        if (drafts.isEmpty()) throw IllegalArgumentException("没有解析到任何计划行")
        return drafts
    }

    private fun parseHeaderlessRow(
        row: List<String>,
        rowNumber: Int,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
    ): AiPlanDraft {
        if (row.size < 2) throw IllegalArgumentException("第 $rowNumber 行至少需要日期和动作两列")
        val dateText = row[0]
        val exercise = row[1]
        val rest = row.drop(2).map { it.trim() }
        if (rest.isEmpty()) {
            return buildDraft(rowNumber, dateText, exercise, "", "", "", "", "", null, rangeStart, rangeEnd)
        }
        // 默认 6 列：date,exercise,sets,reps,weight,notes（或 target 作为组合列）
        if (
            rest.size >= 4 &&
            rest[0].toIntOrNull() != null &&
            Regex("\\d+(?:\\s*[-–—~]\\s*\\d+)?").matches(rest[1].trim())
        ) {
            return buildDraft(
                rowNumber, dateText, exercise,
                setsText = rest[0], repsText = rest[1], repsMaxText = "",
                weightText = rest[2], targetText = "", notes = rest.getOrNull(3)?.takeIf { it.isNotBlank() },
                rangeStart = rangeStart, rangeEnd = rangeEnd,
            )
        }
        val targetText: String
        val weightText: String
        val notes: String?
        when {
            rest.size >= 3 -> {
                targetText = rest[0]
                weightText = if (looksLikeWeight(rest[1])) rest[1] else ""
                notes = if (looksLikeWeight(rest[1])) rest.getOrNull(2) else rest.drop(1).joinToString(" ")
            }
            rest.size == 2 -> {
                if (looksLikeWeight(rest[1])) {
                    targetText = rest[0]
                    weightText = rest[1]
                    notes = null
                } else {
                    targetText = rest[0]
                    weightText = rest[1].takeIf { it.isNotBlank() }.orEmpty()
                    notes = null
                }
            }
            else -> {
                if (looksLikeWeight(rest[0])) {
                    targetText = ""
                    weightText = rest[0]
                    notes = null
                } else {
                    targetText = rest[0]
                    weightText = ""
                    notes = null
                }
            }
        }
        return buildDraft(
            rowNumber, dateText, exercise,
            setsText = "", repsText = "", repsMaxText = "",
            weightText = weightText, targetText = targetText, notes = notes,
            rangeStart = rangeStart, rangeEnd = rangeEnd,
        )
    }

    internal fun buildDraft(
        rowNumber: Int,
        dateText: String,
        exerciseName: String,
        setsText: String,
        repsText: String,
        repsMaxText: String,
        weightText: String,
        targetText: String,
        notes: String?,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        weekText: String = "",
        weekdayText: String = "",
    ): AiPlanDraft {
        val date = resolveDraftDate(dateText, weekText, weekdayText, rangeStart, rangeEnd, rowNumber)
        val exercise = exerciseName.trim()
        if (exercise.isEmpty()) throw IllegalArgumentException("第 $rowNumber 行动作不能为空")

        val parsedTarget = if (targetText.isNotBlank() && setsText.isBlank() && repsText.isBlank()) {
            parseSetsReps(targetText)
        } else {
            null
        }
        val sets = parsePositiveInt(setsText, rowNumber, "组数")
            ?: parsedTarget?.first?.takeIf { it > 0 }
        val repsPair = parseReps(repsText, rowNumber, "次数")
        val reps = repsPair?.first ?: parsedTarget?.second?.takeIf { it > 0 }
        val repsMax = parsePositiveInt(repsMaxText, rowNumber, "最大次数")
            ?: repsPair?.second
            ?: parsedTarget?.third
        val rawWeight = weightText.trim()
        val weightKg = parseWeightKg(rawWeight)
        val targetRaw = when {
            targetText.isNotBlank() -> targetText.trim()
            sets != null && reps != null -> "$sets 组 × $reps${if (repsMax != null) "–$repsMax" else ""} 次"
            sets != null -> "$sets 组"
            reps != null -> "$reps${if (repsMax != null) "–$repsMax" else ""} 次"
            else -> null
        }
        return AiPlanDraft(
            date = date,
            exerciseName = exercise,
            targetSets = sets,
            targetReps = reps,
            targetRepsMax = repsMax,
            targetWeightKg = weightKg,
            targetWeightText = rawWeight.takeIf { it.isNotEmpty() },
            targetRaw = targetRaw,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    private fun resolveDraftDate(
        dateText: String,
        weekText: String,
        weekdayText: String,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        rowNumber: Int,
    ): LocalDate {
        val parsed = PlanTextParsing.parseDate(dateText)
        if (parsed != null) {
            if (parsed.isBefore(rangeStart) || parsed.isAfter(rangeEnd)) {
                throw IllegalArgumentException("第 $rowNumber 行日期 $parsed 不在所选日期范围内")
            }
            return parsed
        }
        val week = parseWeekNumber(weekText, rowNumber)
        val weekday = parseWeekday(weekdayText, rowNumber)
        if (week == null && weekday == null) {
            throw IllegalArgumentException("第 $rowNumber 行日期无效：$dateText（应为 yyyy-MM-dd，或提供周数/星期）")
        }
        // week 1 = 分析范围开始日期起的第 1 个 7 天；weekday 1=周一…7=周日。
        val date = when {
            week != null && weekday != null ->
                rangeStart.plusDays((week - 1) * 7L + (weekday - 1))
            weekday != null ->
                rangeStart.plusDays(((weekday - rangeStart.dayOfWeek.value + 7) % 7).toLong())
            else -> rangeStart.plusDays((week!! - 1) * 7L)
        }
        if (date.isBefore(rangeStart) || date.isAfter(rangeEnd)) {
            throw IllegalArgumentException("第 $rowNumber 行按周数/星期换算的日期 $date 不在所选日期范围内")
        }
        return date
    }

    private fun parseWeekNumber(raw: String, rowNumber: Int): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val value = Regex("\\d+").find(text)?.value?.toIntOrNull()
            ?: throw IllegalArgumentException("第 $rowNumber 行周数无效：$raw")
        if (value <= 0) throw IllegalArgumentException("第 $rowNumber 行周数必须大于 0")
        return value
    }

    private fun parseWeekday(raw: String, rowNumber: Int): Int? {
        val text = raw.trim().lowercase()
        if (text.isEmpty()) return null
        text.toIntOrNull()?.let { value ->
            if (value in 1..7) return value
            throw IllegalArgumentException("第 $rowNumber 行星期无效：$raw")
        }
        val normalized = text.removePrefix("星期").removePrefix("礼拜").removePrefix("周").trim()
        return when {
            normalized.startsWith("一") || normalized.startsWith("mon") -> 1
            normalized.startsWith("二") || normalized.startsWith("tue") -> 2
            normalized.startsWith("三") || normalized.startsWith("wed") -> 3
            normalized.startsWith("四") || normalized.startsWith("thu") -> 4
            normalized.startsWith("五") || normalized.startsWith("fri") -> 5
            normalized.startsWith("六") || normalized.startsWith("sat") -> 6
            normalized.startsWith("日") || normalized.startsWith("天") || normalized.startsWith("sun") -> 7
            else -> throw IllegalArgumentException("第 $rowNumber 行星期无效：$raw")
        }
    }

    private fun parseSetsReps(text: String): Triple<Int?, Int?, Int?> {
        val match = Regex("(\\d+)\\s*(?:组)?\\s*[x×*]\\s*(\\d+)(?:\\s*[-–—~]\\s*(\\d+))?")
            .find(text)
        if (match != null) {
            return Triple(
                match.groupValues[1].toIntOrNull(),
                match.groupValues[2].toIntOrNull(),
                match.groupValues[3].toIntOrNull(),
            )
        }
        val chinese = Regex("(\\d+)\\s*组\\s*(\\d+)\\s*次").find(text)
        if (chinese != null) {
            return Triple(chinese.groupValues[1].toIntOrNull(), chinese.groupValues[2].toIntOrNull(), null)
        }
        return Triple(null, null, null)
    }

    private fun parsePositiveInt(raw: String, rowNumber: Int, field: String): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val value = text.toIntOrNull() ?: throw IllegalArgumentException("第 $rowNumber 行$field 必须是整数：$raw")
        if (value <= 0) throw IllegalArgumentException("第 $rowNumber 行$field 必须大于 0")
        return value
    }

    private fun parseReps(raw: String, rowNumber: Int, field: String): Pair<Int, Int?>? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        text.toIntOrNull()?.let { value ->
            if (value <= 0) throw IllegalArgumentException("第 $rowNumber 行$field 必须大于 0")
            return value to null
        }
        val range = Regex("(\\d+)\\s*[-–—~]\\s*(\\d+)").find(text)
            ?: throw IllegalArgumentException("第 $rowNumber 行$field 必须是整数或范围：$raw")
        val min = range.groupValues[1].toIntOrNull() ?: 0
        val max = range.groupValues[2].toIntOrNull() ?: 0
        if (min <= 0 || max < min) throw IllegalArgumentException("第 $rowNumber 行$field 范围无效：$raw")
        return min to max
    }

    private fun parseWeightKg(raw: String): Double? {
        if (raw.isEmpty()) return null
        val normalized = raw.lowercase().replace(',', '.')
        val range = Regex("(\\d+(?:\\.\\d+)?)\\s*[-–—~]\\s*(\\d+(?:\\.\\d+)?)").find(normalized)
        if (range != null) {
            val a = range.groupValues[1].toDoubleOrNull()
            val b = range.groupValues[2].toDoubleOrNull()
            if (a != null && b != null) return (a + b) / 2.0
        }
        return Regex("\\d+(?:\\.\\d+)?").find(normalized)?.value?.toDoubleOrNull()
    }

    private fun looksLikeWeight(raw: String): Boolean {
        val lower = raw.lowercase()
        return lower.contains("kg") || lower.contains("公斤") || lower.toDoubleOrNull() != null ||
            Regex("^\\d+(?:\\.\\d+)?\\s*(?:kg|公斤)?$").matches(lower)
    }

    private fun normalizeHeader(raw: String): String =
        raw.trim().lowercase().replace(Regex("[\\s_\\-（）()：:]"), "")

    internal fun canonicalHeader(raw: String): String? = mapKey(normalizeHeader(raw))

    private fun mapKey(key: String): String? = when (key) {
        "date", "日期", "训练日期", "day" -> "date"
        "week", "周数", "周" -> "week"
        "weekday", "星期", "周几", "周天", "星期几" -> "weekday"
        "exercise", "exercisename", "action", "name", "动作", "动作名", "动作名称", "训练动作" -> "exercise"
        "sets", "set", "targetsets", "组数", "组" -> "sets"
        "reps", "rep", "targetreps", "次数" -> "reps"
        "repsmax", "targetrepsmax", "最大次数" -> "repsMax"
        "weight", "weightkg", "targetweight", "targetweightkg", "重量", "重量kg", "目标重量" -> "weight"
        "target", "targetraw", "目标", "目标次数", "组数×次数", "组数x次数", "组数*次数",
        "组数次数", "setsxreps", "sets×reps", "setsreps", "组x次" -> "target"
        "notes", "note", "备注", "说明", "执行要点", "要点" -> "notes"
        else -> null
    }
}
