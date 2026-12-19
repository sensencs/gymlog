package com.example.gymlog.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 排序数据只表示 ID 顺序，不是数据源：
 * - canonical（全量清单）决定有哪些项、以什么顺序兜底；
 * - saved 只决定相对先后：去重后按 saved 排列，saved 里缺失的项一律追加到末尾，未知项忽略；
 * - 因此顺序列表不完整、重复或含旧 ID 时永远不会丢项、重复项。
 */
fun <K : Any> normalizeOrder(canonical: List<K>, saved: List<K>): List<K> {
    val known = saved.distinct().filter { it in canonical }
    val missing = canonical.filter { it !in known }
    return known + missing
}

/**
 * 把 [key] 在顺序中向前后移动 [delta] 个位置（-1 上移/左移，+1 下移/右移）。
 * 无效 key、delta 为 0 或越界时原样返回；返回值始终包含入参的全部项。
 */
fun <K : Any> moveOrderItem(order: List<K>, key: K, delta: Int): List<K> {
    if (delta == 0) return order
    val from = order.indexOf(key)
    if (from < 0) return order
    val to = (from + delta).coerceIn(0, order.lastIndex)
    if (to == from) return order
    val next = order.toMutableList()
    next.removeAt(from)
    next.add(to, key)
    return next
}

/**
 * 稳定排序模式的草稿状态（主页磁贴与统计分类复用）：
 * - [enter] 基于当前已保存顺序与全量清单生成草稿；
 * - [move] 只调整草稿，不写库；[displayOrder] 始终返回全量项；
 * - [finish] 返回标准化后的新顺序，由调用方交给 ViewModel/Repository 保存；[cancel] 丢弃草稿。
 */
@Stable
class SortModeState<K : Any> {
    var active by mutableStateOf(false)
        private set

    var draft by mutableStateOf<List<K>>(emptyList())
        private set

    fun enter(savedOrder: List<K>, canonical: List<K>) {
        draft = normalizeOrder(canonical, savedOrder)
        active = true
    }

    fun displayOrder(canonical: List<K>): List<K> = normalizeOrder(canonical, draft)

    fun move(key: K, delta: Int, canonical: List<K>): Boolean {
        if (!active) return false
        val base = normalizeOrder(canonical, draft)
        val next = moveOrderItem(base, key, delta)
        draft = next
        return next != base
    }

    fun cancel() {
        active = false
        draft = emptyList()
    }

    fun finish(canonical: List<K>): List<K>? {
        if (!active) return null
        val result = normalizeOrder(canonical, draft)
        active = false
        draft = emptyList()
        return result
    }
}

@Composable
fun <K : Any> rememberSortModeState(): SortModeState<K> = remember { SortModeState() }

/**
 * 长按进入排序模式（不消费普通点击与滚动）：
 * - 未到时长就松手或被列表/分页手势取消：什么都不做，交给原有点击逻辑；
 * - 达到时长仍按住：回调 [onLongPress]，并吞掉后续事件直到松手，避免长按松手误触点击。
 */
private suspend fun AwaitPointerEventScope.consumePointerUntilUp() {
    while (true) {
        val event = awaitPointerEvent()
        event.changes.forEach { it.consume() }
        if (event.changes.none { it.pressed }) break
    }
}

@Composable
fun Modifier.sortModeLongPress(
    enabled: Boolean,
    longPressMillis: Long = 500L,
    onLongPress: () -> Unit,
): Modifier {
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    return pointerInput(enabled, longPressMillis) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var releasedOrCancelled = false
            withTimeoutOrNull(longPressMillis.coerceAtLeast(0L)) {
                waitForUpOrCancellation()
                releasedOrCancelled = true
            }
            if (releasedOrCancelled) return@awaitEachGesture
            currentOnLongPress()
            consumePointerUntilUp()
        }
    }
}

/**
 * 排序模式里的前移/后移按钮（主页磁贴用上下，统计分类用左右，compact 供窄标签复用）。
 */
@Composable
fun SortMoveButtons(
    canPrevious: Boolean,
    canNext: Boolean,
    previousDescription: String,
    nextDescription: String,
    onMovePrevious: () -> Unit,
    onMoveNext: () -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
    compact: Boolean = false,
) {
    val buttonSize = if (compact) 28.dp else 40.dp
    val iconSize = if (compact) 20.dp else 24.dp
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onMovePrevious,
            enabled = canPrevious,
            modifier = Modifier.size(buttonSize),
        ) {
            Icon(
                imageVector = if (horizontal) {
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft
                } else {
                    Icons.Filled.KeyboardArrowUp
                },
                contentDescription = previousDescription,
                modifier = Modifier.size(iconSize),
            )
        }
        IconButton(
            onClick = onMoveNext,
            enabled = canNext,
            modifier = Modifier.size(buttonSize),
        ) {
            Icon(
                imageVector = if (horizontal) {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                } else {
                    Icons.Filled.KeyboardArrowDown
                },
                contentDescription = nextDescription,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * 排序模式顶部操作条：提示 + 取消（丢弃草稿）+ 保存（提交给 ViewModel 持久化）。
 */
@Composable
fun SortModeBar(
    hint: String,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = hint,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
            )
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.sort_mode_cancel))
            }
            Button(onClick = onSave) {
                Text(stringResource(R.string.sort_mode_save))
            }
        }
    }
}
