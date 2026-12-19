package com.example.gymlog.ui.stats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.gymlog.ui.components.SortModeBar
import com.example.gymlog.ui.components.SortMoveButtons
import com.example.gymlog.ui.components.rememberSortModeState

/**
 * 统计页顶部分类的统一入口：
 * - 点击切换分类；
 * - 长按约 0.5 秒进入排序模式：用每个分类下方的左右按钮调整顺序，点“保存”持久化；
 * - 排序模式每个分类右上角出现 ×，仅隐藏该分类入口（走原有显隐逻辑，不删任何底层数据）；
 * - 排序只决定可见分类的先后，显示项始终来自完整的可见分类清单，不会因顺序草稿丢项。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatsCategoryTabs(
    categories: List<StatsTrainingMode>,
    selected: StatsTrainingMode,
    onSelect: (StatsTrainingMode) -> Unit,
    onSaveOrder: (List<StatsTrainingMode>) -> Unit,
    onHide: (StatsTrainingMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sortState = rememberSortModeState<StatsTrainingMode>()
    val haptics = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnHide by rememberUpdatedState(onHide)
    val currentOnSaveOrder by rememberUpdatedState(onSaveOrder)
    // 普通模式用 UiState 的可见分类顺序；排序模式用草稿顺序（仍以当前可见分类为全量清单，隐藏项不显示）。
    val displayCategories = if (sortState.active) {
        sortState.displayOrder(categories)
    } else {
        categories
    }
    val tabShape = remember { RoundedCornerShape(10.dp) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            displayCategories.forEachIndexed { index, mode ->
                val active = mode == selected
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tabShape)
                            .then(
                                if (sortState.active) {
                                    Modifier
                                } else {
                                    Modifier.combinedClickable(
                                        onClick = { currentOnSelect(mode) },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            sortState.enter(categories, categories)
                                        },
                                    )
                                },
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(statsCategoryLabelRes(mode)),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        if (sortState.active) {
                            SortMoveButtons(
                                canPrevious = index > 0,
                                canNext = index < displayCategories.lastIndex,
                                previousDescription = stringResource(R.string.stats_category_move_previous),
                                nextDescription = stringResource(R.string.stats_category_move_next),
                                onMovePrevious = {
                                    sortState.move(mode, -1, categories)
                                },
                                onMoveNext = {
                                    sortState.move(mode, +1, categories)
                                },
                                horizontal = true,
                                compact = true,
                            )
                        } else {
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
                    if (sortState.active) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { currentOnHide(mode) },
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
        if (sortState.active) {
            SortModeBar(
                hint = stringResource(R.string.stats_category_sort_hint),
                onSave = {
                    sortState.finish(categories)?.let(currentOnSaveOrder)
                },
                onCancel = { sortState.cancel() },
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
