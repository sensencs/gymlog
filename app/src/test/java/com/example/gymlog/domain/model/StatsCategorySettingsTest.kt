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
    fun resolveVisibleOrderAppendsNewVisibleCategoriesAtEndAndNeverDropsItems() {
        val settings = listOf(
            StatsCategorySetting(StatsTrainingMode.AEROBIC, sortOrder = 0, isVisible = true),
            StatsCategorySetting(StatsTrainingMode.DIET, sortOrder = 1, isVisible = false),
        )
        val visible = resolveVisibleCategoryOrder(settings)
        // 未持久化的分类按默认设置补齐并可见，排在已保存项之后；隐藏的分类不进入可见列表但设置仍保留。
        assertEquals(
            listOf(StatsTrainingMode.AEROBIC) + StatsTrainingMode.entries.filter {
                it != StatsTrainingMode.AEROBIC && it != StatsTrainingMode.DIET
            },
            visible,
        )
        assertEquals(StatsTrainingMode.entries.toSet() - setOf(StatsTrainingMode.DIET), visible.toSet())
    }

    @Test
    fun resolveVisibleOrderUsesOptimisticOnlyWhenItCoversSameVisibleSet() {
        val settings = StatsTrainingMode.entries.mapIndexed { index, mode ->
            StatsCategorySetting(mode, sortOrder = index, isVisible = mode != StatsTrainingMode.BODYWEIGHT)
        }
        val persisted = resolveVisibleCategoryOrder(settings)
        val optimistic = persisted.reversed()
        assertEquals(optimistic, resolveVisibleCategoryOrder(settings, optimistic))

        // 缺少任意一个可见分类（例如只提交了部分 ID）时回退到完整持久化顺序，绝不少显示分类。
        assertEquals(persisted, resolveVisibleCategoryOrder(settings, optimistic.drop(1)))
        // 混入隐藏分类或重复项时忽略它们；只要可见集合仍完整覆盖，就采用该顺序。
        assertEquals(
            optimistic,
            resolveVisibleCategoryOrder(settings, optimistic + StatsTrainingMode.BODYWEIGHT + optimistic.first()),
        )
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
