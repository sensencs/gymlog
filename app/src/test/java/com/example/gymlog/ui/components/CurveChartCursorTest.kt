package com.example.gymlog.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveChartCursorTest {
    @Test
    fun cursorSnapsToNearestPointAcrossFullAndZoomedViewport() {
        val full = fullCurveViewport(5)
        assertEquals(0, curveCursorIndexForX(0f, 400f, full, 5))
        assertEquals(0, curveCursorIndexForX(40f, 400f, full, 5))
        assertEquals(1, curveCursorIndexForX(60f, 400f, full, 5))
        assertEquals(2, curveCursorIndexForX(200f, 400f, full, 5))
        assertEquals(4, curveCursorIndexForX(400f, 400f, full, 5))
        assertEquals(0, curveCursorIndexForX(-50f, 400f, full, 5))
        assertEquals(4, curveCursorIndexForX(999f, 400f, full, 5))

        val zoomed = CurveViewport(start = 2f, span = 2f)
        assertEquals(2, curveCursorIndexForX(0f, 200f, zoomed, 5))
        assertEquals(3, curveCursorIndexForX(100f, 200f, zoomed, 5))
        assertEquals(4, curveCursorIndexForX(200f, 200f, zoomed, 5))

        // 极窄缩放窗口只含两个邻近点，吸附仍稳定。
        val narrow = CurveViewport(start = 1f, span = 1f)
        assertEquals(1, curveCursorIndexForX(0f, 50f, narrow, 5))
        assertEquals(2, curveCursorIndexForX(25f, 50f, narrow, 5))
        assertEquals(2, curveCursorIndexForX(50f, 50f, narrow, 5))
    }

    @Test
    fun cursorSelectionIsSafeForEmptySinglePointAndInvalidInput() {
        assertNull(curveCursorIndexForX(10f, 100f, fullCurveViewport(0), 0))
        assertNull(curveCursorIndexForX(Float.NaN, 100f, fullCurveViewport(3), 3))
        assertNull(curveCursorIndexForX(Float.POSITIVE_INFINITY, 100f, fullCurveViewport(3), 3))
        assertNull(curveCursorIndexForX(10f, 0f, fullCurveViewport(3), 3))
        assertNull(curveCursorIndexForX(10f, -1f, fullCurveViewport(3), 3))
        assertEquals(0, curveCursorIndexForX(80f, 100f, fullCurveViewport(1), 1))
    }

    @Test
    fun cursorVisibilityFollowsZoomedViewportAndBounds() {
        val full = fullCurveViewport(6)
        assertTrue(curveCursorVisible(0, full, 6))
        assertTrue(curveCursorVisible(5, full, 6))
        assertFalse(curveCursorVisible(-1, full, 6))
        assertFalse(curveCursorVisible(6, full, 6))
        assertFalse(curveCursorVisible(0, full, 0))

        val zoomed = CurveViewport(start = 2f, span = 2f)
        assertFalse(curveCursorVisible(1, zoomed, 6))
        assertTrue(curveCursorVisible(2, zoomed, 6))
        assertTrue(curveCursorVisible(4, zoomed, 6))
        assertFalse(curveCursorVisible(5, zoomed, 6))
        assertFalse(curveCursorVisible(2, zoomed, 2))
    }

    @Test
    fun cursorTitlePrefersTooltipTitleAndHandlesMissingPoints() {
        val shortDateOnly = listOf(
            CurveSeries(
                name = "体重",
                color = Color.Blue,
                points = listOf(CurveDataPoint(label = "12-18", value = 70f)),
            ),
        )
        assertEquals("12-18", curveCursorTitle(shortDateOnly, 0))
        assertEquals("", curveCursorTitle(shortDateOnly, 3))

        val withFullDate = listOf(
            CurveSeries(
                name = "蛋白质",
                color = Color.Red,
                points = listOf(
                    CurveDataPoint(label = "12-18", value = 120f, tooltipTitle = "2026-12-18"),
                ),
            ),
        )
        assertEquals("2026-12-18", curveCursorTitle(withFullDate, 0))
        assertEquals("", curveCursorTitle(emptyList(), 0))
    }

    @Test
    fun cursorReadingsFollowAxisUnitsCustomTooltipAndNullValues() {
        val series = listOf(
            CurveSeries(
                name = "蛋白质",
                color = Color.Red,
                points = listOf(
                    CurveDataPoint(label = "12-18", value = 120f),
                    CurveDataPoint(label = "12-19", value = null),
                ),
                axis = CurveAxisSide.LEFT,
            ),
            CurveSeries(
                name = "饮水",
                color = Color.Blue,
                points = listOf(
                    CurveDataPoint(label = "12-18", value = 800f, tooltipValue = "800 ml"),
                    CurveDataPoint(label = "12-19", value = Float.NaN),
                ),
                axis = CurveAxisSide.RIGHT,
            ),
        )
        val metrics = CurveMetric(label = "", unit = "g")
        val leftAxis = CurveAxis(side = CurveAxisSide.LEFT, label = "蛋白质", unit = "g")
        val rightAxis = CurveAxis(side = CurveAxisSide.RIGHT, label = "饮水", unit = "ml")

        val readings = curveCursorReadings(series, 0, metrics, leftAxis, rightAxis)
        assertEquals(
            listOf(
                CurveCursorReading(0, "蛋白质", "120 g", true),
                CurveCursorReading(1, "饮水", "800 ml", true),
            ),
            readings,
        )

        val missing = curveCursorReadings(series, 1, metrics, leftAxis, rightAxis)
        assertEquals(
            listOf(
                CurveCursorReading(0, "蛋白质", "--", false),
                CurveCursorReading(1, "饮水", "--", false),
            ),
            missing,
        )

        val fallback = curveCursorReadings(
            series = listOf(
                CurveSeries(
                    name = "",
                    color = Color.Gray,
                    points = listOf(CurveDataPoint(label = "12-18", value = 70.4f)),
                ),
            ),
            index = 0,
            metric = CurveMetric(label = "", unit = "kg"),
            leftAxis = null,
            rightAxis = null,
        )
        assertEquals("70.4 kg", fallback.single().valueText)
        assertEquals("123 kg", formatCurveValue(123.4f, "kg"))
        assertEquals("0", formatCurveValue(0f, ""))
    }
}
