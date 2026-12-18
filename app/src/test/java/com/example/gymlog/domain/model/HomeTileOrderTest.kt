package com.example.gymlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTileOrderTest {
    @Test
    fun defaultOrderContainsAllSixStableTiles() {
        assertEquals(
            listOf(
                HomeTile.TODAY_WORKOUT,
                HomeTile.MONTHLY_CHALLENGE,
                HomeTile.ACHIEVEMENT_SUMMARY,
                HomeTile.DIET,
                HomeTile.AEROBIC,
                HomeTile.WEIGHT,
            ),
            HomeTile.DEFAULT_ORDER,
        )
        assertEquals(HomeTile.entries.size, HomeTile.DEFAULT_ORDER.toSet().size)
    }

    @Test
    fun normalizationRemovesDuplicatesAndAppendsMissingTilesAtTheEnd() {
        val saved = listOf(HomeTile.WEIGHT, HomeTile.DIET, HomeTile.WEIGHT)
        assertEquals(
            listOf(
                HomeTile.WEIGHT,
                HomeTile.DIET,
                HomeTile.TODAY_WORKOUT,
                HomeTile.MONTHLY_CHALLENGE,
                HomeTile.ACHIEVEMENT_SUMMARY,
                HomeTile.AEROBIC,
            ),
            normalizeHomeTileOrder(saved),
        )
        assertEquals(HomeTile.DEFAULT_ORDER, normalizeHomeTileOrder(emptyList()))
        assertEquals(HomeTile.DEFAULT_ORDER, normalizeHomeTileOrder(HomeTile.DEFAULT_ORDER))
    }

    @Test
    fun movingDownInsertsAfterTargetAndMovingUpInsertsBeforeTarget() {
        val down = moveHomeTile(HomeTile.DEFAULT_ORDER, HomeTile.TODAY_WORKOUT, HomeTile.DIET)
        assertEquals(
            listOf(
                HomeTile.MONTHLY_CHALLENGE,
                HomeTile.ACHIEVEMENT_SUMMARY,
                HomeTile.DIET,
                HomeTile.TODAY_WORKOUT,
                HomeTile.AEROBIC,
                HomeTile.WEIGHT,
            ),
            down,
        )

        val up = moveHomeTile(HomeTile.DEFAULT_ORDER, HomeTile.AEROBIC, HomeTile.ACHIEVEMENT_SUMMARY)
        assertEquals(
            listOf(
                HomeTile.TODAY_WORKOUT,
                HomeTile.MONTHLY_CHALLENGE,
                HomeTile.AEROBIC,
                HomeTile.ACHIEVEMENT_SUMMARY,
                HomeTile.DIET,
                HomeTile.WEIGHT,
            ),
            up,
        )
    }

    @Test
    fun movingSameOrIncompleteOrderNeverLosesOrDuplicatesTiles() {
        assertEquals(HomeTile.DEFAULT_ORDER, moveHomeTile(HomeTile.DEFAULT_ORDER, HomeTile.WEIGHT, HomeTile.WEIGHT))
        val fromPartial = moveHomeTile(listOf(HomeTile.WEIGHT), HomeTile.WEIGHT, HomeTile.TODAY_WORKOUT)
        assertEquals(HomeTile.entries.size, fromPartial.size)
        assertEquals(HomeTile.entries.toSet(), fromPartial.toSet())
        assertEquals(HomeTile.TODAY_WORKOUT, fromPartial[0])
        assertEquals(HomeTile.WEIGHT, fromPartial[1])
        assertTrue(fromPartial.all { it in HomeTile.entries })
        assertNotEquals(HomeTile.DEFAULT_ORDER, fromPartial)
    }
}
