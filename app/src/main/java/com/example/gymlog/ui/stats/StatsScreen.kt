package com.example.gymlog.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.DailyVolumePoint
import com.example.gymlog.data.DateRange
import com.example.gymlog.data.ExercisePerformance
import com.example.gymlog.data.MuscleGroupCount
import com.example.gymlog.data.StatsCalculator
import com.example.gymlog.data.StatsMuscleClassifier
import com.example.gymlog.data.StatsMuscleRegion
import com.example.gymlog.data.StatsPeriod
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.ui.calendar.formatAmount
import com.example.gymlog.ui.components.ExerciseThumbnail
import com.example.gymlog.ui.components.CurveChart
import com.example.gymlog.ui.components.CurveDataPoint
import com.example.gymlog.ui.components.CurveMetric
import com.example.gymlog.ui.StatsIcon
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale

@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    var showFocusDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "stats-header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stats_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.tab_settings),
                    )
                }
            }
        }

        item(key = "stats-training-mode") {
            StatsTextTabToggle(
                options = listOf(
                    StatsTrainingMode.STRENGTH to stringResource(R.string.stats_mode_strength),
                    StatsTrainingMode.BODYWEIGHT to stringResource(R.string.stats_mode_bodyweight),
                    StatsTrainingMode.DIET to stringResource(R.string.stats_mode_diet),
                    StatsTrainingMode.WEIGHT to stringResource(R.string.stats_mode_weight),
                ),
                selected = uiState.trainingMode,
                onSelect = viewModel::setTrainingMode,
            )
        }

        item(key = "stats-period-selector") {
            StatsPeriodSelector(
                uiState = uiState,
                onSelectPeriod = { period ->
                    if (period == StatsPeriod.CUSTOM) showCustomDialog = true
                    else viewModel.selectPeriod(period)
                },
                onPrevious = viewModel::showPreviousPeriod,
                onNext = viewModel::showNextPeriod,
            )
        }

        if (uiState.trainingMode == StatsTrainingMode.BODYWEIGHT) {
            item(key = "stats-bodyweight-empty") {
                BodyweightEmptyCard()
            }
        } else if (uiState.trainingMode == StatsTrainingMode.DIET) {
            item(key = "stats-diet-summary") {
                DietMacroSummaryCard(uiState)
            }
            item(key = "stats-diet-trend") {
                DietTrendCard(
                    uiState = uiState,
                    onMetricChange = viewModel::setDietTrendMetric,
                )
            }
        } else if (uiState.trainingMode == StatsTrainingMode.WEIGHT) {
            item(key = "stats-weight") {
                WeightStatsCard(uiState)
            }
        } else {
            item(key = "stats-evaluation") {
                TrainingEvaluationCard(uiState)
            }
            item(key = "stats-metrics") {
                StatsMetricsGrid(uiState)
            }
            item(key = "stats-trend") {
                VolumeTrendCard(
                    current = uiState.current,
                    previous = uiState.previous,
                    range = uiState.range,
                )
            }
            item(key = "stats-muscle") {
                MuscleDistributionCard(
                    uiState = uiState,
                    onFocusChange = viewModel::setMuscleFocus,
                )
            }
            item(key = "stats-performance-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.stats_exercise_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.stats_exercise_subtitle_new),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = {
                            viewModel.updateFocusSearchQuery("")
                            showFocusDialog = true
                        },
                    ) {
                        Text(stringResource(R.string.stats_focus_add))
                    }
                }
            }
            item(key = "stats-performance-toggle") {
                StatsSegmentedToggle(
                    options = listOf(
                        StatsPerformanceMetric.ONE_RM to stringResource(R.string.stats_performance_one_rm),
                        StatsPerformanceMetric.MAX_WEIGHT to stringResource(R.string.stats_performance_max_weight),
                    ),
                    selected = uiState.performanceMetric,
                    onSelect = viewModel::setPerformanceMetric,
                )
            }
            if (uiState.focusExercises.isEmpty()) {
                item(key = "stats-exercise-empty") {
                    EmptyHint(stringResource(R.string.stats_focus_empty))
                }
            } else {
                val exerciseRows = uiState.focusExercises.chunked(2)
                items(
                    items = exerciseRows,
                    key = { row ->
                        "performance-row-" + row.joinToString("-") { it.exerciseId.toString() }
                    },
                ) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { stat ->
                            FocusExerciseCard(
                                focus = stat,
                                metric = uiState.performanceMetric,
                                onRemove = { viewModel.removeFocusExercise(stat.exerciseId) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomRangeDialog(
            initialStart = uiState.customStart ?: uiState.range.start,
            initialEnd = uiState.customEnd ?: uiState.range.end,
            onDismiss = { showCustomDialog = false },
            onConfirm = { start, end ->
                viewModel.setCustomRange(start, end)
                showCustomDialog = false
            },
        )
    }

    if (showFocusDialog) {
        AddFocusExerciseDialog(
            query = uiState.focusSearchQuery,
            results = uiState.focusSearchResults,
            onQueryChange = viewModel::updateFocusSearchQuery,
            onAdd = { exerciseId -> viewModel.addFocusExercise(exerciseId) },
            onDismiss = {
                showFocusDialog = false
                viewModel.updateFocusSearchQuery("")
            },
        )
    }
}

@Composable
private fun StatsPeriodSelector(
    uiState: StatsUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            StatsPeriod.entries.forEach { period ->
                val active = uiState.period == period
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        )
                        .clickable { onSelectPeriod(period) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(periodLabelRes(period)),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        color = if (active) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.stats_previous_period),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = statsPeriodTitle(uiState.period, uiState.range),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = formatRangeIso(uiState.range),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.stats_next_period),
                )
            }
        }
    }
}

private fun periodLabelRes(period: StatsPeriod): Int = when (period) {
    StatsPeriod.WEEK -> R.string.stats_period_week
    StatsPeriod.MONTH -> R.string.stats_period_month
    StatsPeriod.QUARTER -> R.string.stats_period_quarter
    StatsPeriod.YEAR -> R.string.stats_period_year
    StatsPeriod.RECENT -> R.string.stats_period_recent
    StatsPeriod.CUSTOM -> R.string.stats_period_custom
}

@Composable
private fun PeriodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun <T> StatsTextTabToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        options.forEach { (value, label) ->
            val active = value == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(value) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (active) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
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

@Composable
private fun <T> StatsSegmentedToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun DietMacroSummaryCard(uiState: StatsUiState) {
    val diet = uiState.diet
    val isEmpty = diet.totals.calories == 0 &&
        diet.totals.proteinGrams == 0.0 &&
        diet.totals.fatGrams == 0.0 &&
        diet.totals.carbsGrams == 0.0
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_diet_summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_diet_summary_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DietMacroTile(
                    title = stringResource(R.string.stats_macro_calories),
                    total = formatAmount(diet.totals.calories.toDouble()),
                    average = formatAmount(diet.dailyCaloriesAverage),
                    unit = "kcal",
                    modifier = Modifier.weight(1f),
                )
                DietMacroTile(
                    title = stringResource(R.string.stats_macro_protein),
                    total = formatAmount(diet.totals.proteinGrams),
                    average = formatAmount(diet.dailyProteinAverageGrams),
                    unit = "g",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DietMacroTile(
                    title = stringResource(R.string.stats_macro_fat),
                    total = formatAmount(diet.totals.fatGrams),
                    average = formatAmount(diet.dailyFatAverageGrams),
                    unit = "g",
                    modifier = Modifier.weight(1f),
                )
                DietMacroTile(
                    title = stringResource(R.string.stats_macro_carbs),
                    total = formatAmount(diet.totals.carbsGrams),
                    average = formatAmount(diet.dailyCarbsAverageGrams),
                    unit = "g",
                    modifier = Modifier.weight(1f),
                )
            }
            if (isEmpty) {
                Text(
                    text = stringResource(R.string.stats_diet_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DietMacroTile(
    title: String,
    total: String,
    average: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = total,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = unit,
                    modifier = Modifier.padding(bottom = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.stats_diet_daily_average_value, average, unit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DietTrendCard(
    uiState: StatsUiState,
    onMetricChange: (DietTrendMetric) -> Unit,
) {
    val diet = uiState.diet
    val metric = uiState.dietTrendMetric
    val colorScheme = MaterialTheme.colorScheme
    val metricLabel: String
    val unit: String
    val totalValue: Double
    val averageValue: Double
    val curveColor: Color
    when (metric) {
        DietTrendMetric.CALORIES -> {
            metricLabel = stringResource(R.string.stats_macro_calories)
            unit = "kcal"
            totalValue = diet.totals.calories.toDouble()
            averageValue = diet.dailyCaloriesAverage
            curveColor = colorScheme.primary
        }
        DietTrendMetric.PROTEIN -> {
            metricLabel = stringResource(R.string.stats_macro_protein)
            unit = "g"
            totalValue = diet.totals.proteinGrams
            averageValue = diet.dailyProteinAverageGrams
            curveColor = colorScheme.tertiary
        }
        DietTrendMetric.FAT -> {
            metricLabel = stringResource(R.string.stats_macro_fat)
            unit = "g"
            totalValue = diet.totals.fatGrams
            averageValue = diet.dailyFatAverageGrams
            curveColor = colorScheme.secondary
        }
        DietTrendMetric.CARBS -> {
            metricLabel = stringResource(R.string.stats_macro_carbs)
            unit = "g"
            totalValue = diet.totals.carbsGrams
            averageValue = diet.dailyCarbsAverageGrams
            curveColor = colorScheme.outline
        }
    }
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
            value = when (metric) {
                DietTrendMetric.CALORIES -> day.calories.toFloat()
                DietTrendMetric.PROTEIN -> day.proteinGrams.toFloat()
                DietTrendMetric.FAT -> day.fatGrams.toFloat()
                DietTrendMetric.CARBS -> day.carbsGrams.toFloat()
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
                        text = stringResource(R.string.stats_diet_trend_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.stats_diet_trend_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatAmount(totalValue)} $unit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            R.string.stats_diet_daily_average_value,
                            formatAmount(averageValue),
                            unit,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
            StatsSegmentedToggle(
                options = listOf(
                    DietTrendMetric.CALORIES to stringResource(R.string.stats_macro_calories),
                    DietTrendMetric.PROTEIN to stringResource(R.string.stats_macro_protein),
                    DietTrendMetric.FAT to stringResource(R.string.stats_macro_fat),
                    DietTrendMetric.CARBS to stringResource(R.string.stats_macro_carbs),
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
                        text = stringResource(R.string.stats_diet_trend_empty),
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
private fun WeightStatsCard(uiState: StatsUiState) {
    val weight = uiState.weight
    val primary = MaterialTheme.colorScheme.primary
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.stats_weight_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.stats_weight_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val currentWeight = weight.latestWeightKg
            if (currentWeight != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.stats_weight_current),
                            style = MaterialTheme.typography.labelMedium,
                            color = primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatAmount(currentWeight),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "kg",
                                modifier = Modifier.padding(bottom = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        weight.latestDate?.let { date ->
                            Text(
                                text = shortDate(date),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.stats_weight_range_change),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val change = weight.rangeChangeKg
                        val changeText = if (change == null) {
                            "—"
                        } else {
                            val sign = if (change > 0.0) "+" else ""
                            "$sign${formatAmount(change)} kg"
                        }
                        val changeColor = when {
                            change == null || change == 0.0 -> MaterialTheme.colorScheme.onSurfaceVariant
                            change > 0.0 -> primary
                            else -> MaterialTheme.colorScheme.tertiary
                        }
                        Text(
                            text = changeText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = changeColor,
                        )
                        if (weight.points.size >= 2) {
                            val first = weight.points.first()
                            Text(
                                text = stringResource(
                                    R.string.stats_weight_range_start,
                                    shortDate(first.date),
                                    formatAmount(first.weightKg),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.stats_weight_no_current),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (weight.points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_weight_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                CurveChart(
                    points = weight.points.map { point ->
                        CurveDataPoint(
                            label = shortDate(point.date),
                            value = point.weightKg.toFloat(),
                        )
                    },
                    color = primary,
                    metric = CurveMetric(
                        label = stringResource(R.string.stats_weight_chart_label),
                        unit = "kg",
                        includeZero = false,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    chartHeight = 200.dp,
                )
            }
        }
    }
}

@Composable
private fun BodyweightEmptyCard() {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_bodyweight_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_bodyweight_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TrainingEvaluationCard(uiState: StatsUiState) {
    val current = uiState.current
    val previous = uiState.previous
    val maxDaily = maxOf(current.dailyAverageVolume, previous.dailyAverageVolume, 1e-6)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_evaluation_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = uiState.insightTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stats_daily_average),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.stats_previous_period),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formatAmount(current.dailyAverageVolume),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "kg/天",
                    modifier = Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.stats_current_period),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            EvaluationBar(
                value = current.dailyAverageVolume,
                maxValue = maxDaily,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
            )
            Text(
                text = formatRangeIso(uiState.range),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formatAmount(previous.dailyAverageVolume),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "kg/天",
                    modifier = Modifier.padding(bottom = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.stats_previous_period),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            EvaluationBar(
                value = previous.dailyAverageVolume,
                maxValue = maxDaily,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
            )
            Text(
                text = formatRangeIso(uiState.previousRange),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DailyAverageChangeText(
                current = current.dailyAverageVolume,
                previous = previous.dailyAverageVolume,
            )
        }
    }
}

@Composable
private fun EvaluationBar(
    value: Double,
    maxValue: Double,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (value > 0.0 && maxValue > 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value / maxValue).toFloat().coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun DailyAverageChangeText(
    current: Double,
    previous: Double,
) {
    val change = StatsCalculator.percentChange(current, previous)
    val text = when {
        change == null && current == 0.0 -> stringResource(R.string.stats_no_change)
        change == null -> stringResource(R.string.stats_previous_empty)
        else -> stringResource(
            R.string.stats_daily_average_change_value,
            String.format(Locale.US, "%+.1f%%", change),
        )
    }
    val color = when {
        change == null || change == 0.0 -> MaterialTheme.colorScheme.onSurfaceVariant
        change > 0.0 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        fontWeight = FontWeight.SemiBold,
    )
}

private enum class StatsMetricIconKind {
    VOLUME,
    SESSIONS,
    DURATION,
    SETS,
}

@Composable
private fun MetricIcon(kind: StatsMetricIconKind) {
    val tint = MaterialTheme.colorScheme.primary
    when (kind) {
        StatsMetricIconKind.VOLUME -> Icon(
            imageVector = StatsIcon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
        StatsMetricIconKind.SESSIONS -> Icon(
            imageVector = Icons.Outlined.DateRange,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
        StatsMetricIconKind.SETS -> Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
        StatsMetricIconKind.DURATION -> Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = 2.dp.toPx()
            val radius = size.minDimension / 2f - stroke / 2f
            val clockCenter = center
            drawCircle(color = tint, radius = radius, center = clockCenter, style = Stroke(width = stroke))
            drawLine(
                color = tint,
                start = clockCenter,
                end = Offset(clockCenter.x, clockCenter.y - radius * 0.55f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = clockCenter,
                end = Offset(clockCenter.x + radius * 0.40f, clockCenter.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun StatsMetricsGrid(uiState: StatsUiState) {
    val current = uiState.current
    val previous = uiState.previous
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                title = stringResource(R.string.stats_metric_volume),
                value = formatAmount(current.totalVolume),
                unit = "kg",
                current = current.totalVolume,
                previous = previous.totalVolume,
                iconKind = StatsMetricIconKind.VOLUME,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = stringResource(R.string.stats_metric_sessions),
                value = stringResource(
                    R.string.stats_sessions_days_value,
                    current.trainingSessions,
                    current.trainingDays,
                ),
                unit = "",
                current = current.trainingDays.toDouble(),
                previous = previous.trainingDays.toDouble(),
                iconKind = StatsMetricIconKind.SESSIONS,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                title = stringResource(R.string.stats_metric_duration),
                value = formatAmount(current.trainingDurationMillis / 60000.0),
                unit = "分钟",
                current = current.trainingDurationMillis.toDouble(),
                previous = previous.trainingDurationMillis.toDouble(),
                iconKind = StatsMetricIconKind.DURATION,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = stringResource(R.string.stats_metric_completed_sets),
                value = current.completedFormalSets.toString(),
                unit = stringResource(R.string.stats_unit_sets),
                current = current.completedFormalSets.toDouble(),
                previous = previous.completedFormalSets.toDouble(),
                iconKind = StatsMetricIconKind.SETS,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    unit: String,
    current: Double,
    previous: Double,
    iconKind: StatsMetricIconKind,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MetricIcon(iconKind)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = if (value.length > 7) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = unit,
                        modifier = Modifier.padding(bottom = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            ChangeNote(current, previous)
        }
    }
}

@Composable
private fun ChangeNote(current: Double, previous: Double) {
    val change = StatsCalculator.percentChange(current, previous)
    val text = when {
        change == null && current == 0.0 -> stringResource(R.string.stats_no_change)
        change == null -> stringResource(R.string.stats_previous_empty)
        else -> stringResource(
            R.string.stats_vs_previous,
            String.format(Locale.US, "%+.1f%%", change),
        )
    }
    val color = when {
        change == null || change == 0.0 -> MaterialTheme.colorScheme.onSurfaceVariant
        change > 0.0 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
    )
}

@Composable
private fun VolumeTrendCard(
    current: com.example.gymlog.data.PeriodAggregate,
    previous: com.example.gymlog.data.PeriodAggregate,
    range: DateRange,
) {
    val currentColor = MaterialTheme.colorScheme.primary
    val previousColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    val hasData = current.dailyVolumes.any { it.volume > 0.0 } ||
        previous.dailyVolumes.any { it.volume > 0.0 }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stats_trend_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.stats_total_volume),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(
                            color = currentColor,
                            label = stringResource(R.string.stats_current_period),
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatAmount(current.totalVolume),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = currentColor,
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "kg",
                            modifier = Modifier.padding(bottom = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    LegendDot(
                        color = previousColor,
                        label = stringResource(R.string.stats_previous_period),
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatAmount(previous.totalVolume),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "kg",
                            modifier = Modifier.padding(bottom = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
                        text = stringResource(R.string.stats_trend_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                VolumeLineChart(
                    current = current.dailyVolumes,
                    previous = previous.dailyVolumes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = shortDate(range.start),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = shortDate(range.end),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ChangeNote(current.totalVolume, previous.totalVolume)
            }
        }
    }
}

@Composable
private fun MetricValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VolumeLineChart(
    current: List<DailyVolumePoint>,
    previous: List<DailyVolumePoint>,
    modifier: Modifier = Modifier,
) {
    val currentColor = MaterialTheme.colorScheme.primary
    val previousColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVolume = maxOf(
        current.maxOfOrNull { it.volume } ?: 0.0,
        previous.maxOfOrNull { it.volume } ?: 0.0,
        1e-6,
    )
    Canvas(modifier = modifier) {
        val top = 6.dp.toPx()
        val bottom = size.height - 4.dp.toPx()
        val usable = (bottom - top).coerceAtLeast(1f)
        repeat(4) { index ->
            val y = top + usable * index / 3f
            drawLine(
                color = gridColor.copy(alpha = if (index == 3) 0.75f else 0.35f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
        drawVolumeSeries(
            points = previous,
            maxVolume = maxVolume,
            color = previousColor,
            dashed = false,
            top = top,
            bottom = bottom,
        )
        drawVolumeSeries(
            points = current,
            maxVolume = maxVolume,
            color = currentColor,
            dashed = false,
            top = top,
            bottom = bottom,
        )
    }
}

private fun DrawScope.drawVolumeSeries(
    points: List<DailyVolumePoint>,
    maxVolume: Double,
    color: Color,
    dashed: Boolean,
    top: Float,
    bottom: Float,
) {
    if (points.isEmpty()) return
    val usable = (bottom - top).coerceAtLeast(1f)
    fun pointX(index: Int): Float =
        if (points.size == 1) size.width / 2f else index * size.width / (points.size - 1)
    fun pointY(volume: Double): Float =
        bottom - (volume / maxVolume).toFloat().coerceIn(0f, 1f) * usable

    if (points.size == 1) {
        drawCircle(
            color = color,
            radius = 3.5.dp.toPx(),
            center = Offset(pointX(0), pointY(points[0].volume)),
        )
        return
    }
    val path = Path()
    points.forEachIndexed { index, point ->
        val x = pointX(index)
        val y = pointY(point.volume)
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null,
        ),
    )
    if (!dashed) {
        points.forEachIndexed { index, point ->
            if (point.volume > 0.0) {
                drawCircle(
                    color = color,
                    radius = 2.4.dp.toPx(),
                    center = Offset(pointX(index), pointY(point.volume)),
                )
            }
        }
    }
}

@Composable
private fun MuscleDistributionCard(
    uiState: StatsUiState,
    onFocusChange: (StatsMuscleFocus) -> Unit,
) {
    val groups = if (uiState.muscleFocus == StatsMuscleFocus.PRIMARY) {
        uiState.current.muscleGroups
    } else {
        uiState.current.assistanceMuscleGroups
    }
    val hasAnyMuscleData = uiState.current.muscleGroups.isNotEmpty() ||
        uiState.current.assistanceMuscleGroups.isNotEmpty()
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_muscle_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.stats_muscle_subtitle_new),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatsSegmentedToggle(
                options = listOf(
                    StatsMuscleFocus.PRIMARY to stringResource(R.string.stats_muscle_primary),
                    StatsMuscleFocus.ASSISTANCE to stringResource(R.string.stats_muscle_assistance),
                ),
                selected = uiState.muscleFocus,
                onSelect = onFocusChange,
            )
            if (!hasAnyMuscleData) {
                Text(
                    text = stringResource(R.string.stats_muscle_empty),
                    modifier = Modifier.padding(vertical = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                MuscleHeatmap(
                    primaryGroups = uiState.current.muscleGroups,
                    assistanceGroups = uiState.current.assistanceMuscleGroups,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.stats_body_front),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.stats_body_back),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MuscleLegendDot(
                        color = MaterialTheme.colorScheme.primary,
                        label = stringResource(R.string.stats_muscle_legend_primary),
                    )
                    Spacer(Modifier.width(12.dp))
                    MuscleLegendDot(
                        color = MaterialTheme.colorScheme.tertiary,
                        label = stringResource(R.string.stats_muscle_legend_assistance),
                    )
                    Spacer(Modifier.width(12.dp))
                    MuscleLegendDot(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        label = stringResource(R.string.stats_muscle_legend_untrained),
                    )
                }
                if (groups.isEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_muscle_empty),
                        modifier = Modifier.padding(vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    val (large, small) = StatsMuscleClassifier.splitLargeSmall(groups)
                    MuscleGroupBars(
                        title = stringResource(R.string.stats_muscle_large),
                        groups = large,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    MuscleGroupBars(
                        title = stringResource(R.string.stats_muscle_small),
                        groups = small,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MuscleGroupBars(
    title: String,
    groups: List<MuscleGroupCount>,
    color: Color,
) {
    if (groups.isEmpty()) return
    val maxSets = groups.maxOf { it.sets }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        groups.forEach { group ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = group.label,
                    modifier = Modifier.width(82.dp),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((group.sets.toFloat() / maxSets).coerceIn(0.03f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(color),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.stats_sets_value, group.sets),
                    modifier = Modifier.width(48.dp),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun MuscleLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MuscleHeatmap(
    primaryGroups: List<MuscleGroupCount>,
    assistanceGroups: List<MuscleGroupCount>,
    modifier: Modifier = Modifier,
) {
    fun regionTotals(groups: List<MuscleGroupCount>): Map<StatsMuscleRegion, Int> =
        groups.mapNotNull { group ->
            StatsMuscleClassifier.regionFor(group.label)?.let { region -> region to group.sets }
        }.groupBy({ it.first }, { it.second }).mapValues { (_, values) -> values.sum() }

    val primarySets = regionTotals(primaryGroups)
    val assistanceSets = regionTotals(assistanceGroups)
    val maxPrimary = primarySets.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val maxAssistance = assistanceSets.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val untrainedColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)

    Canvas(modifier = modifier) {
        val top = 2.dp.toPx()
        val u = (size.height - top - 2.dp.toPx()).coerceAtLeast(1f)
        val strokeWidth = 1.4.dp.toPx()
        val baseBody = untrainedColor.copy(alpha = 0.72f)

        fun regionColor(region: StatsMuscleRegion): Color {
            val primaryCount = primarySets[region] ?: 0
            val assistanceCount = assistanceSets[region] ?: 0
            return when {
                primaryCount > 0 -> primaryColor.copy(
                    alpha = 0.48f + 0.52f * (primaryCount.toFloat() / maxPrimary),
                )
                assistanceCount > 0 -> secondaryColor.copy(
                    alpha = 0.42f + 0.48f * (assistanceCount.toFloat() / maxAssistance),
                )
                else -> untrainedColor.copy(alpha = 0.45f)
            }
        }

        fun figure(cx: Float, back: Boolean) {
            fun part(
                x: Float,
                y: Float,
                width: Float,
                height: Float,
                radius: Float,
                color: Color,
            ) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx + x * u, top + y * u),
                    size = Size(width * u, height * u),
                    cornerRadius = CornerRadius(radius * u, radius * u),
                )
            }

            fun outline(
                x: Float,
                y: Float,
                width: Float,
                height: Float,
                radius: Float,
            ) {
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(cx + x * u, top + y * u),
                    size = Size(width * u, height * u),
                    cornerRadius = CornerRadius(radius * u, radius * u),
                    style = Stroke(width = strokeWidth),
                )
            }

            // Head + neck
            drawCircle(
                color = baseBody,
                radius = 0.048f * u,
                center = Offset(cx, top + 0.075f * u),
            )
            drawCircle(
                color = outlineColor,
                radius = 0.048f * u,
                center = Offset(cx, top + 0.075f * u),
                style = Stroke(width = strokeWidth),
            )
            part(-0.020f, 0.112f, 0.040f, 0.050f, 0.012f, baseBody)

            // Torso silhouette
            val torso = Path().apply {
                moveTo(cx - 0.095f * u, top + 0.152f * u)
                quadraticBezierTo(
                    cx - 0.108f * u,
                    top + 0.255f * u,
                    cx - 0.070f * u,
                    top + 0.360f * u,
                )
                lineTo(cx - 0.082f * u, top + 0.430f * u)
                lineTo(cx + 0.082f * u, top + 0.430f * u)
                lineTo(cx + 0.070f * u, top + 0.360f * u)
                quadraticBezierTo(
                    cx + 0.108f * u,
                    top + 0.255f * u,
                    cx + 0.095f * u,
                    top + 0.152f * u,
                )
                close()
            }
            drawPath(path = torso, color = baseBody)
            drawPath(path = torso, color = outlineColor, style = Stroke(width = strokeWidth))

            // Arms (outlined, slightly angled outward)
            for (sign in listOf(-1f, 1f)) {
                val pivot = Offset(cx + sign * 0.106f * u, top + 0.165f * u)
                rotate(degrees = -sign * 12f, pivot = pivot) {
                    val armX = cx + sign * 0.106f * u - 0.024f * u
                    val armY = top + 0.165f * u
                    drawRoundRect(
                        color = baseBody,
                        topLeft = Offset(armX, armY),
                        size = Size(0.048f * u, 0.238f * u),
                        cornerRadius = CornerRadius(0.020f * u, 0.020f * u),
                    )
                    drawRoundRect(
                        color = regionColor(StatsMuscleRegion.ARMS),
                        topLeft = Offset(armX + 0.008f * u, armY + 0.022f * u),
                        size = Size(0.032f * u, 0.175f * u),
                        cornerRadius = CornerRadius(0.014f * u, 0.014f * u),
                    )
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = Offset(armX, armY),
                        size = Size(0.048f * u, 0.238f * u),
                        cornerRadius = CornerRadius(0.020f * u, 0.020f * u),
                        style = Stroke(width = strokeWidth),
                    )
                }
            }

            // Legs base silhouette + feet
            for (sign in listOf(-1f, 1f)) {
                val thighX = cx + sign * 0.045f * u - 0.0375f * u
                drawRoundRect(
                    color = baseBody,
                    topLeft = Offset(thighX, top + 0.430f * u),
                    size = Size(0.075f * u, 0.255f * u),
                    cornerRadius = CornerRadius(0.026f * u, 0.026f * u),
                )
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(thighX, top + 0.430f * u),
                    size = Size(0.075f * u, 0.255f * u),
                    cornerRadius = CornerRadius(0.026f * u, 0.026f * u),
                    style = Stroke(width = strokeWidth),
                )
                val calfX = cx + sign * 0.046f * u - 0.030f * u
                drawRoundRect(
                    color = baseBody,
                    topLeft = Offset(calfX, top + 0.680f * u),
                    size = Size(0.060f * u, 0.198f * u),
                    cornerRadius = CornerRadius(0.022f * u, 0.022f * u),
                )
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(calfX, top + 0.680f * u),
                    size = Size(0.060f * u, 0.198f * u),
                    cornerRadius = CornerRadius(0.022f * u, 0.022f * u),
                    style = Stroke(width = strokeWidth),
                )
                drawRoundRect(
                    color = baseBody,
                    topLeft = Offset(cx + sign * 0.050f * u - 0.036f * u, top + 0.868f * u),
                    size = Size(0.072f * u, 0.035f * u),
                    cornerRadius = CornerRadius(0.012f * u, 0.012f * u),
                )
            }

            // Shoulders (front and back)
            val shoulderColor = regionColor(StatsMuscleRegion.SHOULDERS)
            part(-0.116f, 0.152f, 0.050f, 0.052f, 0.020f, shoulderColor)
            part(0.066f, 0.152f, 0.050f, 0.052f, 0.020f, shoulderColor)

            if (!back) {
                // Pectorals
                val chestColor = regionColor(StatsMuscleRegion.CHEST)
                part(-0.065f, 0.172f, 0.062f, 0.076f, 0.020f, chestColor)
                part(0.003f, 0.172f, 0.062f, 0.076f, 0.020f, chestColor)
                // Abdominals (six-pack grid)
                val absColor = regionColor(StatsMuscleRegion.ABS)
                for (row in 0..2) {
                    val y = 0.258f + row * 0.042f
                    part(-0.050f, y, 0.045f, 0.034f, 0.010f, absColor)
                    part(0.005f, y, 0.045f, 0.034f, 0.010f, absColor)
                }
            } else {
                // Traps / upper back + lats
                val backColor = regionColor(StatsMuscleRegion.BACK)
                part(-0.076f, 0.164f, 0.152f, 0.082f, 0.024f, backColor)
                part(-0.081f, 0.238f, 0.060f, 0.104f, 0.020f, backColor)
                part(0.021f, 0.238f, 0.060f, 0.104f, 0.020f, backColor)
                // Glutes
                val gluteColor = regionColor(StatsMuscleRegion.GLUTES)
                part(-0.079f, 0.354f, 0.075f, 0.076f, 0.030f, gluteColor)
                part(0.004f, 0.354f, 0.075f, 0.076f, 0.030f, gluteColor)
            }

            // Quadriceps / hamstrings overlay
            for (sign in listOf(-1f, 1f)) {
                val thighX = cx + sign * 0.045f * u - 0.030f * u
                drawRoundRect(
                    color = regionColor(StatsMuscleRegion.THIGHS),
                    topLeft = Offset(thighX, top + 0.446f * u),
                    size = Size(0.060f * u, 0.214f * u),
                    cornerRadius = CornerRadius(0.022f * u, 0.022f * u),
                )
                val calfX = cx + sign * 0.046f * u - 0.024f * u
                drawRoundRect(
                    color = regionColor(StatsMuscleRegion.CALVES),
                    topLeft = Offset(calfX, top + 0.692f * u),
                    size = Size(0.048f * u, 0.162f * u),
                    cornerRadius = CornerRadius(0.018f * u, 0.018f * u),
                )
            }
        }

        figure(cx = size.width * 0.28f, back = false)
        figure(cx = size.width * 0.72f, back = true)
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyHint(text: String) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FocusExerciseCard(
    focus: FocusExerciseUi,
    metric: StatsPerformanceMetric,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stat = focus.current
    val previous = focus.previous
    val primaryValue = when {
        stat == null -> 0.0
        metric == StatsPerformanceMetric.ONE_RM -> stat.estimatedOneRm
        else -> stat.maxWeightKg
    }
    val previousValue = previous?.let {
        if (metric == StatsPerformanceMetric.ONE_RM) it.estimatedOneRm else it.maxWeightKg
    } ?: 0.0
    val bestSet = when {
        stat == null -> null
        metric == StatsPerformanceMetric.ONE_RM -> stat.bestOneRmSet
        else -> stat.heaviestSet
    }
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExerciseThumbnail(exercise = focus.exercise, size = 40.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = focus.exercise.shownName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(
                            R.string.stats_focus_remove,
                            focus.exercise.shownName,
                        ),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (stat == null) "—" else formatAmount(primaryValue),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "kg",
                    modifier = Modifier.padding(bottom = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(2.dp))
            if (stat == null) {
                Text(
                    text = stringResource(R.string.stats_focus_no_data),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (bestSet != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.stats_best_set_detail_short,
                            formatAmount(bestSet.weightKg),
                            bestSet.reps,
                        ),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${bestSet.date.monthValue}/${bestSet.date.dayOfMonth}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.stats_best_set_none),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (stat != null && previousValue > 0.0) {
                Spacer(Modifier.height(2.dp))
                ChangeNote(primaryValue, previousValue)
            }
        }
    }
}

@Composable
private fun AddFocusExerciseDialog(
    query: String,
    results: List<ExerciseEntity>,
    onQueryChange: (String) -> Unit,
    onAdd: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stats_focus_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.stats_focus_search_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                if (results.isEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_focus_search_empty),
                        modifier = Modifier.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(items = results, key = { exercise -> "focus-search-${exercise.id}" }) { exercise ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onAdd(exercise.id) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ExerciseThumbnail(exercise = exercise, size = 40.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exercise.shownName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val secondary = listOfNotNull(
                                        exercise.bodyPart?.takeIf { it.isNotBlank() },
                                        exercise.equipment?.takeIf { it.isNotBlank() },
                                    ).joinToString(" · ")
                                    if (secondary.isNotEmpty()) {
                                        Text(
                                            text = secondary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.stats_focus_add),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun CustomRangeDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
) {
    var startText by rememberSaveable { mutableStateOf(initialStart.toString()) }
    var endText by rememberSaveable { mutableStateOf(initialEnd.toString()) }
    var showError by rememberSaveable { mutableStateOf(false) }

    val parsedStart = parseDate(startText)
    val parsedEnd = parseDate(endText)
    val startInvalid = parsedStart == null
    val endInvalid = parsedEnd == null || (parsedStart != null && parsedEnd.isBefore(parsedStart))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stats_custom_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.stats_custom_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.stats_start_date)) },
                    singleLine = true,
                    isError = showError && startInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.stats_end_date)) },
                    singleLine = true,
                    isError = showError && endInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                if (showError && (startInvalid || endInvalid)) {
                    Text(
                        text = stringResource(R.string.stats_custom_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (parsedStart != null && parsedEnd != null && !parsedEnd.isBefore(parsedStart)) {
                        onConfirm(parsedStart, parsedEnd)
                    } else {
                        showError = true
                    }
                },
            ) {
                Text(stringResource(R.string.stats_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun parseDate(value: String): LocalDate? = try {
    LocalDate.parse(value.trim())
} catch (_: DateTimeParseException) {
    null
}

private fun formatRange(range: DateRange): String {
    val start = range.start
    val end = range.end
    return if (start.year == end.year) {
        "${start.year}年${start.monthValue}月${start.dayOfMonth}日 - ${end.monthValue}月${end.dayOfMonth}日"
    } else {
        "${start.year}年${start.monthValue}月${start.dayOfMonth}日 - " +
            "${end.year}年${end.monthValue}月${end.dayOfMonth}日"
    }
}

private fun formatRangeIso(range: DateRange): String =
    "${range.start} — ${range.end}"

private fun statsPeriodTitle(period: StatsPeriod, range: DateRange): String = when (period) {
    StatsPeriod.WEEK ->
        "${range.start.monthValue}月${range.start.dayOfMonth}日 - " +
            "${range.end.monthValue}月${range.end.dayOfMonth}日"
    StatsPeriod.MONTH -> "${range.start.year}年${range.start.monthValue}月"
    StatsPeriod.QUARTER ->
        "${range.start.year}年 第${(range.start.monthValue - 1) / 3 + 1}季度"
    StatsPeriod.YEAR -> "${range.start.year}年"
    StatsPeriod.RECENT -> "最近 30 天"
    StatsPeriod.CUSTOM -> "自定义范围"
}

private fun shortDate(date: LocalDate): String = "${date.monthValue}/${date.dayOfMonth}"

private fun formatStatsDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis.coerceAtLeast(0L) / 1000L
    if (totalSeconds < 60L) return "${totalSeconds}秒"
    val minutes = totalSeconds / 60L
    return if (minutes >= 60L) "${minutes / 60L}时${minutes % 60L}分" else "${minutes}分"
}
