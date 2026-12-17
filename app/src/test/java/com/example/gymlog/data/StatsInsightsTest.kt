package com.example.gymlog.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsInsightsTest {
    private fun aggregate(
        volume: Double,
        days: Int,
        periodDays: Int,
    ) = PeriodAggregate(
        totalVolume = volume,
        trainingDays = days,
        dailyAverageVolume = if (periodDays > 0) volume / periodDays else 0.0,
    )

    @Test
    fun insightTitleAdaptsToEmptyBuildingAndCapacityGrowth() {
        assertTrue(
            StatsInsightBuilder.build(aggregate(0.0, 0, 7), aggregate(0.0, 0, 7))
                .contains("还没有训练记录"),
        )
        assertTrue(
            StatsInsightBuilder.build(aggregate(700.0, 2, 7), aggregate(0.0, 0, 7))
                .contains("开始积累"),
        )
        assertTrue(
            StatsInsightBuilder.build(aggregate(1500.0, 3, 7), aggregate(1400.0, 2, 7))
                .contains("更密集"),
        )
    }

    @Test
    fun muscleClassifierSplitsLargeSmallAndMapsRegions() {
        val groups = listOf(
            MuscleGroupCount("胸肌", 8),
            MuscleGroupCount("肱二头肌", 3),
            MuscleGroupCount("大腿", 5),
            MuscleGroupCount("未分类", 1),
        )
        val (large, small) = StatsMuscleClassifier.splitLargeSmall(groups)
        assertEquals(listOf("胸肌", "大腿"), large.map { it.label })
        assertEquals(listOf("肱二头肌", "未分类"), small.map { it.label })
        assertTrue(StatsMuscleClassifier.isLarge("背部"))
        assertFalse(StatsMuscleClassifier.isLarge("小腿肌"))
        assertEquals(StatsMuscleRegion.CHEST, StatsMuscleClassifier.regionFor("胸肌"))
        assertEquals(StatsMuscleRegion.BACK, StatsMuscleClassifier.regionFor("背阔肌"))
        assertEquals(StatsMuscleRegion.CALVES, StatsMuscleClassifier.regionFor("小腿肌"))
        assertEquals(null, StatsMuscleClassifier.regionFor("心血管系统"))
    }
}
