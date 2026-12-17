package com.example.gymlog.data.plan

import java.time.LocalDate

/**
 * 从 AI 的完整自然语言返回中提取“计划调整数据”。
 * 优先识别 fenced code block、Markdown 表格、CSV 段；找不到再用带标签/日期/周数的宽松行提取。
 * 不发起任何网络请求；只做本地解析。
 */
object AiPlanResponseExtractor {
    private val codeBlockRegex = Regex("```[^\\n]*\\n?([\\s\\S]*?)```")
    private val dateRegex = Regex("\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}")
    private val weekRegex = Regex(
        "(?:第\\s*)?(\\d{1,2})\\s*周(?![一二三四五六日天])|(?:week\\s*|[wW])\\s*(\\d{1,2})",
        RegexOption.IGNORE_CASE,
    )
    private val weekdayRegex = Regex(
        "(?:周|星期|礼拜)\\s*([一二三四五六日天])|\\b(Mon|Tue|Wed|Thu|Fri|Sat|Sun)[a-z]*\\b",
        RegexOption.IGNORE_CASE,
    )
    private val setsRepsRegex = Regex(
        "(\\d+)\\s*组\\s*[x×*]?\\s*(\\d+)(?:\\s*[-–—~]\\s*(\\d+))?\\s*次?|" +
            "(\\d+)\\s*[x×*]\\s*(\\d+)(?:\\s*[-–—~]\\s*(\\d+))?\\s*次?",
        RegexOption.IGNORE_CASE,
    )
    private val weightRegex = Regex(
        "(?:@|重量\\s*[:：]?\\s*)?((?:\\d+(?:\\.\\d+)?(?:\\s*[-–—~]\\s*\\d+(?:\\.\\d+)?)?)\\s*(?:kg|公斤))",
        RegexOption.IGNORE_CASE,
    )

    fun extract(text: String, rangeStart: LocalDate, rangeEnd: LocalDate): List<AiPlanDraft> {
        if (text.isBlank()) throw IllegalArgumentException("请先粘贴 AI 返回内容")
        val drafts = mutableListOf<AiPlanDraft>()
        val fencedBlocks = codeBlockRegex.findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotBlank() }
            .toList()
        for (block in fencedBlocks) {
            drafts += parseStructuredCandidate(block, rangeStart, rangeEnd)
        }
        val textWithoutFences = codeBlockRegex.replace(text, "\n")
        for (block in extractPipeTableBlocks(textWithoutFences)) {
            drafts += parseStructuredCandidate(block, rangeStart, rangeEnd)
        }
        for (block in extractCsvBlocks(textWithoutFences)) {
            drafts += parseStructuredCandidate(block, rangeStart, rangeEnd)
        }
        val structured = drafts.distinctBy(::draftKey)
        if (structured.isNotEmpty()) return structured

        // 宽松兜底：逐行从自然语言/带标签文本中提取。
        val loose = mutableListOf<AiPlanDraft>()
        for ((index, rawLine) in text.lines().withIndex()) {
            if (rawLine.trim().startsWith("```")) continue
            val draft = runCatching {
                parseLooseLine(cleanLooseLine(rawLine), index + 1, rangeStart, rangeEnd)
            }.getOrNull()
            if (draft != null) loose += draft
        }
        val distinctLoose = loose.distinctBy(::draftKey)
        if (distinctLoose.isNotEmpty()) return distinctLoose
        throw IllegalArgumentException(
            "AI 返回内容中没有识别到可同步的计划调整数据。请让 AI 附上 CSV/固定格式的“计划调整数据”" +
                "（日期或周数/星期、动作、组数×次数、目标重量、备注），或使用下方兜底粘贴入口。",
        )
    }

    private fun parseStructuredCandidate(
        raw: String,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
    ): List<AiPlanDraft> {
        val lines = cleanStructuredLines(raw)
        if (lines.isEmpty()) return emptyList()
        val candidate = lines.joinToString("\n")
        runCatching { AiPlanTextParser.parse(candidate, rangeStart, rangeEnd) }
            .onSuccess { return it }
        // 表头存在但个别行格式不完整：逐行保留可解析的行。
        val header = lines.firstOrNull { AiPlanHeader.detectDelimiter(it) != null }
            ?: return emptyList()
        val tolerant = mutableListOf<AiPlanDraft>()
        val headerIndex = lines.indexOf(header)
        for (index in headerIndex + 1 until lines.size) {
            val line = lines[index]
            if (line.isBlank() || AiPlanHeader.isSeparator(line)) continue
            runCatching { AiPlanTextParser.parse(header + "\n" + line, rangeStart, rangeEnd) }
                .onSuccess { tolerant += it }
        }
        return tolerant
    }

    private fun cleanStructuredLines(raw: String): List<String> {
        val result = mutableListOf<String>()
        for (rawLine in raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            var line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("```") || line.startsWith("#")) continue
            if (line.startsWith(">")) line = line.removePrefix(">").trim()
            line = line.replace("**", "").replace("`", "").trim()
            if (line.startsWith("|") && line.endsWith("|")) line = line.trim('|').trim()
            if (line.isEmpty() || AiPlanHeader.isSeparator(line)) continue
            result += line
        }
        return result
    }

    private fun extractPipeTableBlocks(text: String): List<String> {
        val blocks = mutableListOf<String>()
        val current = mutableListOf<String>()
        fun flush() {
            if (current.isNotEmpty()) {
                blocks += current.joinToString("\n")
                current.clear()
            }
        }
        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.contains("|") && line.isNotEmpty()) {
                current += line
            } else {
                flush()
            }
        }
        flush()
        return blocks.filter { block ->
            block.lines().any { AiPlanHeader.detectDelimiter(it) != null } &&
                block.lines().count { it.count { ch -> ch == '|' } >= 2 } >= 2
        }
    }

    private fun extractCsvBlocks(text: String): List<String> {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val blocks = mutableListOf<String>()
        var index = 0
        while (index < lines.size) {
            val line = lines[index].trim()
            val delimiter = AiPlanHeader.detectDelimiter(line)
            if (delimiter != null && delimiter != '|') {
                val block = mutableListOf(lines[index])
                var next = index + 1
                while (next < lines.size) {
                    val candidate = lines[next]
                    if (candidate.isBlank() || candidate.contains("```") || !candidate.contains(delimiter)) break
                    block += candidate
                    next++
                }
                if (block.size >= 2) blocks += block.joinToString("\n")
                index = next
            } else {
                index++
            }
        }
        return blocks
    }

    private fun cleanLooseLine(raw: String): String {
        var line = raw.trim()
        if (line.isEmpty() || line.startsWith("```") || line.startsWith("#")) return ""
        if (line.startsWith(">")) line = line.removePrefix(">").trim()
        line = line.replace("**", "").replace("`", "")
        line = line.replace(Regex("^(?:[-*•]|\\d+[.)、])\\s+"), "")
        line = line.replace(Regex("^(?:[-*•]|\\d+[.)、])(?=\\S)"), "")
        return line.trim()
    }

    private fun parseLooseLine(
        raw: String,
        lineNumber: Int,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
    ): AiPlanDraft? {
        if (raw.isBlank()) return null
        val labels = AiPlanTextParser.extractLabeledFields(raw)
        val labeledSchedule = !labels["date"].isNullOrBlank() ||
            !labels["week"].isNullOrBlank() || !labels["weekday"].isNullOrBlank()
        if (labeledSchedule && !labels["exercise"].isNullOrBlank()) {
            val labeled = runCatching {
                AiPlanTextParser.buildDraft(
                    rowNumber = lineNumber,
                    dateText = labels["date"].orEmpty(),
                    exerciseName = labels["exercise"].orEmpty(),
                    setsText = labels["sets"].orEmpty(),
                    repsText = labels["reps"].orEmpty(),
                    repsMaxText = labels["repsMax"].orEmpty(),
                    weightText = labels["weight"].orEmpty(),
                    targetText = labels["target"].orEmpty(),
                    notes = labels["notes"]?.takeIf { it.isNotBlank() },
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    weekText = labels["week"].orEmpty(),
                    weekdayText = labels["weekday"].orEmpty(),
                )
            }.getOrNull()
            if (labeled != null) return labeled
        }

        var remaining = raw
        var dateText = ""
        dateRegex.find(remaining)?.let { match ->
            dateText = match.value
            remaining = remaining.removeRange(match.range)
        }
        var weekdayText = ""
        weekdayRegex.find(remaining)?.let { match ->
            weekdayText = match.value
            remaining = remaining.removeRange(match.range)
        }
        var weekText = ""
        weekRegex.find(remaining)?.let { match ->
            weekText = match.groupValues[1].ifBlank { match.groupValues[2] }
            remaining = remaining.removeRange(match.range)
        }
        if (dateText.isEmpty() && weekText.isEmpty() && weekdayText.isEmpty()) return null

        val target = setsRepsRegex.find(remaining) ?: return null
        remaining = remaining.removeRange(target.range)
        val sets = (target.groupValues[1].ifBlank { target.groupValues[4] }).toIntOrNull() ?: return null
        val reps = (target.groupValues[2].ifBlank { target.groupValues[5] }).toIntOrNull() ?: return null
        val repsMax = target.groupValues[3].ifBlank { target.groupValues[6] }.toIntOrNull()
        val targetRaw = target.value.trim()

        var weightText = labels["weight"].orEmpty()
        if (weightText.isEmpty()) {
            weightRegex.find(remaining)?.let { match ->
                weightText = match.groupValues[1].trim()
                remaining = remaining.removeRange(match.range)
            }
        }
        val notesFromLabel = labels["notes"]?.takeIf { it.isNotBlank() }
        remaining = remaining
            .replace(Regex("^(?:动作名称|动作名|动作|exercise|action)\\s*[:：]\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("(?:备注|notes)\\s*[:：]\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
            .trim(',', '，', ';', '；', '|', ':', '：', '-', '—', '–', '*', '•')
            .trim()
        val tokens = remaining.split(Regex("[\\s,，;；|]+")).filter { it.isNotBlank() }
        val exercise = labels["exercise"]?.takeIf { it.isNotBlank() }?.trim()
            ?: tokens.firstOrNull()?.trim(',', '，', ';', '；', ':', '：', '-', '—')
            ?: return null
        if (exercise.isEmpty()) return null
        val notes = notesFromLabel ?: tokens.drop(1).joinToString(" ").trim().takeIf { it.isNotEmpty() }
        return runCatching {
            AiPlanTextParser.buildDraft(
                rowNumber = lineNumber,
                dateText = dateText,
                exerciseName = exercise,
                setsText = sets.toString(),
                repsText = reps.toString(),
                repsMaxText = repsMax?.toString().orEmpty(),
                weightText = weightText,
                targetText = "",
                notes = notes,
                rangeStart = rangeStart,
                rangeEnd = rangeEnd,
                weekText = weekText,
                weekdayText = weekdayText,
            ).copy(targetRaw = targetRaw)
        }.getOrNull()
    }

    private fun draftKey(draft: AiPlanDraft): String = listOf(
        draft.date,
        PlanTextParsing.normalizeName(draft.exerciseName),
        draft.targetSets,
        draft.targetReps,
        draft.targetRepsMax,
        draft.targetWeightKg,
        draft.targetWeightText,
        draft.targetRaw,
        draft.notes,
    ).joinToString("|")
}

/** 表头识别辅助，供提取器复用。 */
internal object AiPlanHeader {
    private val delimiters = listOf('\t', ',', ';', '|')

    fun detectDelimiter(line: String): Char? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null
        for (delimiter in delimiters) {
            if (delimiter !in trimmed) continue
            val cells = trimmed.trim('|').split(delimiter).map { it.trim() }
            if (cells.size < 2) continue
            val keys = cells.mapNotNull { AiPlanTextParser.canonicalHeader(it) }.toSet()
            val hasExercise = "exercise" in keys
            val hasSchedule = "date" in keys || "week" in keys || "weekday" in keys
            if (hasExercise && hasSchedule) return delimiter
        }
        return null
    }

    fun isSeparator(line: String): Boolean {
        val trimmed = line.trim().trim('|').trim()
        if (trimmed.isEmpty() || '-' !in trimmed) return false
        val cells = trimmed.split('|').map { it.trim() }
        return cells.all { cell ->
            cell.isNotEmpty() && tableSeparatorRegex.matches(cell)
        }
    }

    private val tableSeparatorRegex = Regex("^:?-{2,}:?$")
}
