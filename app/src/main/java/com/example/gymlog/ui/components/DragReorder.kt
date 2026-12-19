package com.example.gymlog.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

enum class DragAxis { VERTICAL, HORIZONTAL }

/**
 * 顺序数据只表示 ID 先后，不充当数据源：
 * - canonical（全量清单）决定有哪些项；
 * - saved 只决定相对先后：去重后按 saved 排列，saved 里缺失的项追加到末尾，未知项忽略；
 * - 因此顺序列表不完整、重复或含旧 ID 时永远不会丢项、不会重复。
 */
fun <K : Any> normalizeOrder(canonical: List<K>, saved: List<K>): List<K> {
    val known = saved.distinct().filter { it in canonical }
    val missing = canonical.filter { it !in known }
    return known + missing
}

/**
 * 通用拖拽排序核心（纯 Kotlin，可 JVM 单测）：
 * - order 是当前显示顺序，拖动中交换会实时改动它；调用方按它布局即可实时让位；
 * - offsetPx 是被拖项相对“它当前槽位起点”的累计位移；发生交换时从累计偏移中扣减/补上被交换项的实际尺寸，
 *   保证手指下的视觉位置连续、不跳变；
 * - 拖过邻居中心（[swapFraction]=0.5 即 50%）才交换，支持一次快速拖动连续跨过多个邻居；
 * - 邻居高度/宽度必须来自实际测量（[recordSize]）；未测量的邻居不交换，安全等待下一帧测量或拖动。
 */
class DragReorderCore<K : Any> {
    private val itemSizesPx = mutableMapOf<K, Float>()
    private var initialOrder: List<K> = emptyList()
    private var orderInternal: MutableList<K> = mutableListOf()
    private var draggingKeyInternal: K? = null
    private var draggingIndexInternal: Int = -1
    private var offsetInternal: Float = 0f
    private var dragSizePx: Float = 0f
    private var spacingPx: Float = 0f

    val draggingKey: K? get() = draggingKeyInternal
    val draggingIndex: Int get() = draggingIndexInternal
    val offsetPx: Float get() = offsetInternal
    val workingOrder: List<K> get() = orderInternal
    val isDragging: Boolean get() = draggingKeyInternal != null
    val draggedSizePx: Float get() = dragSizePx

    fun recordSize(key: K, mainAxisSizePx: Float) {
        if (mainAxisSizePx > 0f && mainAxisSizePx.isFinite()) {
            itemSizesPx[key] = mainAxisSizePx
        }
    }

    fun sizeOf(key: K): Float? = itemSizesPx[key]?.takeIf { it > 0f }

    fun start(key: K, items: List<K>, spacingPx: Float = 0f): Boolean {
        if (draggingKeyInternal != null) return false
        val startIndex = items.indexOf(key)
        if (startIndex < 0) return false
        val size = itemSizesPx[key]?.takeIf { it > 0f } ?: return false
        draggingKeyInternal = key
        initialOrder = items.toList()
        orderInternal = items.toMutableList()
        draggingIndexInternal = startIndex
        offsetInternal = 0f
        dragSizePx = size
        this.spacingPx = spacingPx.coerceAtLeast(0f)
        return true
    }

    /** 手指/指针沿主轴移动 deltaPx（正方向：向下/向右）。返回本次是否发生了交换。 */
    fun drag(deltaPx: Float, swapFraction: Float = 0.5f): Boolean {
        if (draggingKeyInternal == null || !deltaPx.isFinite()) return false
        offsetInternal += deltaPx
        return resolveSwaps(swapFraction)
    }

    /**
     * 容器自身滚动 consumedPx（内容向左/向上滚动为正）时补偿累计偏移：
     * 槽位随内容移动了多少，累计偏移就反向扣回多少，视觉上被拖项仍停在手指下。
     */
    fun scroll(consumedPx: Float, swapFraction: Float = 0.5f): Boolean {
        if (draggingKeyInternal == null || consumedPx == 0f || !consumedPx.isFinite()) return false
        offsetInternal += consumedPx
        return resolveSwaps(swapFraction)
    }

    /** 结束拖拽：顺序有变化时返回完整新顺序，否则返回 null；无论是否变化都会清理拖动状态。 */
    fun finish(): List<K>? {
        if (draggingKeyInternal == null) return null
        val result = orderInternal.toList()
        val changed = result != initialOrder
        reset()
        return if (changed) result else null
    }

    fun cancel() {
        reset()
    }

    private fun reset() {
        draggingKeyInternal = null
        draggingIndexInternal = -1
        offsetInternal = 0f
        dragSizePx = 0f
        spacingPx = 0f
        initialOrder = emptyList()
        orderInternal = mutableListOf()
    }

    private fun resolveSwaps(swapFraction: Float): Boolean {
        val fraction = swapFraction.coerceIn(0f, 1f)
        var changed = false
        var guard = 0
        while (guard++ < 64) {
            val index = draggingIndexInternal
            if (index < 0) break
            val draggedCenter = offsetInternal + dragSizePx / 2f
            val moved = when {
                offsetInternal > 0f -> resolveForwardSwap(index, draggedCenter, fraction)
                offsetInternal < 0f -> resolveBackwardSwap(index, draggedCenter, fraction)
                else -> false
            }
            if (!moved) break
            changed = true
        }
        return changed
    }

    private fun resolveForwardSwap(index: Int, draggedCenter: Float, fraction: Float): Boolean {
        val nextIndex = index + 1
        if (nextIndex > orderInternal.lastIndex) return false
        val nextKey = orderInternal[nextIndex]
        val nextSize = itemSizesPx[nextKey]?.takeIf { it > 0f } ?: return false
        // 相对被拖项当前槽位起点：邻居起点 = dragSize + spacing，中心阈值 = 起点 + nextSize * fraction。
        val nextCenter = dragSizePx + spacingPx + nextSize * fraction
        if (draggedCenter <= nextCenter) return false
        val key = orderInternal.removeAt(index)
        orderInternal.add(nextIndex, key)
        draggingIndexInternal = nextIndex
        // 新槽位向后移动了 nextSize + spacing，累计偏移扣回同等距离以保持视觉位置连续。
        offsetInternal -= nextSize + spacingPx
        return true
    }

    private fun resolveBackwardSwap(index: Int, draggedCenter: Float, fraction: Float): Boolean {
        val prevIndex = index - 1
        if (prevIndex < 0) return false
        val prevKey = orderInternal[prevIndex]
        val prevSize = itemSizesPx[prevKey]?.takeIf { it > 0f } ?: return false
        // 相对被拖项当前槽位起点：前邻居占 [-(spacing + prevSize), -spacing]，中心阈值 = -(spacing + prevSize * fraction)。
        val prevCenter = -(spacingPx + prevSize * fraction)
        if (draggedCenter >= prevCenter) return false
        val key = orderInternal.removeAt(index)
        orderInternal.add(prevIndex, key)
        draggingIndexInternal = prevIndex
        // 新槽位向前移动了 prevSize + spacing，累计偏移补上同等距离以保持视觉位置连续。
        offsetInternal += prevSize + spacingPx
        return true
    }
}

/**
 * Compose 侧唯一拖拽状态（主页磁贴、统计顶部分类共用）：
 * - 拖动中 [displayOrder] 返回实时工作顺序；松手后保留 [releasedOrder] 直到 UiState 追上，避免回弹；
 * - 不直接访问数据库，顺序持久化由宿主 ViewModel/Repository 完成；
 * - 拖动期间记录点击抑制 key，宿主据此拦截卡片/分类原点击。
 */
@Stable
class DragReorderState<K : Any>(val axis: DragAxis) {
    private val core = DragReorderCore<K>()

    var draggingKey by mutableStateOf<K?>(null)
        private set
    var draggingIndex by mutableIntStateOf(-1)
        private set
    var dragOffsetPx by mutableFloatStateOf(0f)
        private set
    var suppressClickKey by mutableStateOf<K?>(null)
        private set

    /** 手指在 root 坐标系中的主轴位置，供宿主做边缘自动滚动判断。 */
    var pointerMainAxisPx by mutableFloatStateOf(0f)
        private set

    /** 松手后等待外部 UiState 追上的乐观顺序；null 表示无需兜底。 */
    var releasedOrder by mutableStateOf<List<K>?>(null)
        private set

    private var workingOrder by mutableStateOf<List<K>>(emptyList())

    fun recordSize(key: K, mainAxisSizePx: Float) = core.recordSize(key, mainAxisSizePx)

    val draggedSizePx: Float get() = core.draggedSizePx

    fun startDrag(key: K, items: List<K>, spacingPx: Float = 0f): Boolean {
        val started = core.start(key, items, spacingPx)
        if (started) {
            draggingKey = key
            draggingIndex = core.draggingIndex
            dragOffsetPx = core.offsetPx
            workingOrder = core.workingOrder.toList()
            releasedOrder = null
            suppressClickKey = key
        }
        return started
    }

    fun updatePointerMainAxis(px: Float) {
        pointerMainAxisPx = px
    }

    fun dragBy(deltaPx: Float, swapFraction: Float = 0.5f): Boolean {
        if (!core.isDragging) return false
        val swapped = core.drag(deltaPx, swapFraction)
        dragOffsetPx = core.offsetPx
        if (swapped) {
            draggingIndex = core.draggingIndex
            workingOrder = core.workingOrder.toList()
        }
        return swapped
    }

    fun onContainerScrolled(consumedPx: Float, swapFraction: Float = 0.5f): Boolean {
        if (!core.isDragging) return false
        val swapped = core.scroll(consumedPx, swapFraction)
        dragOffsetPx = core.offsetPx
        if (swapped) {
            draggingIndex = core.draggingIndex
            workingOrder = core.workingOrder.toList()
        }
        return swapped
    }

    /** 结束拖拽并返回完整新顺序（未变化返回 null）；点击抑制保留到宿主在短暂延迟后清理。 */
    fun finishDrag(): List<K>? {
        val result = core.finish()
        draggingKey = null
        draggingIndex = -1
        dragOffsetPx = 0f
        workingOrder = emptyList()
        releasedOrder = result
        return result
    }

    fun cancelDrag() {
        core.cancel()
        draggingKey = null
        draggingIndex = -1
        dragOffsetPx = 0f
        workingOrder = emptyList()
    }

    /** 渲染顺序：拖动中用实时工作顺序；松手后若 UiState 尚未追上，先显示乐观新顺序避免闪回。 */
    fun displayOrder(fallback: List<K>): List<K> {
        if (draggingKey != null) return workingOrder.ifEmpty { fallback }
        val released = releasedOrder
        return if (released != null && released != fallback) released else fallback
    }

    fun acknowledgeOrder(fallback: List<K>) {
        if (releasedOrder == fallback) releasedOrder = null
    }

    fun clearReleasedOrder() {
        releasedOrder = null
    }

    fun isClickSuppressed(key: K): Boolean = suppressClickKey == key

    fun clearClickSuppression(key: K) {
        if (suppressClickKey == key) suppressClickKey = null
    }
}

/**
 * 拖拽排序的统一顺序入口：UiState 追上乐观顺序后清除兜底；超时未追上则回退到 UiState 真实顺序。
 */
@Composable
fun <K : Any> rememberDragDisplayOrder(
    state: DragReorderState<K>,
    fallback: List<K>,
): List<K> {
    LaunchedEffect(fallback) { state.acknowledgeOrder(fallback) }
    val released = state.releasedOrder
    LaunchedEffect(released) {
        if (released != null) {
            delay(1_500)
            if (state.releasedOrder == released) state.clearReleasedOrder()
        }
    }
    return state.displayOrder(fallback)
}

/**
 * 通用实时拖拽排序修饰符（主页磁贴与统计分类共用，不依赖具体布局容器，但要求宿主以全量非回收方式渲染所有项）：
 * - 长按 [longPressMillis]（默认 420ms）后进入拖拽，触发 [onLongPressStart]（宿主可做触感）；
 * - 拖动时被拖项由 graphicsLayer 平移 + zIndex 抬高，绝对跟手；交换时核心按实际测量尺寸补偿偏移；
 * - 其他项索引变化时用 240ms FastOutSlowIn 受控 tween 平滑让位；被拖项自身不做让位动画，避免被重排拉扯；
 * - 未到长按时长就松手：若提供 [onTap] 则回调（统计分类点击切换）；否则不消费事件，由卡片子组件处理点击；
 * - 被滚动/翻页手势取消时不触发点击也不进入拖拽；拖动中消费指针事件禁止原点击，并写入点击抑制 key。
 */
@Composable
fun <K : Any> Modifier.dragReorderItem(
    key: K,
    state: DragReorderState<K>,
    items: List<K>,
    index: Int,
    spacingPx: Float = 0f,
    longPressMillis: Long = 420L,
    enabled: Boolean = true,
    swapFraction: Float = 0.5f,
    scaleWhileDragging: Float = 1.02f,
    shadowElevationWhileDragging: Float = 18f,
    shape: Shape = RoundedCornerShape(20.dp),
    onLongPressStart: () -> Unit = {},
    onTap: (() -> Unit)? = null,
    onCommit: (List<K>) -> Unit = {},
): Modifier {
    val axis = state.axis
    val currentItems by rememberUpdatedState(items)
    val currentSpacing by rememberUpdatedState(spacingPx)
    val currentSwapFraction by rememberUpdatedState(swapFraction)
    val currentOnLongPressStart by rememberUpdatedState(onLongPressStart)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnCommit by rememberUpdatedState(onCommit)
    val coordinatesState = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val isDragging = state.draggingKey == key

    // 让位动画：只有非被拖项在索引变化时滑回新槽位；被拖项始终由 dragOffsetPx 跟手。
    val shift = remember(key, state) { Animatable(0f) }
    var previousIndex by remember(key, state) { mutableIntStateOf(index) }
    LaunchedEffect(key, state, index) {
        val prev = previousIndex
        previousIndex = index
        if (prev == index) return@LaunchedEffect
        if (state.draggingKey == key) {
            shift.snapTo(0f)
            return@LaunchedEffect
        }
        val draggedSize = state.draggedSizePx
        if (draggedSize <= 0f) return@LaunchedEffect
        val delta = (prev - index) * (draggedSize + currentSpacing)
        // 上一次让位动画未结束时从当前视觉位置继续，快速连续换位不跳变。
        val start = if (shift.isRunning) shift.value + delta else delta
        shift.snapTo(start)
        shift.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
    }

    return this
        .onGloballyPositioned { coordinates ->
            coordinatesState.value = coordinates
        }
        .onSizeChanged { size ->
            val mainAxis = if (axis == DragAxis.VERTICAL) size.height else size.width
            state.recordSize(key, mainAxis.toFloat())
        }
        .zIndex(if (isDragging) 2f else 0f)
        // pointerInput 必须在 graphicsLayer 外层：change.position 才不会被自身平移影响，避免位移反馈回弹。
        .pointerInput(key, state, axis, longPressMillis, enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var releasedOrCancelled = false
                val upChange = withTimeoutOrNull(longPressMillis.coerceAtLeast(0L)) {
                    val result = waitForUpOrCancellation()
                    releasedOrCancelled = true
                    result
                }
                if (releasedOrCancelled) {
                    if (upChange != null && !upChange.isConsumed && currentOnTap != null) {
                        upChange.consume()
                        currentOnTap?.invoke()
                    }
                    return@awaitEachGesture
                }
                val downRoot = coordinatesState.value?.localToRoot(down.position) ?: return@awaitEachGesture
                if (!state.startDrag(key, currentItems, currentSpacing)) return@awaitEachGesture
                val mainAxisOf: (androidx.compose.ui.geometry.Offset) -> Float = {
                    if (axis == DragAxis.VERTICAL) it.y else it.x
                }
                state.updatePointerMainAxis(mainAxisOf(downRoot))
                currentOnLongPressStart()
                var lastRoot = downRoot
                var finished = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            val newOrder = state.finishDrag()
                            finished = true
                            if (newOrder != null) currentOnCommit(newOrder)
                            break
                        }
                        val coordinates = coordinatesState.value ?: continue
                        val root = coordinates.localToRoot(change.position)
                        state.updatePointerMainAxis(mainAxisOf(root))
                        val delta = mainAxisOf(root) - mainAxisOf(lastRoot)
                        if (delta != 0f) {
                            change.consume()
                            state.dragBy(delta, currentSwapFraction)
                        }
                        lastRoot = root
                    }
                } finally {
                    if (!finished) state.cancelDrag()
                }
            }
        }
        .graphicsLayer {
            if (state.draggingKey == key) {
                when (axis) {
                    DragAxis.VERTICAL -> translationY = state.dragOffsetPx
                    DragAxis.HORIZONTAL -> translationX = state.dragOffsetPx
                }
                scaleX = scaleWhileDragging
                scaleY = scaleWhileDragging
                shadowElevation = shadowElevationWhileDragging
                this.shape = shape
                clip = false
            } else {
                when (axis) {
                    DragAxis.VERTICAL -> translationY = shift.value
                    DragAxis.HORIZONTAL -> translationX = shift.value
                }
            }
        }
}
