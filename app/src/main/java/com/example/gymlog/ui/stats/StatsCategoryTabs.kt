package com.example.gymlog.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.StatsTrainingMode
import com.example.gymlog.ui.components.DragAxis
import com.example.gymlog.ui.components.DragReorderState
import com.example.gymlog.ui.components.dragReorderItem
import com.example.gymlog.ui.components.rememberDragDisplayOrder

/**
 * 统计页顶部分类的统一入口（复用主页同一套拖拽组件）：
 * - 点击切换分类（松手早于长按阈值时由拖拽组件回调 onTap）；
 * - 长按约 420ms 进入拖拽：拖动跟手、越过邻居中心 50% 即交换，其他分类 240ms 平滑让位；
 * - 松手提交新顺序并持久化；显示项始终来自完整的可见分类清单，顺序只决定先后、不增删项；
 * - 分类显隐/删除仍由「设置 → 统计数据」开关控制（Repository.setVisible 逻辑不变）。
 */
@Composable
fun StatsCategoryTabs(
    categories: List<StatsTrainingMode>,
    selected: StatsTrainingMode,
    onSelect: (StatsTrainingMode) -> Unit,
    onSaveOrder: (List<StatsTrainingMode>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dragState = remember { DragReorderState<StatsTrainingMode>(DragAxis.HORIZONTAL) }
    val haptics = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnSaveOrder by rememberUpdatedState(onSaveOrder)
    val persistedCategories = remember(categories) { categories.distinct() }
    val displayCategories = rememberDragDisplayOrder(dragState, persistedCategories)
    val tabShape = remember { RoundedCornerShape(10.dp) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        displayCategories.forEachIndexed { index, mode ->
            key(mode) {
                val active = mode == selected
                val isDragging = dragState.draggingKey == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .dragReorderItem(
                            key = mode,
                            state = dragState,
                            items = displayCategories,
                            index = index,
                            spacingPx = 0f,
                            longPressMillis = 420L,
                            swapFraction = 0.5f,
                            scaleWhileDragging = 1.06f,
                            shadowElevationWhileDragging = 0f,
                            shape = tabShape,
                            onLongPressStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onTap = { currentOnSelect(mode) },
                            onCommit = { newOrder -> currentOnSaveOrder(newOrder) },
                        )
                        .clip(tabShape)
                        .background(
                            if (isDragging) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                        )
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(statsCategoryLabelRes(mode)),
                            style = MaterialTheme.typography.titleMedium,
                            color = when {
                                isDragging -> MaterialTheme.colorScheme.onPrimaryContainer
                                active -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (active || isDragging) FontWeight.Bold else FontWeight.Normal,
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
                }
            }
        }
    }
}
