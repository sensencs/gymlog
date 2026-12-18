package com.example.gymlog.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveChartAxesTest {
    private val calories = CurveSeries(
        name = "卡路里 (kcal)",
        color = Color.Gray,
        axis = CurveAxisSide.LEFT,
        points = listOf(CurveDataPoint("12/14", 1000f), CurveDataPoint("12/15", 2000f)),
    )
    private val protein = CurveSeries(
        name = "蛋白质 (g)",
        color = Color.Blue,
        axis = CurveAxisSide.RIGHT,
        points = listOf(CurveDataPoint("12/14", 20f), CurveDataPoint("12/15", 100f)),
    )
    private val leftAxis = CurveAxis(CurveAxisSide.LEFT, "卡路里", "kcal", includeZero = true)
    private val rightAxis = CurveAxis(CurveAxisSide.RIGHT, "克数", "g", includeZero = true)

    @Test
    fun dualAxisBoundsAreComputedSeparatelyForLeftCaloriesAndRightGrams() {
        val bounds = computeCurveChartBounds(
            series = listOf(calories, protein),
            includeZero = true,
            normalizeEachSeries = false,
            leftAxis = leftAxis,
            rightAxis = rightAxis,
        )
        assertEquals(2, bounds.size)
        val calorieBounds = bounds[0]!!
        val proteinBounds = bounds[1]!!
        assertTrue(calorieBounds.maxValue >= 2000f)
        assertTrue(proteinBounds.maxValue >= 100f)
        assertTrue(proteinBounds.maxValue < 200f)
        assertNotEquals(calorieBounds.maxValue, proteinBounds.maxValue)
        assertNull(computeCurveChartBounds(emptyList(), true, false, leftAxis, rightAxis).firstOrNull())
    }

    @Test
    fun axisTicksIncludeUnitsAndPointHitUsesTheSeriesAxisBounds() {
        val calorieTicks = curveAxisTickLabels(computeCurveBounds(listOf(0f, 2000f), true), 4, "kcal")
        val proteinTicks = curveAxisTickLabels(computeCurveBounds(listOf(0f, 100f), true), 4, "g")
        assertEquals(4, calorieTicks.size)
        assertEquals(4, proteinTicks.size)
        assertTrue(calorieTicks.all { it.endsWith(" kcal") })
        assertTrue(proteinTicks.all { it.endsWith(" g") })
        assertTrue(curveAxisTickLabels(null, 4, "g").isEmpty())

        val bounds = computeCurveChartBounds(listOf(calories, protein), true, false, leftAxis, rightAxis)
        val width = 240f
        val top = 10f
        val bottom = 110f
        val rightBounds = bounds[1]!!
        val hit = findCurveDataPointAt(
            series = listOf(calories, protein),
            tapX = curveX(0, 2, width),
            tapY = curveY(20f, rightBounds, top, bottom),
            width = width,
            top = top,
            bottom = bottom,
            includeZero = true,
            normalizeEachSeries = false,
            thresholdPx = 12f,
            seriesBounds = bounds,
        )
        assertNotNull(hit)
        assertEquals(1, hit!!.seriesIndex)
        assertEquals(0, hit.pointIndex)
    }
}
