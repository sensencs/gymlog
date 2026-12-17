package com.example.gymlog.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerStateTest {
    @Test
    fun inAppCardShowsWhenActiveAndNotMinimizedEvenIfForegroundFlagIsStale() {
        val active = RestTimerState(active = true, totalSeconds = 120, remainingSeconds = 45, appInForeground = true)
        assertTrue(active.showFullScreen)
        assertFalse(active.showOverlay)
        assertTrue(active.copy(appInForeground = false).showFullScreen)

        assertFalse(active.copy(minimized = true).showFullScreen)
        assertTrue(active.copy(minimized = true).showOverlay)
        // 只有 minimized 或 App 确实在后台时才显示悬浮窗；刚打勾时 minimized=false。
        assertFalse(active.copy(appInForeground = true, minimized = false).showOverlay)
        assertTrue(active.copy(appInForeground = false).showOverlay)
        assertFalse(active.copy(active = false).showOverlay)
    }

    @Test
    fun checkingASetStartsCardInsteadOfMinimizedOverlay() {
        val started = startRestTimerState(
            current = RestTimerState(active = false, appInForeground = false, minimized = true),
            durationSeconds = 90,
            endAtElapsedRealtime = 123_456L,
            vibrationEnabled = true,
            soundEnabled = true,
        )
        assertTrue(started.active)
        assertFalse(started.minimized)
        assertTrue(started.appInForeground)
        assertTrue(started.showFullScreen)
        assertFalse(started.showOverlay)
        assertEquals(90, started.remainingSeconds)
        assertEquals(90, started.totalSeconds)

        // 只有点击遮罩/最小化后才进入后台悬浮窗状态。
        assertFalse(started.copy(minimized = true).showFullScreen)
        assertTrue(started.copy(minimized = true).showOverlay)
        // 倒计时结束清理状态。
        val finished = started.copy(active = false, remainingSeconds = 0, minimized = false)
        assertFalse(finished.showFullScreen)
        assertFalse(finished.showOverlay)
    }

    @Test
    fun progressAndFormattingHandleBounds() {
        assertEquals(0.5f, RestTimerState(active = true, totalSeconds = 120, remainingSeconds = 60).progress, 0.0001f)
        assertEquals(1f, RestTimerState(active = true, totalSeconds = 60, remainingSeconds = 90).progress, 0.0001f)
        assertEquals(0f, RestTimerState(active = true, totalSeconds = 0, remainingSeconds = 5).progress, 0.0001f)
        assertEquals("02:05", formatRemaining(125))
        assertEquals("00:00", formatRemaining(-3))
        assertEquals("60:00", formatRemaining(3600))
    }
}
