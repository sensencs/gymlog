package com.example.gymlog.domain.usecase

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDateRangeValidatorTest {
    @Test
    fun validRangeReturnsNoError() {
        assertNull(AiDateRangeValidator.validate(LocalDate.of(2026, 10, 23), LocalDate.of(2026, 12, 17)))
        assertNull(AiDateRangeValidator.validate(LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 17)))
    }

    @Test
    fun reversedOrOutOfRangeDatesGiveFriendlyError() {
        val reversed = AiDateRangeValidator.validate(
            LocalDate.of(2026, 12, 20),
            LocalDate.of(2026, 12, 1),
        )
        assertTrue(reversed!!.contains("开始日期不能晚于结束日期"))

        val tooEarly = AiDateRangeValidator.validate(LocalDate.of(1999, 12, 31), LocalDate.of(2026, 1, 1))
        assertTrue(tooEarly!!.contains("2000-01-01"))
        val tooLate = AiDateRangeValidator.validate(LocalDate.of(2026, 1, 1), LocalDate.of(2101, 1, 1))
        assertTrue(tooLate!!.contains("2100-12-31"))
        assertEquals(tooLate, AiDateRangeValidator.validate(LocalDate.of(2026, 1, 1), LocalDate.of(2101, 1, 1)))
    }
}
