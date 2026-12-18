package com.example.gymlog.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveChartUtilsTest {
    @Test
    fun boundsSupportNullsIncludeZeroAndFlatSeries() {
        assertNull(computeCurveBounds(listOf<Float?>(null, Float.NaN), includeZero = false))
        val weight = computeCurveBounds(listOf<Float?>(null, 60f, 70f), includeZero = false)
        assertNotNull(weight)
        assertTrue(weight!!.minValue < 60f)
        assertTrue(weight.maxValue > 70f)

        val nutrition = computeCurveBounds(listOf<Float?>(100f, 200f), includeZero = true)
        assertNotNull(nutrition)
        assertEquals(0f, nutrition!!.minValue, 0.001f)
        assertTrue(nutrition.maxValue > 200f)

        val flat = computeCurveBounds(listOf<Float?>(80f, 80f), includeZero = false)
        assertNotNull(flat)
        assertTrue(flat!!.maxValue > flat.minValue)
    }

    @Test
    fun higherValueMapsToSmallerYAndXSpansChartWidth() {
        val bounds = CurveBounds(minValue = 50f, maxValue = 100f)
        val highY = curveY(80f, bounds, top = 10f, bottom = 110f)
        val lowY = curveY(60f, bounds, top = 10f, bottom = 110f)
        assertTrue(highY < lowY)
        assertEquals(110f, curveY(50f, bounds, 10f, 110f), 0.001f)
        assertEquals(10f, curveY(100f, bounds, 10f, 110f), 0.001f)
        assertEquals(0f, curveX(0, 3, 200f), 0.001f)
        assertEquals(200f, curveX(2, 3, 200f), 0.001f)
        assertEquals(100f, curveX(0, 1, 200f), 0.001f)
    }

    @Test
    fun seriesBoundsFlattenAllSeriesValues() {
        val series = listOf(
            CurveSeries(
                name = "current",
                color = Color.Green,
                points = listOf(CurveDataPoint("1/1", 60f), CurveDataPoint("1/2", null)),
            ),
            CurveSeries(
                name = "previous",
                color = Color.Gray,
                points = listOf(CurveDataPoint("1/1", 55f), CurveDataPoint("1/2", 75f)),
                dashed = true,
            ),
        )
        val bounds = computeCurveSeriesBounds(series, includeZero = false)
        assertNotNull(bounds)
        assertTrue(bounds!!.minValue < 55f)
        assertTrue(bounds.maxValue > 75f)
    }
}
