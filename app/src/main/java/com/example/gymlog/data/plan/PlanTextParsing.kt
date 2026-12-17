package com.example.gymlog.data.plan

import java.math.BigDecimal
import java.time.DateTimeException
import java.time.LocalDate

object PlanTextParsing {
    fun normalizeName(name: String): String =
        name.trim().lowercase().replace(Regex("\\s+"), "")

    fun baseExerciseName(name: String): String =
        name.replace(Regex("[（(][^）)]*[）)]"), "").trim()

    fun parseWeekday(text: String?): Int? {
        val raw = text?.trim()?.lowercase()?.replace(Regex("\\s+"), "").orEmpty()
        if (raw.isEmpty()) return null
        val chinese = Regex("^(?:星期|周|礼拜)([一二三四五六日天])$").matchEntire(raw)
        if (chinese != null) {
            return when (chinese.groupValues[1]) {
                "一" -> 1
                "二" -> 2
                "三" -> 3
                "四" -> 4
                "五" -> 5
                "六" -> 6
                "日", "天" -> 7
                else -> null
            }
        }
        return when (raw) {
            "monday", "mon" -> 1
            "tuesday", "tue", "tues" -> 2
            "wednesday", "wed" -> 3
            "thursday", "thu", "thur", "thurs" -> 4
            "friday", "fri" -> 5
            "saturday", "sat" -> 6
            "sunday", "sun" -> 7
            else -> null
        }
    }

    fun parseWeekNumber(text: String?): Int? {
        val raw = text?.trim()?.lowercase().orEmpty()
        if (raw.isEmpty()) return null
        val match = Regex("(?:第\\s*)?(\\d+)\\s*(?:周|week)?", RegexOption.IGNORE_CASE).matchEntire(raw)
            ?: Regex("week\\s*(\\d+)", RegexOption.IGNORE_CASE).find(raw)
            ?: return null
        val value = match.groupValues[1].toIntOrNull() ?: return null
        return value.takeIf { it in 1..200 }
    }

    fun parseDate(text: String?): LocalDate? {
        var raw = text?.trim()?.replace('\u00a0', ' ').orEmpty()
        if (raw.isEmpty()) return null
        raw = raw.substringBefore(' ').substringBefore('T')
        val numeric = Regex("(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})").matchEntire(raw)
        if (numeric != null) {
            return safeDate(
                numeric.groupValues[1].toIntOrNull(),
                numeric.groupValues[2].toIntOrNull(),
                numeric.groupValues[3].toIntOrNull(),
            )
        }
        val chinese = Regex("(\\d{4})年(\\d{1,2})月(\\d{1,2})日?").matchEntire(raw)
        if (chinese != null) {
            return safeDate(
                chinese.groupValues[1].toIntOrNull(),
                chinese.groupValues[2].toIntOrNull(),
                chinese.groupValues[3].toIntOrNull(),
            )
        }
        val compact = Regex("(\\d{4})(\\d{2})(\\d{2})").matchEntire(raw)
        if (compact != null) {
            return safeDate(
                compact.groupValues[1].toIntOrNull(),
                compact.groupValues[2].toIntOrNull(),
                compact.groupValues[3].toIntOrNull(),
            )
        }
        val us = Regex("(\\d{1,2})/(\\d{1,2})/(\\d{4})").matchEntire(raw)
        if (us != null) {
            return safeDate(
                us.groupValues[3].toIntOrNull(),
                us.groupValues[1].toIntOrNull(),
                us.groupValues[2].toIntOrNull(),
            )
        }
        return null
    }

    private fun safeDate(year: Int?, month: Int?, day: Int?): LocalDate? {
        if (year == null || month == null || day == null) return null
        return try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            null
        }
    }

    /** 解析 “4×4”“3×10”“3×30米”“3×30秒”“4×6–10” 等目标文本。 */
    fun parseTarget(raw: String?): ParsedTarget {
        val original = raw?.trim().orEmpty()
        if (original.isEmpty()) return ParsedTarget()
        val compact = buildString {
            for (ch in original) {
                if (!ch.isWhitespace()) append(ch)
            }
        }
            .replace('×', 'x')
            .replace('X', 'x')
            .replace('＊', 'x')
            .replace('*', 'x')
            .replace('✕', 'x')
            .replace('－', '-')
            .replace('—', '-')
            .replace('–', '-')
            .replace('~', '-')
            .replace('～', '-')
            .replace('至', '-')
            .replace('到', '-')

        val main = Regex("""(\d+)(?:组)?[x](\d+)(?:-(\d+))?(.*)""").find(compact)
        if (main != null) {
            val sets = main.groupValues[1].toIntOrNull()
            val first = main.groupValues[2].toIntOrNull()
            val second = main.groupValues[3].toIntOrNull()
            val unit = main.groupValues[4].lowercase()
            if (first == null) return ParsedTarget()
            return when {
                unit.startsWith("分") || unit.startsWith("min") -> ParsedTarget(
                    sets = sets,
                    durationSeconds = first * 60,
                )
                unit.startsWith("秒") || unit.startsWith("s") -> ParsedTarget(
                    sets = sets,
                    durationSeconds = first,
                )
                unit.startsWith("米") || unit.startsWith("meter") || unit == "m" -> ParsedTarget(
                    sets = sets,
                    distanceMeters = first,
                )
                else -> ParsedTarget(
                    sets = sets,
                    reps = first,
                    repsMax = second?.takeIf { it >= first },
                )
            }
        }
        val spaced = Regex("""(\d+)\s*组.*?(\d+)\s*(次|秒|米|分钟)""").find(original)
        if (spaced != null) {
            val sets = spaced.groupValues[1].toIntOrNull()
            val first = spaced.groupValues[2].toIntOrNull() ?: return ParsedTarget()
            return when (spaced.groupValues[3]) {
                "秒" -> ParsedTarget(sets = sets, durationSeconds = first)
                "米" -> ParsedTarget(sets = sets, distanceMeters = first)
                "分钟" -> ParsedTarget(sets = sets, durationSeconds = first * 60)
                else -> ParsedTarget(sets = sets, reps = first)
            }
        }
        return ParsedTarget()
    }

    /** 仅纯数字/单个数字+kg 时返回数值；区间、文字、按主计划等保留原文且返回 null。 */
    fun parseSingleWeight(text: String?): Double? {
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val match = Regex("""(\d+(?:\.\d+)?)\s*(?:kg|公斤|千克)?""", RegexOption.IGNORE_CASE)
            .matchEntire(raw) ?: return null
        return match.groupValues[1].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    fun formatWeight(weightKg: Double): String =
        BigDecimal.valueOf(weightKg).stripTrailingZeros().toPlainString()
}
