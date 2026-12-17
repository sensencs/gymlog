package com.example.gymlog.data

import com.example.gymlog.data.local.WorkoutSetEntity
import java.math.BigDecimal
import java.time.LocalDate

/** 把按组训练记录转换为 UTF-8 CSV 文本。 */
object CsvExporter {
    const val HEADER = "date,exercise,set_type,weight_kg,reps,done,rpe,note"

    fun build(sets: List<WorkoutSetEntity>): String = buildString {
        append(HEADER)
        sets
            .sortedWith(compareBy<WorkoutSetEntity> { it.date }.thenBy { it.id })
            .forEach { set ->
                append('\n')
                append(LocalDate.ofEpochDay(set.date).toString())
                append(',')
                append(escapeField(set.exerciseName))
                append(',')
                append(set.setType.csvValue)
                append(',')
                append(formatWeight(set.weightKg))
                append(',')
                append(set.reps)
                append(',')
                append(if (set.done) 1 else 0)
                append(',')
                append(set.rpe?.let { formatRpe(it) }.orEmpty())
                append(',')
                append(escapeField(set.note.orEmpty()))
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

    private fun formatRpe(rpe: Float): String {
        if (!rpe.isFinite()) return ""
        return BigDecimal.valueOf(rpe.toDouble()).stripTrailingZeros().toPlainString()
    }
}
