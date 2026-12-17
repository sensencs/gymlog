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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.gymlog.data.StatsPeriod
import com.example.gymlog.ui.calendar.formatAmount
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale

@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "stats-title") {
            Text(
                text = stringResource(R.string.stats_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        item(key = "stats-periods") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatsPeriod.entries.forEach { period ->
                        PeriodChip(
                            label = stringResource(periodLabelRes(period)),
                            selected = uiState.period == period,
                            onClick = {
                                if (period == StatsPeriod.CUSTOM) {
                                    showCustomDialog = true
                                } else {
                                    viewModel.selectPeriod(period)
                                }
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = viewModel::showPreviousPeriod) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.stats_previous_period),
                        )
                    }
                    Text(
                        text = formatRange(uiState.range),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    IconButton(onClick = viewModel::showNextPeriod) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.stats_next_period),
                        )
                    }
                }
            }
        }

        item(key = "stats-volume") {
            VolumeSummaryCard(
                totalVolume = uiState.current.totalVolume,
                previousVolume = uiState.previous.totalVolume,
            )
        }

        item(key = "stats-metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCard(
                    title = stringResource(R.string.stats_training_days),
                    value = uiState.current.trainingDays.toString(),
                    unit = stringResource(R.string.stats_unit_days),
                    current = uiState.current.trainingDays.toDouble(),
                    previous = uiState.previous.trainingDays.toDouble(),
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = stringResource(R.string.stats_formal_sets),
                    value = uiState.current.completedFormalSets.toString(),
                    unit = stringResource(R.string.stats_unit_sets),
                    current = uiState.current.completedFormalSets.toDouble(),
                    previous = uiState.previous.completedFormalSets.toDouble(),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item(key = "stats-trend-title") {
            SectionHeader(
                title = stringResource(R.string.stats_trend_title),
                subtitle = stringResource(R.string.stats_trend_subtitle),
            )
        }
        item(key = "stats-trend") {
            VolumeChartCard(uiState.current.dailyVolumes)
        }

        item(key = "stats-exercise-title") {
            SectionHeader(
                title = stringResource(R.string.stats_exercise_title),
                subtitle = stringResource(R.string.stats_exercise_subtitle),
            )
        }
        if (uiState.current.exercises.isEmpty()) {
            item(key = "stats-exercise-empty") {
                EmptyHint(stringResource(R.string.stats_exercise_empty))
            }
        } else {
            items(
                items = uiState.current.exercises,
                key = { stat -> "performance-${stat.exerciseId}" },
            ) { stat ->
                ExercisePerformanceCard(stat)
            }
        }

        item(key = "stats-muscle-title") {
            SectionHeader(
                title = stringResource(R.string.stats_muscle_title),
                subtitle = stringResource(R.string.stats_muscle_subtitle),
            )
        }
        if (uiState.current.muscleGroups.isEmpty()) {
            item(key = "stats-muscle-empty") {
                EmptyHint(stringResource(R.string.stats_muscle_empty))
            }
        } else {
            item(key = "stats-muscle-card") {
                MuscleDistributionCard(uiState.current.muscleGroups)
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
}

private fun periodLabelRes(period: StatsPeriod): Int = when (period) {
    StatsPeriod.WEEK -> R.string.stats_period_week
    StatsPeriod.MONTH -> R.string.stats_period_month
    StatsPeriod.QUARTER -> R.string.stats_period_quarter
    StatsPeriod.YEAR -> R.string.stats_period_year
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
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
private fun VolumeSummaryCard(totalVolume: Double, previousVolume: Double) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_total_volume),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatAmount(totalVolume),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "kg",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.stats_volume_formal_only),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            ChangeNote(totalVolume, previousVolume)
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
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            ChangeNote(current, previous)
        }
    }
}

@Composable
private fun VolumeChartCard(points: List<DailyVolumePoint>) {
    val maxVolume = points.maxOfOrNull { it.volume } ?: 0.0
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            if (points.isEmpty() || maxVolume <= 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_trend_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                VolumeBarChart(
                    points = points,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = shortDate(points.first().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.stats_peak, formatAmount(maxVolume)),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = shortDate(points.last().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumeBarChart(
    points: List<DailyVolumePoint>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val maxVolume = points.maxOfOrNull { it.volume } ?: 0.0

    Canvas(modifier = modifier) {
        if (points.isEmpty() || maxVolume <= 0.0) return@Canvas
        val bottom = size.height
        val topPadding = 4.dp.toPx()
        val usableHeight = (size.height - topPadding).coerceAtLeast(1f)
        val slotWidth = size.width / points.size
        val barWidth = (slotWidth * 0.62f).coerceAtLeast(0.8.dp.toPx())

        drawLine(
            color = baselineColor,
            start = Offset(0f, bottom),
            end = Offset(size.width, bottom),
            strokeWidth = 1.dp.toPx(),
        )

        points.forEachIndexed { index, point ->
            if (point.volume > 0.0) {
                val fraction = (point.volume / maxVolume).toFloat().coerceIn(0f, 1f)
                val barHeight = (usableHeight * fraction).coerceAtLeast(2.dp.toPx())
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, bottom - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius((barWidth / 2f).coerceAtMost(4.dp.toPx())),
                )
            }
        }
    }
}

@Composable
private fun ExercisePerformanceCard(stat: ExercisePerformance) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stat.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.stats_formal_sets_count, stat.formalSets),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MetricValue(
                    label = stringResource(R.string.stats_estimated_one_rm),
                    value = stringResource(R.string.stats_weight_value, formatAmount(stat.estimatedOneRm)),
                    modifier = Modifier.weight(1f),
                )
                MetricValue(
                    label = stringResource(R.string.stats_max_weight),
                    value = stringResource(R.string.stats_weight_value, formatAmount(stat.maxWeightKg)),
                    modifier = Modifier.weight(1f),
                )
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
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun MuscleDistributionCard(groups: List<MuscleGroupCount>) {
    val maxSets = groups.maxOfOrNull { it.sets }?.coerceAtLeast(1) ?: 1
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            groups.forEach { group ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.label,
                        modifier = Modifier.width(84.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(
                                    (group.sets.toFloat() / maxSets).coerceIn(0.02f, 1f),
                                )
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.stats_sets_value, group.sets),
                        modifier = Modifier.width(44.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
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
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.stats_end_date)) },
                    singleLine = true,
                    isError = showError && endInvalid,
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

private fun shortDate(date: LocalDate): String = "${date.monthValue}/${date.dayOfMonth}"
