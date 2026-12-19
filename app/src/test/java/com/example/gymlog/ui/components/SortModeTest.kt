package com.example.gymlog.ui.components

import com.example.gymlog.domain.model.HomeTile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SortModeTest {
    @Test
    fun normalizeOrderKeepsSavedOrderIgnoresUnknownAndAppendsMissingAtEnd() {
        val canonical = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("c", "a", "b", "d"),
            normalizeOrder(canonical, listOf("c", "x", "c", "a")),
        )
        assertEquals(canonical, normalizeOrder(canonical, emptyList()))
        assertEquals(canonical, normalizeOrder(canonical, listOf("x", "y")))
    }

    @Test
    fun normalizeOrderNeverLosesOrDuplicatesAnyCanonicalItem() {
        val canonical = HomeTile.DEFAULT_ORDER
        val result = normalizeOrder(canonical, listOf(HomeTile.WEIGHT, HomeTile.DIET, HomeTile.WEIGHT))
        assertEquals(canonical.toSet(), result.toSet())
        assertEquals(canonical.size, result.size)
        assertEquals(listOf(HomeTile.WEIGHT, HomeTile.DIET), result.take(2))
        assertEquals(
            listOf(HomeTile.TODAY_WORKOUT, HomeTile.MONTHLY_CHALLENGE, HomeTile.ACHIEVEMENT_SUMMARY, HomeTile.AEROBIC),
            result.drop(2),
        )
    }

    @Test
    fun moveOrderItemMovesOneStepAndIgnoresInvalidMoves() {
        val order = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), moveOrderItem(order, "a", +1))
        assertEquals(listOf("a", "c", "b"), moveOrderItem(order, "b", +1))
        assertEquals(listOf("a", "b", "c"), moveOrderItem(order, "a", -1))
        assertEquals(listOf("a", "b", "c"), moveOrderItem(order, "c", +1))
        assertEquals(order, moveOrderItem(order, "missing", +1))
        assertEquals(order, moveOrderItem(order, "b", 0))
    }

    @Test
    fun sortDraftMoveThenSaveReturnsNormalizedCompleteOrderAndCancelDiscards() {
        val canonical = listOf("a", "b", "c", "d")
        val state = SortModeState<String>()
        assertFalse(state.active)
        assertNull(state.finish(canonical))

        state.enter(listOf("c", "a"), canonical)
        assertTrue(state.active)
        assertEquals(listOf("c", "a", "b", "d"), state.displayOrder(canonical))

        assertTrue(state.move("d", -1, canonical))
        assertEquals(listOf("c", "a", "d", "b"), state.displayOrder(canonical))

        val saved = state.finish(canonical)
        assertEquals(listOf("c", "a", "d", "b"), saved)
        assertFalse(state.active)

        state.enter(saved.orEmpty(), canonical)
        assertTrue(state.move("c", +1, canonical))
        state.cancel()
        assertFalse(state.active)
        assertEquals(canonical, state.displayOrder(canonical))
    }

    @Test
    fun sortDraftMoveOnlyReordersVisibleCanonicalItems() {
        val visible = listOf("a", "b", "c")
        val state = SortModeState<String>()
        state.enter(listOf("c", "a", "b"), visible)
        // 草稿里含已隐藏/不存在的项时也不会显示，更不会顶替可见项的位置
        state.move("c", +1, visible)
        assertEquals(listOf("a", "c", "b"), state.displayOrder(visible))
        assertEquals(visible.size, state.displayOrder(visible).size)
        assertEquals(visible.toSet(), state.displayOrder(visible).toSet())
    }
}
