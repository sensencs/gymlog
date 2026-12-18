package com.example.gymlog.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.ui.calendar.formatAmount
import com.example.gymlog.ui.components.CurveAxis
import com.example.gymlog.ui.components.CurveAxisSide
import com.example.gymlog.ui.components.CurveChart
import com.example.gymlog.ui.components.CurveDataPoint
import com.example.gymlog.ui.components.CurveMetric
import com.example.gymlog.ui.components.CurveSeries
import java.time.LocalDate

/**
 * 统计页饮食视图最下方：饮水汇总 + 每日饮水量曲线。
 * 只读 StatsDietUiState；无记录天由 UseCase 提供为 null，复用的 CurveChart 会断线/跳过而不是画成 0；
 * 绘图、tooltip、缩放全部来自通用 CurveChart，无本文件自绘逻辑。
 */
@Composable
fun WaterStatsCard(uiState: StatsUiState) {
    val diet = uiState.diet
    val waterColor = MaterialTheme.colorScheme.tertiary
    val hasWater = diet.waterRecordedDays > 0
    val points = diet.waterTrend.map { day ->
        val date = LocalDate.ofEpochDay(day.date)
        CurveDataPoint(
            label = shortDate(date),
            value = day.amountMl?.toFloat(),
            tooltipTitle = date.toString(),
            tooltipValue = day.amountMl?.let { "${formatAmount(it.toDouble())} ml" },
        )
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_water_summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (!hasWater) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_water_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.stats_water_total_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.stats_water_total_value, diet.waterTotalMl),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = waterColor,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.stats_water_average_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.stats_water_average_value,
                                formatAmount(diet.waterDailyAverageMl),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.stats_water_recorded_days, diet.waterRecordedDays),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (points.any { it.value != null }) {
                    Text(
                        text = stringResource(R.string.stats_water_chart_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CurveChart(
                        series = listOf(
                            CurveSeries(
                                name = "饮水 (ml)",
                                color = waterColor,
                                points = points,
                                axis = CurveAxisSide.LEFT,
                            ),
                        ),
                        metric = CurveMetric(label = "", includeZero = true),
                        modifier = Modifier.fillMaxWidth(),
                        chartHeight = 220.dp,
                        showLegend = false,
                        leftAxis = CurveAxis(
                            side = CurveAxisSide.LEFT,
                            label = stringResource(R.string.stats_water_axis_label),
                            unit = "ml",
                            includeZero = true,
                        ),
                        tooltipEnabled = true,
                        zoomEnabled = true,
                    )
                }
            }
        }
    }
}
