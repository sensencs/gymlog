package com.example.gymlog.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveChartViewportTest {
    @Test
    fun fullViewportAndShortSeriesDisableZooming() {
        val full = fullCurveViewport(7)
        assertEquals(0f, full.start, 0.001f)
        assertEquals(6f, full.span, 0.001f)
        assertFalse(full.isZoomed(7))
        assertEquals(fullCurveViewport(2), clampCurveViewport(3f, 0.1f, 2))
        assertEquals(fullCurveViewport(1), clampCurveViewport(-5f, 99f, 1))
        assertEquals(fullCurveViewport(0), clampCurveViewport(2f, 4f, 0))
        assertFalse(clampCurveViewport(Float.NaN, Float.NaN, 0).span.isNaN())
        assertFalse(CurveViewport(0f, 0f).isZoomed(0))
        assertEquals(150f, curveXForViewport(0, fullCurveViewport(1), 300f), 0.001f)
    }

    @Test
    fun zoomKeepsFocusPointStableAndClampsToMinimumAndMaximum() {
        val full = fullCurveViewport(7)
        val zoomed = zoomCurveViewport(full, zoomFactor = 2f, focusFraction = 0.5f, pointCount = 7)
        assertEquals(1.5f, zoomed.start, 0.001f)
        assertEquals(3f, zoomed.span, 0.001f)
        assertTrue(zoomed.isZoomed(7))

        val maxZoom = zoomCurveViewport(full, zoomFactor = 1000f, focusFraction = 0.5f, pointCount = 7)
        assertEquals(1f, maxZoom.span, 0.001f)
        assertTrue(maxZoom.start >= 0f && maxZoom.end <= 6f)

        val zoomOut = zoomCurveViewport(zoomed, zoomFactor = 0.05f, focusFraction = 0.1f, pointCount = 7)
        assertEquals(full, zoomOut)
    }

    @Test
    fun panClampsAtBothEdgesWithoutBlankSpace() {
        val zoomed = CurveViewport(start = 2f, span = 2f)
        val panLeft = panCurveViewport(zoomed, deltaFraction = 10f, pointCount = 7)
        assertEquals(0f, panLeft.start, 0.001f)
        assertEquals(2f, panLeft.span, 0.001f)
        val panRight = panCurveViewport(zoomed, deltaFraction = -10f, pointCount = 7)
        assertEquals(4f, panRight.start, 0.001f)
        assertEquals(6f, panRight.end, 0.001f)
        assertEquals(fullCurveViewport(7), panCurveViewport(fullCurveViewport(7), 0.5f, 7))
    }

    @Test
    fun xMappingUsesVisibleWindowAndInvalidZoomFactorsAreSafe() {
        val zoomed = CurveViewport(start = 1f, span = 2f)
        assertEquals(0f, curveXForViewport(1, zoomed, 200f), 0.001f)
        assertEquals(100f, curveXForViewport(2, zoomed, 200f), 0.001f)
        assertEquals(200f, curveXForViewport(3, zoomed, 200f), 0.001f)
        val safe = zoomCurveViewport(fullCurveViewport(7), Float.NaN, 0.5f, 7)
        assertEquals(fullCurveViewport(7), safe)
        assertEquals(zoomed, panCurveViewport(zoomed, Float.NaN, 7))
    }
}
