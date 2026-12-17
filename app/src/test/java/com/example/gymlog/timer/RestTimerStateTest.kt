package com.example.gymlog.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerStateTest {
    @Test
    fun inAppCardShowsOnlyWhenActiveInForegroundAndNotMinimized() {
        val active = RestTimerState(active = true, totalSeconds = 120, remainingSeconds = 45, appInForeground = true)
        assertTrue(active.showFullScreen)
        assertFalse(active.showOverlay)

        assertFalse(active.copy(minimized = true).showFullScreen)
        assertTrue(active.copy(minimized = true).showOverlay)
        assertFalse(active.copy(appInForeground = false).showFullScreen)
        assertTrue(active.copy(appInForeground = false).showOverlay)
        assertFalse(active.copy(active = false).showOverlay)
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
