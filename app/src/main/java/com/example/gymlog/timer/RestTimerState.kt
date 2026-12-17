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
        // 卡片是否显示只由用户是否最小化决定；不能用前台标志抑制卡片，
        // 否则权限弹窗等短暂 onStop 会让刚打勾的倒计时直接以悬浮窗出现。
        get() = active && !minimized

    val showOverlay: Boolean
        get() = active && (!appInForeground || minimized)

    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
}

/** 打勾后首次进入倒计时：强制显示卡片（minimized=false），不继承上一次的后台/最小化状态。 */
internal fun startRestTimerState(
    current: RestTimerState,
    durationSeconds: Int,
    endAtElapsedRealtime: Long,
    vibrationEnabled: Boolean,
    soundEnabled: Boolean,
): RestTimerState = current.copy(
    active = true,
    remainingSeconds = durationSeconds,
    totalSeconds = durationSeconds,
    endAtElapsedRealtime = endAtElapsedRealtime,
    vibrationEnabled = vibrationEnabled,
    soundEnabled = soundEnabled,
    minimized = false,
    // 计时只由前台界面操作触发：明确恢复前台标志，
    // 避免旧的 onStop 残留状态导致刚打勾就显示悬浮窗而不是卡片。
    appInForeground = true,
)

fun formatRemaining(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}
