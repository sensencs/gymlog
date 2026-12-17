package com.example.gymlog.data

import com.example.gymlog.data.local.WorkoutEntity
import java.math.BigDecimal
import java.time.LocalDate

/** 把训练记录转换为 UTF-8 CSV 文本。 */
object CsvExporter {
    const val HEADER = "date,exercise,sets,weight_kg,reps,note"

    fun build(records: List<WorkoutEntity>): String = buildString {
        append(HEADER)
        records
            .sortedWith(compareBy<WorkoutEntity> { it.dateEpochDay }.thenBy { it.id })
            .forEach { record ->
                append('\n')
                append(LocalDate.ofEpochDay(record.dateEpochDay).toString())
                append(',')
                append(escapeField(record.exerciseName))
                append(',')
                append(record.sets)
                append(',')
                append(formatWeight(record.weightKg))
                append(',')
                append(record.reps)
                append(',')
                append(escapeField(record.note.orEmpty()))
            }
    }

    /**
     * RFC 4180 风格转义：字段含逗号、双引号、换行或回车时用双引号包裹，
     * 字段内部的双引号写成两个双引号。
     */
    fun escapeField(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuoting) return value
        return buildString(value.length + 4) {
            append('"')
            value.forEach { character ->
                if (character == '"') append('"')
                append(character)
            }
            append('"')
        }
    }

    private fun formatWeight(weightKg: Double): String {
        if (!weightKg.isFinite()) return ""
        // 不用本地化数字格式：始终用小数点，并去掉 80.0 这类多余的尾零。
        return BigDecimal.valueOf(weightKg).stripTrailingZeros().toPlainString()
    }
}
