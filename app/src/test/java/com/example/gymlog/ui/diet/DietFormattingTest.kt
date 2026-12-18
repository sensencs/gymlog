package com.example.gymlog.ui.diet

import org.junit.Assert.assertEquals
import org.junit.Test

class DietFormattingTest {
    @Test
    fun macroGramsAreCompactOneDecimalWithoutLongDecimalsOrDashes() {
        assertEquals("0", formatMacroGrams(null))
        assertEquals("0", formatMacroGrams(0.0))
        assertEquals("0.3", formatMacroGrams(0.30000000000000004))
        assertEquals("51.8", formatMacroGrams(51.75))
        assertEquals("12.3", formatMacroGrams(12.34))
        assertEquals("100", formatMacroGrams(100.0))
        assertEquals("0", formatMacroGrams(Double.NaN))
    }
}
