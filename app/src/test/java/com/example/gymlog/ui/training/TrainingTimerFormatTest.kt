package com.example.gymlog.ui.training

import org.junit.Assert.assertEquals
import org.junit.Test

class TrainingTimerFormatTest {
    @Test
    fun formatsSecondsAsMinutesAndSeconds() {
        assertEquals("00:00", formatTrainingElapsed(0))
        assertEquals("00:09", formatTrainingElapsed(9))
        assertEquals("00:59", formatTrainingElapsed(59))
        assertEquals("01:00", formatTrainingElapsed(60))
        assertEquals("59:59", formatTrainingElapsed(3599))
        assertEquals("100:00", formatTrainingElapsed(6000))
    }

    @Test
    fun negativeValueIsClampedToZero() {
        assertEquals("00:00", formatTrainingElapsed(-5))
    }
}
