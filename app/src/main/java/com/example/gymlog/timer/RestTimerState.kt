package com.example.gymlog.timer

import java.util.Locale

data class RestTimerState(
    val active: Boolean = false,
    val remainingSeconds: Int = 0,
    /** 当前设定的总秒数；调整 ±10s 时会同步变化，用于进度环和“当前设定秒数”。 */
    val totalSeconds: Int = 0,
    val endAtElapsedRealtime: Long = 0L,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val minimized: Boolean = false,
    val appInForeground: Boolean = false,
) {
    val showFullScreen: Boolean
        get() = active && !minimized && appInForeground

    val showOverlay: Boolean
        get() = active && (!appInForeground || minimized)

    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
}

fun formatRemaining(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}
