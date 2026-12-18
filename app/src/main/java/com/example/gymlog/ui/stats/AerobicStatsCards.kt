package com.example.gymlog.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.AerobicStats
import com.example.gymlog.ui.calendar.formatAmount
import com.example.gymlog.ui.components.CurveChart
import com.example.gymlog.ui.components.CurveDataPoint
import com.example.gymlog.ui.components.CurveMetric

@Composable
fun AerobicSummaryCard(uiState: StatsUiState) {
    val stats = uiState.aerobic
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_aerobic_summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_aerobic_summary_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (stats.totalCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_aerobic_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val tiles = buildList {
                    add(
                        stringResource(R.string.stats_aerobic_total_duration) to
                            formatAerobicDuration(stats.totalDurationMinutes),
                    )
                    add(
                        stringResource(R.string.stats_aerobic_total_count) to
                            "${stats.totalCount} ${stringResource(R.string.stats_aerobic_unit_times)}",
                    )
                    add(
                        stringResource(R.string.stats_aerobic_average_duration) to
                            "${formatAmount(stats.averageDurationMinutes)} ${stringResource(R.string.stats_aerobic_unit_minutes)}",
                    )
                    add(
                        stringResource(R.string.stats_aerobic_active_days) to
                            "${stats.activeDays} 天",
                    )
                    if (stats.hasCalories) {
                        add(
                            stringResource(R.string.stats_aerobic_total_calories) to
                                "${stats.totalCalories} ${stringResource(R.string.stats_aerobic_unit_kcal)}",
                        )
                    }
                }
                tiles.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { (label, value) ->
                            AerobicMetricTile(
                                label = label,
                                value = value,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AerobicMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AerobicTrendCard(
    uiState: StatsUiState,
    onMetricChange: (AerobicTrendMetric) -> Unit,
) {
    val stats = uiState.aerobic
    val metric = uiState.aerobicTrendMetric
    val hasData = stats.totalCount > 0
    val metricLabel = stringResource(
        if (metric == AerobicTrendMetric.DURATION) {
            R.string.stats_aerobic_trend_label_duration
        } else {
            R.string.stats_aerobic_trend_label_count
        },
    )
    val unit = stringResource(
        if (metric == AerobicTrendMetric.DURATION) {
            R.string.stats_aerobic_unit_minutes
        } else {
            R.string.stats_aerobic_unit_times
        },
    )
    val points = stats.dailyTotals.map { day ->
        CurveDataPoint(
            label = shortDate(day.date),
            value = when (metric) {
                AerobicTrendMetric.DURATION -> day.durationMinutes.toFloat()
                AerobicTrendMetric.COUNT -> day.count.toFloat()
            },
        )
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_aerobic_trend_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_aerobic_trend_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatsSegmentedToggle(
                options = listOf(
                    AerobicTrendMetric.DURATION to stringResource(R.string.stats_aerobic_trend_metric_duration),
                    AerobicTrendMetric.COUNT to stringResource(R.string.stats_aerobic_trend_metric_count),
                ),
                selected = metric,
                onSelect = onMetricChange,
            )
            if (!hasData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_aerobic_trend_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                CurveChart(
                    points = points,
                    color = MaterialTheme.colorScheme.primary,
                    metric = CurveMetric(
                        label = metricLabel,
                        unit = unit,
                        includeZero = true,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 190.dp,
                )
            }
        }
    }
}

@Composable
fun AerobicTypeBreakdownCard(uiState: StatsUiState) {
    val stats = uiState.aerobic
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_aerobic_types_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_aerobic_types_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (stats.typeTotals.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_aerobic_types_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val totalDuration = stats.totalDurationMinutes.coerceAtLeast(1)
                for (typeTotal in stats.typeTotals) {
                    val detail = stringResource(
                        R.string.stats_aerobic_type_detail,
                        typeTotal.count,
                        typeTotal.durationMinutes,
                    ) + if (stats.hasCalories) {
                        stringResource(R.string.stats_aerobic_type_calories, typeTotal.calories)
                    } else {
                        ""
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = typeTotal.type.ifBlank { "其他" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(
                                        (typeTotal.durationMinutes.toFloat() / totalDuration.toFloat())
                                            .coerceIn(0f, 1f),
                                    )
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun formatAerobicDuration(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    if (safe < 60) return "$safe 分钟"
    val hours = safe / 60
    val rest = safe % 60
    return if (rest == 0) "$hours 小时" else "$hours 小时 $rest 分钟"
}
