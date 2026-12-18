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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
 * 饮食总览：只展示每日总卡路里（kcal）曲线（复用 CurveChart）+ 四项区间汇总/真实日均。
 * 下方总曲线图只展示蛋白质/脂肪/碳水，二者共用同一个 StatsUiState 的 diet 数据。
 */
@Composable
fun DietOverviewCard(uiState: StatsUiState) {
    val diet = uiState.diet
    val colorScheme = MaterialTheme.colorScheme
    val caloriesColor = dietNutrientColor(DietNutrient.CALORIES)
    val hasData = diet.trend.isNotEmpty()
    val points = diet.trend.map { day ->
        val date = LocalDate.ofEpochDay(day.date)
        CurveDataPoint(
            label = shortDate(date),
            value = day.calories.toFloat(),
            tooltipTitle = date.toString(),
            tooltipValue = "${day.calories} ${DietNutrient.CALORIES.unit}",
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
                    series = listOf(
                        CurveSeries(
                            name = "${stringResource(R.string.stats_macro_calories)} (${DietNutrient.CALORIES.unit})",
                            color = caloriesColor,
                            points = points,
                            axis = CurveAxisSide.LEFT,
                        ),
                    ),
                    metric = CurveMetric(label = "", includeZero = true),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 190.dp,
                    showLegend = false,
                    leftAxis = CurveAxis(
                        side = CurveAxisSide.LEFT,
                        label = stringResource(R.string.stats_macro_calories),
                        unit = DietNutrient.CALORIES.unit,
                        includeZero = true,
                    ),
                    tooltipEnabled = true,
                    zoomEnabled = true,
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
 * 饮食总曲线图：去掉卡路里，仅展示蛋白质、脂肪、碳水三条曲线，统一使用左侧 g 轴。
 * 序列颜色/名称/单位来自 DietChartStyle；选中状态由 StatsViewModel 驱动，
 * 图例/曲线高亮联动、tooltip、双指缩放与重置均由通用 CurveChart 提供。
 */
@Composable
fun DietTotalCurveCard(
    uiState: StatsUiState,
    onNutrientSelected: (DietNutrient?) -> Unit,
) {
    val diet = uiState.diet
    val selectedIndex = dietMacroSeriesIndex(uiState.selectedDietNutrient)
    val selected = selectedIndex?.let { DIET_MACRO_SPECS[it].nutrient }
    val labels = DIET_MACRO_SPECS.map { spec -> stringResource(spec.labelRes) }
    val hasData = diet.trend.isNotEmpty()
    val series = DIET_MACRO_SPECS.mapIndexed { index, spec ->
        CurveSeries(
            name = "${labels[index]} (${spec.nutrient.unit})",
            color = dietNutrientColor(spec.nutrient),
            points = diet.trend.map { day ->
                val date = LocalDate.ofEpochDay(day.date)
                CurveDataPoint(
                    label = shortDate(date),
                    value = day.valueOf(spec.nutrient).toFloat(),
                    tooltipTitle = date.toString(),
                    tooltipValue = "${formatAmount(day.valueOf(spec.nutrient))} ${spec.nutrient.unit}",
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
                    metric = CurveMetric(label = "", includeZero = true),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 230.dp,
                    selectedSeriesIndex = selectedIndex,
                    onSeriesSelected = { index ->
                        onNutrientSelected(index?.let { DIET_MACRO_SPECS.getOrNull(it)?.nutrient })
                    },
                    leftAxis = CurveAxis(
                        side = CurveAxisSide.LEFT,
                        label = stringResource(R.string.stats_diet_macro_axis_label),
                        unit = "g",
                        includeZero = true,
                    ),
                    tooltipEnabled = true,
                    zoomEnabled = true,
                )
                selected?.let { nutrient ->
                    val selectedLabel = labels.getOrNull(selectedIndex ?: -1) ?: nutrient.name
                    Text(
                        text = stringResource(
                            R.string.stats_diet_total_curve_selected,
                            "$selectedLabel (${nutrient.unit})",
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

/** 饮食统计页的饮水汇总：区间总量与按有记录天数计算的真实日均；无记录不显示 0 线/假数据。 */
@Composable
fun DietWaterSummaryCard(uiState: StatsUiState) {
    val diet = uiState.diet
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
            if (diet.waterRecordedDays == 0) {
                Text(
                    text = stringResource(R.string.stats_water_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                            color = MaterialTheme.colorScheme.primary,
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
            }
        }
    }
}
