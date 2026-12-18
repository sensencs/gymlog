package com.example.gymlog.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.StatsTrainingMode
import kotlinx.coroutines.withTimeoutOrNull

const val STATS_CATEGORY_LONG_PRESS_MILLIS = 3_000L

private class StatsCategoryTabsState(initial: List<StatsTrainingMode>) {
    val order = mutableStateListOf<StatsTrainingMode>().apply { addAll(initial) }
    var sortMode by mutableStateOf(false)
    var draggingIndex by mutableStateOf<Int?>(null)
    var dragOffsetX by mutableFloatStateOf(0f)
    var widthPx by mutableFloatStateOf(0f)
}

/**
 * 统计页顶部分类的统一入口：
 * 点击切换分类；长按约 3 秒进入排序模式，继续按住横向拖动可重排并持久化；
 * 排序模式下每个分类右上角出现 ×，仅隐藏该分类入口，不删任何底层数据。
 */
@Composable
fun StatsCategoryTabs(
    categories: List<StatsTrainingMode>,
    selected: StatsTrainingMode,
    onSelect: (StatsTrainingMode) -> Unit,
    onReorder: (List<StatsTrainingMode>) -> Unit,
    onHide: (StatsTrainingMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = remember { StatsCategoryTabsState(categories) }
    val currentOnReorder by rememberUpdatedState(onReorder)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnHide by rememberUpdatedState(onHide)

    LaunchedEffect(categories) {
        if (state.draggingIndex == null) {
            state.order.clear()
            state.order.addAll(categories)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { state.widthPx = it.width.toFloat() }
                .pointerInput(state) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (state.order.isEmpty()) return@awaitEachGesture
                        val slot = state.widthPx / state.order.size.coerceAtLeast(1)
                        if (slot <= 0f) return@awaitEachGesture
                        var index = (down.position.x / slot).toInt()
                            .coerceIn(0, state.order.lastIndex)
                        val localX = down.position.x - index * slot
                        val closeZone = state.sortMode &&
                            localX >= slot - 34.dp.toPx() &&
                            down.position.y <= 34.dp.toPx()
                        if (closeZone) {
                            val released = withTimeoutOrNull(700L) { waitForUpOrCancellation() }
                            if (released != null) currentOnHide(state.order[index])
                            return@awaitEachGesture
                        }
                        val releasedBeforeTimeout = withTimeoutOrNull(STATS_CATEGORY_LONG_PRESS_MILLIS) {
                            waitForUpOrCancellation()
                        }
                        if (releasedBeforeTimeout != null) {
                            currentOnSelect(state.order[index])
                            return@awaitEachGesture
                        }
                        state.sortMode = true
                        state.draggingIndex = index
                        state.dragOffsetX = 0f
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val movedX = change.position.x - down.position.x
                                if (movedX != state.dragOffsetX) {
                                    state.dragOffsetX = movedX
                                    change.consume()
                                    val currentSlot = state.widthPx / state.order.size.coerceAtLeast(1)
                                    if (currentSlot > 0f) {
                                        val target = (change.position.x / currentSlot)
                                            .toInt()
                                            .coerceIn(0, state.order.lastIndex)
                                        if (target != index) {
                                            val moved = state.order.removeAt(index)
                                            state.order.add(target, moved)
                                            index = target
                                            state.draggingIndex = target
                                        }
                                    }
                                }
                            }
                        } finally {
                            state.draggingIndex = null
                            state.dragOffsetX = 0f
                            currentOnReorder(state.order.toList())
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.order.forEachIndexed { index, mode ->
                val active = mode == selected
                val dragging = state.draggingIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            val scale = if (dragging) 1.06f else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                dragging -> MaterialTheme.colorScheme.primaryContainer
                                else -> Color.Transparent
                            },
                        )
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(statsCategoryLabelRes(mode)),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (active || dragging) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                ),
                        )
                    }
                    if (state.sortMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (state.sortMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stats_category_sort_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                )
                TextButton(onClick = { state.sortMode = false }) {
                    Text(stringResource(R.string.day_action_sort_done))
                }
            }
        }
    }
}
