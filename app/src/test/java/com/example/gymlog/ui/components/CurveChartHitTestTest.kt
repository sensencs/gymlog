package com.example.gymlog.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurveChartHitTestTest {
    private fun series(name: String, values: List<Float>) = CurveSeries(
        name = name,
        color = Color.Gray,
        points = values.mapIndexed { index, value -> CurveDataPoint("d$index", value) },
    )

    @Test
    fun clickNearEachCurveSelectsMatchingSeriesAndBlankReturnsNull() {
        val first = series("calories", listOf(100f, 200f, 150f))
        val second = series("protein", listOf(10f, 15f, 20f))
        val all = listOf(first, second)
        val width = 300f
        val top = 10f
        val bottom = 110f
        val sharedBounds = computeCurveSeriesBounds(all, includeZero = true)!!

        fun tapAt(seriesIndex: Int, pointIndex: Int): Int? {
            val curve = all[seriesIndex]
            val x = curveX(pointIndex, curve.points.size, width)
            val y = curveY(curve.points[pointIndex].value!!, sharedBounds, top, bottom)
            return findCurveSeriesAt(
                series = all,
                tapX = x,
                tapY = y,
                width = width,
                top = top,
                bottom = bottom,
                includeZero = true,
                normalizeEachSeries = false,
                thresholdPx = 20f,
            )
        }

        assertEquals(0, tapAt(0, 1))
        assertEquals(1, tapAt(1, 1))
        assertNull(
            findCurveSeriesAt(
                series = all,
                tapX = 0f,
                tapY = top,
                width = width,
                top = top,
                bottom = bottom,
                includeZero = true,
                normalizeEachSeries = false,
                thresholdPx = 12f,
            ),
        )
    }

    @Test
    fun normalizedModeUsesPerSeriesBoundsSoDifferentUnitsCanBeHit() {
        val calories = series("calories", listOf(1000f, 2000f, 1500f))
        val protein = series("protein", listOf(50f, 50f, 50f))
        val all = listOf(calories, protein)
        val width = 200f
        val top = 10f
        val bottom = 110f
        val proteinBounds = computeCurveBounds(protein.points.map { it.value }, includeZero = true)!!
        val tapY = curveY(50f, proteinBounds, top, bottom)
        val hit = findCurveSeriesAt(
            series = all,
            tapX = curveX(0, 3, width),
            tapY = tapY,
            width = width,
            top = top,
            bottom = bottom,
            includeZero = true,
            normalizeEachSeries = true,
            thresholdPx = 15f,
        )
        assertEquals(1, hit)
    }
}
