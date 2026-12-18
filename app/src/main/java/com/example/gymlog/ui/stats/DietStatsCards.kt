package com.example.gymlog.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.ui.calendar.formatAmount
import com.example.gymlog.ui.components.CurveChart
import com.example.gymlog.ui.components.CurveDataPoint
import com.example.gymlog.ui.components.CurveMetric
import com.example.gymlog.ui.components.CurveSeries
import java.time.LocalDate

/**
 * 饮食总览：固定展示每日总卡路里曲线（复用 CurveChart）+ 区间汇总/日均。
 * 与下方分类趋势共用同一个 StatsUiState 的 diet 数据和统一时间范围。
 */
@Composable
fun DietOverviewCard(uiState: StatsUiState) {
    val diet = uiState.diet
    val colorScheme = MaterialTheme.colorScheme
    val caloriesColor = dietNutrientColor(DietNutrient.CALORIES)
    val hasData = diet.trend.any {
        it.calories != 0 ||
            it.proteinGrams != 0.0 ||
            it.fatGrams != 0.0 ||
            it.carbsGrams != 0.0 ||
            it.fiberGrams != 0.0 ||
            it.sodiumMg != 0.0
    }
    val points = diet.trend.map { day ->
        CurveDataPoint(
            label = shortDate(LocalDate.ofEpochDay(day.date)),
            value = day.calories.toFloat(),
        )
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_diet_overview_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.stats_diet_overview_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatAmount(diet.totals.calories.toDouble())} kcal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = caloriesColor,
                    )
                    Text(
                        text = stringResource(
                            R.string.stats_diet_daily_average_value,
                            formatAmount(diet.dailyCaloriesAverage),
                            "kcal",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!hasData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_diet_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                CurveChart(
                    points = points,
                    color = caloriesColor,
                    metric = CurveMetric(
                        label = stringResource(R.string.stats_diet_overview_chart_label),
                        unit = "kcal",
                        includeZero = true,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 190.dp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DietSummaryTile(
                    label = stringResource(R.string.stats_macro_calories),
                    total = "${formatAmount(diet.totals.calories.toDouble())} kcal",
                    average = stringResource(
                        R.string.stats_diet_daily_average_value,
                        formatAmount(diet.dailyCaloriesAverage),
                        "kcal",
                    ),
                    modifier = Modifier.weight(1f),
                )
                DietSummaryTile(
                    label = stringResource(R.string.stats_macro_protein),
                    total = "${formatAmount(diet.totals.proteinGrams)} g",
                    average = stringResource(
                        R.string.stats_diet_daily_average_value,
                        formatAmount(diet.dailyProteinAverageGrams),
                        "g",
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DietSummaryTile(
                    label = stringResource(R.string.stats_macro_fat),
                    total = "${formatAmount(diet.totals.fatGrams)} g",
                    average = stringResource(
                        R.string.stats_diet_daily_average_value,
                        formatAmount(diet.dailyFatAverageGrams),
                        "g",
                    ),
                    modifier = Modifier.weight(1f),
                )
                DietSummaryTile(
                    label = stringResource(R.string.stats_macro_carbs),
                    total = "${formatAmount(diet.totals.carbsGrams)} g",
                    average = stringResource(
                        R.string.stats_diet_daily_average_value,
                        formatAmount(diet.dailyCarbsAverageGrams),
                        "g",
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * 饮食总曲线图：卡路里/蛋白质/脂肪/碳水四条曲线画在同一张通用 CurveChart 中。
 * 序列颜色/名称/单位统一来自 DietChartStyle；各指标按自身范围归一化，选中由 StatsViewModel 状态驱动。
 */
@Composable
fun DietTotalCurveCard(
    uiState: StatsUiState,
    onNutrientSelected: (DietNutrient?) -> Unit,
) {
    val diet = uiState.diet
    val selected = uiState.selectedDietNutrient
    val labels = DIET_NUTRIENT_SPECS.map { spec -> stringResource(spec.labelRes) }
    val hasData = diet.trend.any { day ->
        DIET_NUTRIENT_SPECS.any { spec -> day.valueOf(spec.nutrient) != 0.0 }
    }
    val series = DIET_NUTRIENT_SPECS.mapIndexed { index, spec ->
        CurveSeries(
            name = labels[index],
            color = dietNutrientColor(spec.nutrient),
            points = diet.trend.map { day ->
                CurveDataPoint(
                    label = shortDate(LocalDate.ofEpochDay(day.date)),
                    value = day.valueOf(spec.nutrient).toFloat(),
                )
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
                text = stringResource(R.string.stats_diet_total_curve_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_diet_total_curve_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_diet_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                CurveChart(
                    series = series,
                    metric = CurveMetric(
                        label = stringResource(R.string.stats_diet_total_curve_metric),
                        includeZero = true,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 220.dp,
                    selectedSeriesIndex = selected?.ordinal,
                    onSeriesSelected = { index ->
                        onNutrientSelected(index?.let { DietNutrient.entries.getOrNull(it) })
                    },
                    normalizeEachSeries = true,
                )
                selected?.let { nutrient ->
                    Text(
                        text = stringResource(
                            R.string.stats_diet_total_curve_selected,
                            labels.getOrElse(nutrient.ordinal) { nutrient.name },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = dietNutrientColor(nutrient),
                    )
                }
            }
        }
    }
}

@Composable
private fun DietSummaryTile(
    label: String,
    total: String,
    average: String,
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
            text = total,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = average,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 饮食分类趋势：仅切换蛋白质/脂肪/碳水，绘制入口仍复用同一个 CurveChart。
 */
@Composable
fun DietCategoryTrendCard(
    uiState: StatsUiState,
    onMetricChange: (DietCategoryMetric) -> Unit,
) {
    val diet = uiState.diet
    val metric = uiState.dietCategoryMetric
    val colorScheme = MaterialTheme.colorScheme
    val metricLabel: String
    val totalValue: Double
    val averageValue: Double
    val curveColor: Color
    when (metric) {
        DietCategoryMetric.PROTEIN -> {
            metricLabel = stringResource(R.string.stats_macro_protein)
            totalValue = diet.totals.proteinGrams
            averageValue = diet.dailyProteinAverageGrams
            curveColor = dietNutrientColor(DietNutrient.PROTEIN)
        }
        DietCategoryMetric.FAT -> {
            metricLabel = stringResource(R.string.stats_macro_fat)
            totalValue = diet.totals.fatGrams
            averageValue = diet.dailyFatAverageGrams
            curveColor = dietNutrientColor(DietNutrient.FAT)
        }
        DietCategoryMetric.CARBS -> {
            metricLabel = stringResource(R.string.stats_macro_carbs)
            totalValue = diet.totals.carbsGrams
            averageValue = diet.dailyCarbsAverageGrams
            curveColor = dietNutrientColor(DietNutrient.CARBS)
        }
    }
    val hasData = diet.trend.any {
        when (metric) {
            DietCategoryMetric.PROTEIN -> it.proteinGrams != 0.0
            DietCategoryMetric.FAT -> it.fatGrams != 0.0
            DietCategoryMetric.CARBS -> it.carbsGrams != 0.0
        }
    }
    val points = diet.trend.map { day ->
        CurveDataPoint(
            label = shortDate(LocalDate.ofEpochDay(day.date)),
            value = when (metric) {
                DietCategoryMetric.PROTEIN -> day.proteinGrams.toFloat()
                DietCategoryMetric.FAT -> day.fatGrams.toFloat()
                DietCategoryMetric.CARBS -> day.carbsGrams.toFloat()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_diet_category_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.stats_diet_category_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatAmount(totalValue)} g",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = curveColor,
                    )
                    Text(
                        text = stringResource(
                            R.string.stats_diet_daily_average_value,
                            formatAmount(averageValue),
                            "g",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
            StatsSegmentedToggle(
                options = listOf(
                    DietCategoryMetric.PROTEIN to stringResource(R.string.stats_macro_protein),
                    DietCategoryMetric.FAT to stringResource(R.string.stats_macro_fat),
                    DietCategoryMetric.CARBS to stringResource(R.string.stats_macro_carbs),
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
                        text = stringResource(R.string.stats_diet_category_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                CurveChart(
                    points = points,
                    color = curveColor,
                    metric = CurveMetric(
                        label = metricLabel,
                        unit = "g",
                        includeZero = true,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 190.dp,
                )
            }
        }
    }
}
