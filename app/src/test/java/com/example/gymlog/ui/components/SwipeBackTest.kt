package com.example.gymlog.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeBackTest {
    @Test
    fun bothLeftAndRightDragsBeyondThresholdTriggerBack() {
        assertTrue(shouldTriggerSwipeBack(200f, 144f))
        assertTrue(shouldTriggerSwipeBack(-200f, 144f))
        assertFalse(shouldTriggerSwipeBack(80f, 144f))
        assertFalse(shouldTriggerSwipeBack(-80f, 144f))
        assertFalse(shouldTriggerSwipeBack(0f, 144f))
    }
}
