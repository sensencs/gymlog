package com.example.gymlog.ui.home

internal fun formatWorkoutDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "${hours}小时${minutes}分"
    } else {
        "${minutes}分${seconds.toString().padStart(2, '0')}秒"
    }
}
