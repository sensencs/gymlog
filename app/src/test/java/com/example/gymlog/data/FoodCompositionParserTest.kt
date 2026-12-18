package com.example.gymlog.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodCompositionParserTest {
    @Test
    fun numericFieldsHandleTraceStarAndMissingTokensWithoutForcingZero() {
        assertEquals(116.0, parseFoodCompositionNumber("116")!!, 0.001)
        assertEquals(0.0, parseFoodCompositionNumber("Tr")!!, 0.001)
        assertEquals(0.0, parseFoodCompositionNumber("trace")!!, 0.001)
        assertEquals(899.0, parseFoodCompositionNumber("899*")!!, 0.001)
        assertNull(parseFoodCompositionNumber("—"))
        assertNull(parseFoodCompositionNumber(""))
        assertNull(parseFoodCompositionNumber("un"))
        assertNull(parseFoodCompositionNumber("-1"))
    }
}
