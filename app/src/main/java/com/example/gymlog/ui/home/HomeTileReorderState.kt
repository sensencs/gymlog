package com.example.gymlog.ui.home

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.gymlog.domain.model.HomeTile

private const val HOME_TILE_KEY_PREFIX = "home-tile:"

internal fun HomeTile.lazyListKey(): String = HOME_TILE_KEY_PREFIX + name

private fun tileFromLazyKey(key: Any?): HomeTile? =
    (key as? String)
        ?.takeIf { it.startsWith(HOME_TILE_KEY_PREFIX) }
        ?.removePrefix(HOME_TILE_KEY_PREFIX)
        ?.let { name -> HomeTile.entries.firstOrNull { it.name == name } }

/**
 * 主页磁贴排序的唯一拖拽状态：
 * - 卡片本体不处理排序手势，由 HomeScreen 的统一 tile host 套 [homeTileReorderable]；
 * - 拖动时卡片跟随手指平移，目标磁贴高亮；松手才提交顺序（避免每帧写库）；
 * - 长按后保留短暂的点击抑制窗口，保证长按不会触发卡片原点击跳转。
 */
@Stable
class HomeTileReorderState(
    private val listState: LazyListState,
    private val onMove: (HomeTile, HomeTile) -> Unit,
) {
    var draggingTile by mutableStateOf<HomeTile?>(null)
        private set
    var targetTile by mutableStateOf<HomeTile?>(null)
        private set
    var dragOffsetY by mutableFloatStateOf(0f)
        private set
    var suppressClickTile by mutableStateOf<HomeTile?>(null)
        private set

    private var initialOffset = 0
    private var initialSize = 0

    fun onDragStart(tile: HomeTile) {
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == tile.lazyListKey() } ?: return
        draggingTile = tile
        targetTile = tile
        dragOffsetY = 0f
        initialOffset = item.offset
        initialSize = item.size
        suppressClickTile = tile
    }

    fun onDrag(dragAmount: Float) {
        val tile = draggingTile ?: return
        dragOffsetY += dragAmount
        targetTile = targetTileFor(tile) ?: targetTile
    }

    /** 自动滚动后修正拖拽位移，保持卡片仍跟随手指。 */
    fun onListScrolled(consumedPx: Float) {
        if (draggingTile == null || consumedPx == 0f) return
        dragOffsetY += consumedPx
        targetTile = draggingTile?.let(::targetTileFor) ?: targetTile
    }

    fun onDragEnd() {
        val from = draggingTile
        val to = targetTile
        resetDrag()
        if (from != null && to != null && from != to) {
            onMove(from, to)
        }
    }

    fun onDragCancel() {
        resetDrag()
    }

    fun isClickSuppressed(tile: HomeTile): Boolean = suppressClickTile == tile

    fun clearClickSuppression(tile: HomeTile) {
        if (suppressClickTile == tile) suppressClickTile = null
    }

    /** 当前手指拖拽磁贴在视口内的可见纵向范围，供边缘自动滚动判断。 */
    fun draggedBounds(): ClosedFloatingPointRange<Float>? {
        val tile = draggingTile ?: return null
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == tile.lazyListKey() } ?: return null
        val top = item.offset + dragOffsetY
        return top..(top + item.size)
    }

    private fun targetTileFor(dragging: HomeTile): HomeTile? {
        val visibleTiles = listState.layoutInfo.visibleItemsInfo
            .mapNotNull { info -> tileFromLazyKey(info.key)?.let { it to info } }
            .sortedBy { it.second.offset }
        if (visibleTiles.isEmpty()) return dragging

        val current = visibleTiles.firstOrNull { it.first == dragging }?.second
        val center = (current?.offset ?: initialOffset) + dragOffsetY + (current?.size ?: initialSize) / 2f
        return when {
            center < visibleTiles.first().second.offset -> visibleTiles.first().first
            center >= visibleTiles.last().second.offset + visibleTiles.last().second.size -> visibleTiles.last().first
            else -> visibleTiles.firstOrNull { (_, info) ->
                center >= info.offset && center < info.offset + info.size
            }?.first ?: dragging
        }
    }

    private fun resetDrag() {
        draggingTile = null
        targetTile = null
        dragOffsetY = 0f
    }
}

/**
 * 所有主页磁贴共用的长按拖拽修饰符：
 * 长按开始拖拽、移动时卡片平移/轻微放大并抬升阴影、松手回调状态；长按后不产生点击。
 */
fun Modifier.homeTileReorderable(
    tile: HomeTile,
    state: HomeTileReorderState,
    onLongPress: () -> Unit = {},
): Modifier = this
    .zIndex(if (state.draggingTile == tile) 2f else 0f)
    .graphicsLayer {
        if (state.draggingTile == tile) {
            translationY = state.dragOffsetY
            scaleX = 1.02f
            scaleY = 1.02f
            shadowElevation = 24f
            shape = RoundedCornerShape(20.dp)
            clip = false
        }
    }
    .pointerInput(tile, state) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                onLongPress()
                state.onDragStart(tile)
            },
            onDrag = { change, dragAmount ->
                if (state.draggingTile == tile) {
                    change.consume()
                    state.onDrag(dragAmount.y)
                }
            },
            onDragEnd = { state.onDragEnd() },
            onDragCancel = { state.onDragCancel() },
        )
    }
