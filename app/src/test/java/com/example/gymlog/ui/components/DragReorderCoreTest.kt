package com.example.gymlog.ui.components

import com.example.gymlog.domain.model.HomeTile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DragReorderCoreTest {
    private fun coreWith(
        order: List<String>,
        sizes: Map<String, Float>,
        spacing: Float = 0f,
    ): DragReorderCore<String> {
        val core = DragReorderCore<String>()
        sizes.forEach { (key, size) -> core.recordSize(key, size) }
        assertTrue(core.start(order.first(), order, spacing))
        return core
    }

    @Test
    fun swapHappensOnlyAfterCrossingNeighborCenterUsingMeasuredSize() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", listOf("A", "B", "C"), spacingPx = 10f))

        // 被拖项中心 = offset + 50；B 的中心阈值 = 100 + 10 + 200 * 0.5 = 210。
        assertFalse(core.drag(160f))
        assertEquals(listOf("A", "B", "C"), core.workingOrder)
        assertEquals(160f, core.offsetPx, 0.001f)

        // 刚越过中心 1px 即交换，并从累计偏移中扣减 B 的实际高度 + 间距。
        assertTrue(core.drag(1f))
        assertEquals(listOf("B", "A", "C"), core.workingOrder)
        assertEquals(1, core.draggingIndex)
        assertEquals(161f - 210f, core.offsetPx, 0.001f)
    }

    @Test
    fun forwardSwapKeepsVisualPositionContinuousWithVariableHeights() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", listOf("A", "B", "C"), spacingPx = 10f))
        core.drag(161f)
        // 交换前：A 槽位起点 0，视觉起点 0 + 161 = 161；
        // 交换后：A 槽位起点 = B 高度 200 + 间距 10 = 210，视觉起点 210 + (-49) = 161。
        val visualAfter = 210f + core.offsetPx
        assertEquals(161f, visualAfter, 0.001f)
    }

    @Test
    fun backwardSwapAddsActualPrevSizeAndKeepsVisualContinuous() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("C", listOf("A", "B", "C"), spacingPx = 10f))
        // C 原槽位起点 = 100 + 10 + 200 + 10 = 320，先向下拖出 -1000 的视觉起点 = -680。
        assertTrue(core.drag(-1000f))
        assertEquals(listOf("C", "A", "B"), core.workingOrder)
        assertEquals(0, core.draggingIndex)
        // 越过 B：+200+10；再越过 A：+100+10 → -1000 + 210 + 110 = -680，停在新槽位起点 0 的 -680。
        assertEquals(-680f, core.offsetPx, 0.001f)
        assertEquals(-680f, 0f + core.offsetPx, 0.001f)
    }

    @Test
    fun fastDragAcrossMultipleNeighborsMergesSwapsInSingleCall() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", listOf("A", "B", "C"), spacingPx = 10f))
        assertTrue(core.drag(5000f))
        // 一次快速拖动连续跨过 B、C，最终停到末尾且不重复、不丢项。
        assertEquals(listOf("B", "C", "A"), core.workingOrder)
        assertEquals(2, core.draggingIndex)
        assertEquals(listOf("B", "C", "A"), core.workingOrder.distinct())

        val finished = core.finish()
        assertEquals(listOf("B", "C", "A"), finished)
        assertFalse(core.isDragging)
        assertEquals(0f, core.offsetPx, 0.001f)
    }

    @Test
    fun draggingBeyondListBoundsNeverMovesOutOfBoundsOrLosesItems() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", listOf("A", "B", "C"), spacingPx = 10f))
        // 首项继续向上拖：不交换、不越界，仅累计偏移。
        assertFalse(core.drag(-500f))
        assertEquals(0, core.draggingIndex)
        assertEquals(listOf("A", "B", "C"), core.workingOrder)
        assertNull(core.finish())

        assertTrue(core.start("C", listOf("A", "B", "C"), spacingPx = 10f))
        // 末项继续向下拖：已在末尾不交换、不越界。
        assertFalse(core.drag(1000f))
        assertEquals(2, core.draggingIndex)
        assertNull(core.finish())
    }

    @Test
    fun unmeasuredNeighborBlocksSwapSafelyUntilSizeIsRecorded() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        assertTrue(core.start("A", listOf("A", "B", "C"), spacingPx = 10f))
        assertFalse(core.drag(1000f))
        assertEquals(listOf("A", "B", "C"), core.workingOrder)
        assertEquals(1000f, core.offsetPx, 0.001f)

        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.drag(0f))
        assertEquals(listOf("B", "C", "A"), core.workingOrder)
        assertEquals(1000f - 210f - 310f, core.offsetPx, 0.001f)

        // 被拖项自身未测量时不能开始拖拽；未知 key 也不能开始。
        val another = DragReorderCore<String>()
        another.recordSize("A", 100f)
        assertFalse(another.start("B", listOf("A", "B")))
        assertFalse(another.start("X", listOf("A", "B")))
        assertFalse(another.start("B", listOf("A", "B")))
    }

    @Test
    fun recordSizeIgnoresInvalidMeasurements() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 0f)
        core.recordSize("A", -10f)
        core.recordSize("A", Float.NaN)
        assertNull(core.sizeOf("A"))
        core.recordSize("A", 120f)
        core.recordSize("A", 0f)
        assertEquals(120f, core.sizeOf("A") ?: 0f, 0.001f)
    }

    @Test
    fun scrollCompensatesOffsetAndTriggersSwap() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", listOf("A", "B", "C"), spacingPx = 10f))
        assertFalse(core.scroll(0f))
        assertFalse(core.scroll(160f))
        assertEquals(160f, core.offsetPx, 0.001f)
        assertTrue(core.scroll(1f))
        assertEquals(listOf("B", "A", "C"), core.workingOrder)
        assertEquals(161f - 210f, core.offsetPx, 0.001f)
    }

    @Test
    fun finishReturnsNewOrderOnlyWhenChangedAndResetsDraggingState() {
        val ordered = listOf("A", "B", "C")
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", ordered, spacingPx = 10f))
        assertFalse(core.drag(20f))
        assertNull(core.finish())
        assertFalse(core.isDragging)
        assertEquals(0f, core.offsetPx, 0.001f)
        assertFalse(core.drag(50f))

        assertTrue(core.start("A", ordered, spacingPx = 10f))
        assertTrue(core.drag(200f))
        assertEquals(listOf("B", "A", "C"), core.finish())
        assertFalse(core.isDragging)
        assertNull(core.finish())
    }

    @Test
    fun cancelDropsDraftOrderAndAllowsNextDrag() {
        val ordered = listOf("A", "B", "C")
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        core.recordSize("C", 300f)
        assertTrue(core.start("A", ordered, spacingPx = 10f))
        assertTrue(core.drag(200f))
        core.cancel()
        assertFalse(core.isDragging)
        assertNull(core.draggingKey)
        assertEquals(0f, core.offsetPx, 0.001f)
        assertTrue(core.start("A", ordered, spacingPx = 10f))
        assertEquals(ordered, core.workingOrder)
        assertFalse(core.start("B", ordered))
    }

    @Test
    fun swapFractionControlsHowFarPastNeighborStartIsRequired() {
        val core = DragReorderCore<String>()
        core.recordSize("A", 100f)
        core.recordSize("B", 200f)
        assertTrue(core.start("A", listOf("A", "B"), spacingPx = 10f))
        // fraction=0.3：阈值 = 100 + 10 + 60 = 170；A 中心 = offset + 50，需 offset > 120。
        assertFalse(core.drag(120f, swapFraction = 0.3f))
        assertTrue(core.drag(1f, swapFraction = 0.3f))
        assertEquals(listOf("B", "A"), core.workingOrder)
    }

    @Test
    fun normalizeOrderKeepsSavedOrderIgnoresUnknownAndAppendsMissing() {
        val canonical = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("c", "a", "b", "d"),
            normalizeOrder(canonical, listOf("c", "x", "c", "a")),
        )
        assertEquals(canonical, normalizeOrder(canonical, emptyList()))
        assertEquals(canonical, normalizeOrder(canonical, listOf("x", "y")))
    }

    @Test
    fun savedOrderMapsToSequentialPositionsWithoutLosingAnyTile() {
        val saved = normalizeOrder(
            HomeTile.DEFAULT_ORDER,
            listOf(HomeTile.WEIGHT, HomeTile.DIET, HomeTile.WEIGHT, HomeTile.AEROBIC),
        )
        // 模拟 Repository 持久化映射：ID → 连续 position。
        val rows = saved.mapIndexed { position, tile -> tile.name to position }
        assertEquals(HomeTile.entries.size, rows.size)
        assertEquals(HomeTile.entries.map { it.name }.toSet(), rows.map { it.first }.toSet())
        assertEquals((0 until HomeTile.entries.size).toList(), rows.map { it.second })
        assertEquals(
            listOf(HomeTile.WEIGHT, HomeTile.DIET, HomeTile.AEROBIC),
            saved.take(3),
        )
        assertEquals(
            HomeTile.DEFAULT_ORDER.filter { it !in setOf(HomeTile.WEIGHT, HomeTile.DIET, HomeTile.AEROBIC) },
            saved.drop(3),
        )
    }
}
