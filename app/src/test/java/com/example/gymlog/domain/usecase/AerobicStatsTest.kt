package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AerobicRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AerobicStatsTest {
    private val start = LocalDate.of(2026, 12, 1)
    private val end = LocalDate.of(2026, 12, 3)

    private fun record(
        id: Long,
        date: LocalDate,
        type: String,
        minutes: Int,
        calories: Int? = null,
        distanceKm: Double? = null,
    ) = AerobicRecord(
        id = id,
        date = date,
        type = type,
        durationMinutes = minutes,
        calories = calories,
        distanceKm = distanceKm,
    )

    @Test
    fun aggregatesTotalsDailyTrendAndTypesWithinRangeOnly() {
        val records = listOf(
            record(1, LocalDate.of(2026, 12, 1), "跑步", 30, calories = 300, distanceKm = 5.0),
            record(2, LocalDate.of(2026, 12, 1), "快走", 20),
            record(3, LocalDate.of(2026, 12, 2), "骑行", 45, calories = 400, distanceKm = 15.0),
            record(4, LocalDate.of(2026, 12, 4), "跑步", 10, calories = 100),
        )
        val stats = computeAerobicStats(records, start, end)
        assertEquals(95, stats.totalDurationMinutes)
        assertEquals(3, stats.totalCount)
        assertEquals(700, stats.totalCalories)
        assertTrue(stats.hasCalories)
        assertEquals(95.0 / 3.0, stats.averageDurationMinutes, 0.0001)
        assertEquals(2, stats.activeDays)
        assertEquals(3, stats.dailyTotals.size)
        assertEquals(50, stats.dailyTotals[0].durationMinutes)
        assertEquals(2, stats.dailyTotals[0].count)
        assertEquals(300, stats.dailyTotals[0].calories)
        assertEquals(45, stats.dailyTotals[1].durationMinutes)
        assertEquals(400, stats.dailyTotals[1].calories)
        assertEquals(0, stats.dailyTotals[2].durationMinutes)
        assertEquals(0, stats.dailyTotals[2].count)
        assertEquals(listOf("骑行", "跑步", "快走"), stats.typeTotals.map { it.type })
        assertEquals(listOf(45, 30, 20), stats.typeTotals.map { it.durationMinutes })
        assertEquals(listOf(1, 1, 1), stats.typeTotals.map { it.count })
        assertEquals(listOf(400, 300, 0), stats.typeTotals.map { it.calories })
    }

    @Test
    fun emptyRangeIsSafeAndHasNoCaloriesTile() {
        val stats = computeAerobicStats(emptyList(), start, end)
        assertEquals(0, stats.totalDurationMinutes)
        assertEquals(0, stats.totalCount)
        assertEquals(0, stats.totalCalories)
        assertFalse(stats.hasCalories)
        assertEquals(0.0, stats.averageDurationMinutes, 0.0)
        assertEquals(0, stats.activeDays)
        assertEquals(3, stats.dailyTotals.size)
        assertTrue(stats.dailyTotals.all { it.durationMinutes == 0 && it.count == 0 })
        assertTrue(stats.typeTotals.isEmpty())
    }

    @Test
    fun recordsWithoutCaloriesHideCaloriesAndInvalidRangeReturnsEmptyStats() {
        val records = listOf(record(1, LocalDate.of(2026, 12, 2), "游泳", 25))
        val stats = computeAerobicStats(records, start, end)
        assertEquals(25, stats.totalDurationMinutes)
        assertFalse(stats.hasCalories)
        assertEquals(0, stats.totalCalories)
        assertEquals("游泳", stats.typeTotals.single().type)

        val invalid = computeAerobicStats(records, end, start)
        assertEquals(0, invalid.totalCount)
        assertTrue(invalid.dailyTotals.isEmpty())
    }

    @Test
    fun validatorAcceptsMinimalValidAndRejectsInvalidFields() {
        val valid = AerobicRecordDraft(
            date = start,
            type = "跑步",
            durationMinutes = 30,
            calories = null,
            distanceKm = null,
            note = null,
        )
        assertNull(AerobicRecordValidator.validate(valid))
        assertEquals(
            AerobicRecordValidationError.TYPE_REQUIRED,
            AerobicRecordValidator.validate(valid.copy(type = "  ")),
        )
        assertEquals(
            AerobicRecordValidationError.DURATION_REQUIRED,
            AerobicRecordValidator.validate(valid.copy(durationMinutes = null)),
        )
        assertEquals(
            AerobicRecordValidationError.DURATION_RANGE,
            AerobicRecordValidator.validate(valid.copy(durationMinutes = 0)),
        )
        assertEquals(
            AerobicRecordValidationError.DURATION_RANGE,
            AerobicRecordValidator.validate(valid.copy(durationMinutes = 1441)),
        )
        assertEquals(
            AerobicRecordValidationError.CALORIES_RANGE,
            AerobicRecordValidator.validate(valid.copy(calories = -1)),
        )
        assertEquals(
            AerobicRecordValidationError.DISTANCE_RANGE,
            AerobicRecordValidator.validate(valid.copy(distanceKm = -0.1)),
        )
        assertEquals(
            AerobicRecordValidationError.DISTANCE_RANGE,
            AerobicRecordValidator.validate(valid.copy(distanceKm = Double.NaN)),
        )
        assertNull(AerobicRecordValidator.validate(valid.copy(calories = 0, distanceKm = 0.0)))
    }
}
