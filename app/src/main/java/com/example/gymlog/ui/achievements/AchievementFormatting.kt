package com.example.gymlog.ui.achievements

import com.example.gymlog.ui.calendar.formatAmount
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ACHIEVEMENT_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日")

internal fun formatAchievementValue(value: Double, unit: String): String {
    val number = formatAmount(value)
    return if (unit.isBlank()) number else "$number $unit"
}

internal fun formatAchievementDate(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String = Instant.ofEpochMilli(epochMillis)
    .atZone(zoneId)
    .toLocalDate()
    .format(ACHIEVEMENT_DATE_FORMAT)
