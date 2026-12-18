package com.example.gymlog.ui.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DietMacroChartSpecTest {
    @Test
    fun totalCurveOnlyContainsMacrosWithGramUnits() {
        assertEquals(
            listOf(DietNutrient.PROTEIN, DietNutrient.FAT, DietNutrient.CARBS),
            DIET_MACRO_SPECS.map { it.nutrient },
        )
        assertEquals(listOf("g", "g", "g"), DIET_MACRO_SPECS.map { it.nutrient.unit })
    }

    @Test
    fun selectedSeriesMappingMatchesMacroOnlyOrder() {
        assertEquals(0, dietMacroSeriesIndex(DietNutrient.PROTEIN))
        assertEquals(1, dietMacroSeriesIndex(DietNutrient.FAT))
        assertEquals(2, dietMacroSeriesIndex(DietNutrient.CARBS))
        assertNull(dietMacroSeriesIndex(DietNutrient.CALORIES))
        assertNull(dietMacroSeriesIndex(null))
    }
}
