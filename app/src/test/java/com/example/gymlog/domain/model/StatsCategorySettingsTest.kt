package com.example.gymlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCategorySettingsTest {
    @Test
    fun normalizeAddsMissingDefaultCategoriesInEnumOrder() {
        val normalized = normalizeStatsCategorySettings(emptyList())
        assertEquals(StatsTrainingMode.entries, normalized.map { it.mode })
        assertEquals(listOf(0, 1, 2, 3, 4), normalized.map { it.sortOrder })
        assertEquals(List(5) { true }, normalized.map { it.isVisible })

        val partial = normalizeStatsCategorySettings(
            listOf(StatsCategorySetting(StatsTrainingMode.DIET, sortOrder = 0, isVisible = false)),
        )
        assertEquals(5, partial.size)
        assertEquals(StatsTrainingMode.DIET, partial.first().mode)
        assertEquals(false, partial.first().isVisible)
        assertEquals(5, partial.map { it.mode }.distinct().size)
    }

    @Test
    fun reorderVisibleChangesVisibleOrderOnlyAndKeepsHiddenSlots() {
        val settings = listOf(
            StatsCategorySetting(StatsTrainingMode.STRENGTH, 0, true),
            StatsCategorySetting(StatsTrainingMode.BODYWEIGHT, 1, false),
            StatsCategorySetting(StatsTrainingMode.DIET, 2, true),
            StatsCategorySetting(StatsTrainingMode.WEIGHT, 3, true),
            StatsCategorySetting(StatsTrainingMode.AEROBIC, 4, true),
        )
        val reordered = reorderVisibleStatsCategories(
            settings,
            listOf(StatsTrainingMode.AEROBIC, StatsTrainingMode.STRENGTH, StatsTrainingMode.WEIGHT, StatsTrainingMode.DIET),
        )
        assertEquals(
            listOf(
                StatsTrainingMode.AEROBIC,
                StatsTrainingMode.BODYWEIGHT,
                StatsTrainingMode.STRENGTH,
                StatsTrainingMode.WEIGHT,
                StatsTrainingMode.DIET,
            ),
            reordered.map { it.mode },
        )
        assertEquals(listOf(true, false, true, true, true), reordered.map { it.isVisible })
        assertEquals(listOf(0, 1, 2, 3, 4), reordered.map { it.sortOrder })
    }

    @Test
    fun reorderIgnoresHiddenOrUnknownRequestedModesSafely() {
        val settings = listOf(
            StatsCategorySetting(StatsTrainingMode.STRENGTH, 0, true),
            StatsCategorySetting(StatsTrainingMode.DIET, 1, false),
            StatsCategorySetting(StatsTrainingMode.AEROBIC, 2, true),
        )
        val reordered = reorderVisibleStatsCategories(
            settings,
            listOf(StatsTrainingMode.AEROBIC, StatsTrainingMode.DIET, StatsTrainingMode.AEROBIC),
        )
        assertEquals(StatsTrainingMode.AEROBIC, reordered.first().mode)
        assertEquals(false, reordered.first { it.mode == StatsTrainingMode.DIET }.isVisible)
        assertEquals(StatsTrainingMode.entries.toSet(), reordered.map { it.mode }.toSet())
    }
}
