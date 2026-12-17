package com.example.gymlog.data

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.plan.PlanTextParsing
import java.time.LocalDate

enum class HistoryImportMode {
    APPEND,
    OVERWRITE,
}

data class HistoryRecordDraft(
    val date: LocalDate,
    val exerciseName: String,
    val setType: SetType,
    val weightKg: Double,
    val reps: Int,
    val done: Boolean,
    val rpe: Float?,
    val note: String?,
)

data class ParsedHistoryCsv(
    val fileName: String,
    val records: List<HistoryRecordDraft>,
) {
    val dateRange: Pair<LocalDate, LocalDate>?
        get() {
            if (records.isEmpty()) return null
            val dates = records.map { it.date }
            return dates.minOrNull()!! to dates.maxOrNull()!!
        }
}

data class HistoryImportSummary(
    val importedCount: Int,
    val skippedDuplicateCount: Int,
    val totalAfter: Int,
    val mode: HistoryImportMode,
)

/** 解析 App 导出的历史训练记录 CSV；表头固定，校验列缺失/格式错误。 */
object HistoryCsvParser {
    val REQUIRED_HEADERS = listOf(
        "date", "exercise", "set_type", "weight_kg", "reps", "done", "rpe", "note",
    )

    fun parseRows(rows: List<List<String>>, fileName: String): ParsedHistoryCsv {
        try {
            return parseRowsUnchecked(rows, fileName)
        } catch (error: IllegalStateException) {
            throw IllegalArgumentException(error.message ?: "CSV 文件格式不正确", error)
        }
    }

    private fun parseRowsUnchecked(rows: List<List<String>>, fileName: String): ParsedHistoryCsv {
        val headerIndex = rows.indexOfFirst { row -> row.any { it.isNotBlank() } }
        if (headerIndex < 0) error("CSV 文件为空，没有找到表头")
        val headerRow = rows[headerIndex]
        val normalized = headerRow.map { it.trim().removePrefix("\uFEFF").lowercase() }
        val missing = REQUIRED_HEADERS.filter { it !in normalized }
        if (missing.isNotEmpty()) {
            error(
                "CSV 缺少必需列：${missing.joinToString(", ")}。\n" +
                    "要求的表头：${REQUIRED_HEADERS.joinToString(",")}",
            )
        }
        val indexes = REQUIRED_HEADERS.associateWith { normalized.indexOf(it) }
        val records = mutableListOf<HistoryRecordDraft>()
        for (rowIndex in headerIndex + 1 until rows.size) {
            val row = rows[rowIndex]
            if (row.all { it.isBlank() }) continue
            val rowNumber = rowIndex + 1
            fun cell(name: String): String =
                row.getOrNull(indexes.getValue(name)).orEmpty().trim()

            val dateText = cell("date")
            val date = PlanTextParsing.parseDate(dateText)
                ?: error("第 $rowNumber 行 date 无效：'$dateText'，应为 yyyy-MM-dd")
            val exerciseName = cell("exercise")
            if (exerciseName.isEmpty()) error("第 $rowNumber 行 exercise 为空")
            val setTypeText = cell("set_type").lowercase()
            val setType = when (setTypeText) {
                "default" -> SetType.DEFAULT
                "warmup" -> SetType.WARMUP
                "drop" -> SetType.DROP
                else -> error("第 $rowNumber 行 set_type 无效：'$setTypeText'，应为 default / warmup / drop")
            }
            val weightText = cell("weight_kg")
            val weightKg = weightText.toDoubleOrNull()
            if (weightKg == null || !weightKg.isFinite() || weightKg < 0.0) {
                error("第 $rowNumber 行 weight_kg 无效：'$weightText'，应为不小于 0 的数字")
            }
            val repsText = cell("reps")
            val reps = repsText.toIntOrNull()
            if (reps == null || reps < 0) {
                error("第 $rowNumber 行 reps 无效：'$repsText'，应为不小于 0 的整数")
            }
            val doneText = cell("done").lowercase()
            val done = when (doneText) {
                "1", "true" -> true
                "0", "false" -> false
                else -> error("第 $rowNumber 行 done 无效：'$doneText'，应为 1 或 0")
            }
            val rpeText = cell("rpe")
            val rpe: Float? = if (rpeText.isEmpty()) {
                null
            } else {
                val parsed = rpeText.toFloatOrNull()
                if (parsed == null || !parsed.isFinite() || parsed < 0f || parsed > 10f) {
                    error("第 $rowNumber 行 rpe 无效：'$rpeText'，应为 0-10 或留空")
                }
                parsed
            }
            val rawNote = row.getOrNull(indexes.getValue("note")).orEmpty()
            val note = rawNote.takeIf { it.isNotBlank() }
            records.add(
                HistoryRecordDraft(
                    date = date,
                    exerciseName = exerciseName,
                    setType = setType,
                    weightKg = weightKg,
                    reps = reps,
                    done = done,
                    rpe = rpe,
                    note = note,
                ),
            )
        }
        if (records.isEmpty()) error("CSV 文件中没有可导入的训练记录行")
        return ParsedHistoryCsv(fileName = fileName, records = records)
    }
}
