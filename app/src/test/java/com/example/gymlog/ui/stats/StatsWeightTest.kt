package com.example.gymlog.ui.stats

import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsWeightTest {
    @Test
    fun rangeChangeAndCurrentValueAreDerivedFromCurveAndLatestRecord() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 7)
        val points = listOf(
            WeightCurvePoint(start, 70.0),
            WeightCurvePoint(LocalDate.of(2026, 12, 4), 71.2),
            WeightCurvePoint(end, 72.5),
        )
        val latest = WeightRecord(id = 3, date = end, weightKg = 72.5, note = "晨起")
        val state = buildStatsWeightUiState(points, latest)
        assertEquals(points, state.points)
        assertEquals(72.5, state.latestWeightKg ?: 0.0, 0.001)
        assertEquals(end, state.latestDate)
        assertEquals(2.5, state.rangeChangeKg ?: 0.0, 0.001)
    }

    @Test
    fun singlePointOrEmptyRangeHasSafeChangeValues() {
        val day = LocalDate.of(2026, 12, 7)
        val onePoint = listOf(WeightCurvePoint(day, 68.0))
        val single = buildStatsWeightUiState(onePoint, latest = null)
        assertEquals(68.0, single.latestWeightKg ?: 0.0, 0.001)
        assertEquals(day, single.latestDate)
        assertNull(single.rangeChangeKg)

        val empty = buildStatsWeightUiState(
            points = emptyList(),
            latest = WeightRecord(id = 1, date = day, weightKg = 75.0),
        )
        assertEquals(75.0, empty.latestWeightKg ?: 0.0, 0.001)
        assertNull(empty.rangeChangeKg)

        val none = buildStatsWeightUiState(emptyList(), latest = null)
        assertNull(none.latestWeightKg)
        assertNull(none.latestDate)
        assertNull(none.rangeChangeKg)
    }
}
