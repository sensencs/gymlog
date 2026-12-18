package com.example.gymlog.ui.weight

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun formatWeightDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA))

internal fun formatWeightHistoryDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA))

internal fun formatWeightShortDate(date: LocalDate): String =
    "${date.monthValue}/${date.dayOfMonth}"
