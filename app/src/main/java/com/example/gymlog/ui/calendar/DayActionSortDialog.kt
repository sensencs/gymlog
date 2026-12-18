package com.example.gymlog.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.gymlog.R
import com.example.gymlog.data.local.shownName
import com.example.gymlog.ui.components.ExerciseThumbnail

private val SORT_ROW_HEIGHT = 64.dp
private val SORT_ROW_SPACING = 8.dp

private class DayActionSortState(initial: List<CalendarDayAction>) {
    val items = mutableStateListOf<CalendarDayAction>().apply { addAll(initial) }
    var draggingKey by mutableStateOf<String?>(null)
    var dragOffsetY by mutableFloatStateOf(0f)
}

/**
 * 长按动作卡片后进入的全屏浮动排序模式：
 * 所有动作卡轻微放大/抬升阴影，按住拖动即交换位置，松手自动保存顺序。
 */
@Composable
fun DayActionSortDialog(
    actions: List<CalendarDayAction>,
    onOrderChange: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    if (actions.isEmpty()) return
    val state = remember { DayActionSortState(actions) }
    val rowStepPx = with(LocalDensity.current) { (SORT_ROW_HEIGHT + SORT_ROW_SPACING).toPx() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.day_action_sort_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.day_action_sort_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.day_action_sort_done))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(
                            rememberScrollState(),
                            enabled = state.draggingKey == null,
                        ),
                    verticalArrangement = Arrangement.spacedBy(SORT_ROW_SPACING),
                ) {
                    state.items.forEach { action ->
                        key(action.key) {
                            SortableActionTile(
                                action = action,
                                state = state,
                                rowStepPx = rowStepPx,
                                onOrderChange = onOrderChange,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortableActionTile(
    action: CalendarDayAction,
    state: DayActionSortState,
    rowStepPx: Float,
    onOrderChange: (List<String>) -> Unit,
) {
    val dragging = state.draggingKey == action.key
    val actionName = action.libraryExercise?.shownName
        ?: action.planEntry?.exerciseName
        ?: action.actualGroup?.exerciseName
        ?: ""
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(SORT_ROW_HEIGHT)
            .graphicsLayer {
                val tileScale = if (dragging) 1.045f else 1.015f
                scaleX = tileScale
                scaleY = tileScale
                translationY = if (dragging) state.dragOffsetY else 0f
            }
            .pointerInput(action.key) {
                detectDragGestures(
                    onDragStart = {
                        state.draggingKey = action.key
                        state.dragOffsetY = 0f
                    },
                    onDragEnd = {
                        state.draggingKey = null
                        state.dragOffsetY = 0f
                        onOrderChange(state.items.map { it.key })
                    },
                    onDragCancel = {
                        state.draggingKey = null
                        state.dragOffsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        state.dragOffsetY += dragAmount.y
                        while (state.dragOffsetY > rowStepPx / 2f) {
                            val from = state.items.indexOfFirst { it.key == action.key }
                            val to = from + 1
                            if (from < 0 || to > state.items.lastIndex) break
                            val moved = state.items.removeAt(from)
                            state.items.add(to, moved)
                            state.dragOffsetY -= rowStepPx
                        }
                        while (state.dragOffsetY < -rowStepPx / 2f) {
                            val from = state.items.indexOfFirst { it.key == action.key }
                            val to = from - 1
                            if (from < 0 || to < 0) break
                            val moved = state.items.removeAt(from)
                            state.items.add(to, moved)
                            state.dragOffsetY += rowStepPx
                        }
                    },
                )
            },
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = if (dragging) 12.dp else 4.dp,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SORT_ROW_HEIGHT)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val exercise = action.libraryExercise
            if (exercise != null) {
                ExerciseThumbnail(exercise = exercise, size = 38.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionName.take(1).ifBlank { "?" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = actionName.ifBlank { "—" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val caption = when {
                    action.planEntry != null && action.actualSets > 0 ->
                        stringResource(R.string.day_action_sort_combined, action.actualSets)
                    action.planEntry != null ->
                        stringResource(R.string.day_action_sort_plan_only)
                    else ->
                        stringResource(R.string.day_action_sort_actual_only, action.actualSets)
                }
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "≡",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
