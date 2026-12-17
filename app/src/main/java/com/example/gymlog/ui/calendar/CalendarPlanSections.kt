package com.example.gymlog.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.RestDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.ui.components.ExerciseThumbnail
import java.time.LocalDate

@Composable
fun CalendarEmptyState(
    date: LocalDate,
    onStartStrength: () -> Unit,
    onStartCardio: () -> Unit,
    onImportPlan: () -> Unit,
    onAddRestDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.size(140.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(62.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.calendar_empty_message),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalendarEmptyActionButton(
                label = stringResource(R.string.calendar_empty_start_strength),
                onClick = onStartStrength,
            )
            CalendarEmptyActionButton(
                label = stringResource(R.string.calendar_empty_start_cardio),
                onClick = onStartCardio,
            )
            CalendarEmptyActionButton(
                label = stringResource(R.string.calendar_empty_import_plan),
                onClick = onImportPlan,
            )
            CalendarEmptyActionButton(
                label = stringResource(R.string.calendar_empty_add_rest_day),
                onClick = onAddRestDay,
            )
        }
        Spacer(Modifier.height(26.dp))
        Text(
            text = stringResource(R.string.calendar_no_schedule_date, date.toString()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CalendarEmptyActionButton(
    label: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text(label)
    }
}

@Composable
fun RestDaySection(
    restDay: RestDayEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = restColorFromHex(restDay.colorHex)
    val onColor = if (color.luminance() > 0.52f) Color.Black else Color.White
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = 0.13f),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(color)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = restDay.reason,
                        color = onColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.rest_day_edit))
                }
                TextButton(onClick = onDelete) {
                    Text(
                        text = stringResource(R.string.rest_day_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.rest_day_reason_line, restDay.reason),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun PlanRulesDialog(
    planName: String,
    notes: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.plan_rules_title, planName)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
fun DayPlanSection(
    planName: String,
    days: List<PlanDayEntity>,
    entries: List<PlanEntryEntity>,
    actualGroups: List<ExerciseGroup>,
    exercises: List<ExerciseEntity>,
    rulesAvailable: Boolean,
    onFillAll: () -> Unit,
    onFillEntry: (PlanEntryEntity) -> Unit,
    onToggleCompleted: (PlanEntryEntity) -> Unit,
    onPreviewMedia: (ExerciseEntity) -> Unit,
    onReplacePlanAction: (PlanEntryEntity) -> Unit,
    onViewRules: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusLines = days.flatMap { day ->
        listOfNotNull(
            day.focus?.takeIf { it.isNotBlank() }?.let {
                stringResource(R.string.plan_focus_line, it)
            },
            day.notes?.takeIf { it.isNotBlank() }?.let {
                stringResource(R.string.plan_focus_note_line, it)
            },
        )
    }.distinct()
    val actualByKey = actualGroups.associateBy { PlanTextParsing.normalizeName(it.exerciseName) }
    val exercisesById = exercises.associateBy { it.id }
    val missingCount = entries.count { entry ->
        actualByKey[PlanTextParsing.normalizeName(entry.exerciseName)]?.sets.isNullOrEmpty()
    }
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.plan_day_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = planName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (rulesAvailable) {
                    TextButton(onClick = onViewRules) {
                        Text(stringResource(R.string.plan_rules_button))
                    }
                }
            }
            focusLines.forEach { line ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            entries.forEachIndexed { index, entry ->
                val actual = actualByKey[PlanTextParsing.normalizeName(entry.exerciseName)]
                PlanEntryRow(
                    entry = entry,
                    actualGroup = actual,
                    libraryExercise = entry.exerciseId?.let { exercisesById[it] },
                    onFill = { onFillEntry(entry) },
                    onToggleCompleted = { onToggleCompleted(entry) },
                    onPreviewMedia = onPreviewMedia,
                    onReplaceAction = { onReplacePlanAction(entry) },
                )
                if (index < entries.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (missingCount > 0) {
                Button(
                    onClick = onFillAll,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(stringResource(R.string.plan_fill_today))
                }
            } else {
                Text(
                    text = stringResource(R.string.plan_all_filled),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun PlanEntryRow(
    entry: PlanEntryEntity,
    actualGroup: ExerciseGroup?,
    libraryExercise: ExerciseEntity?,
    onFill: () -> Unit,
    onToggleCompleted: () -> Unit,
    onPreviewMedia: (ExerciseEntity) -> Unit,
    onReplaceAction: () -> Unit,
) {
    val actualSets = actualGroup?.sets?.size ?: 0
    val actualDone = actualGroup?.sets?.count { it.done } ?: 0
    val actualVolume = actualGroup?.sets
        ?.filter { it.setType == SetType.DEFAULT }
        ?.sumOf { it.weightKg * it.reps } ?: 0.0
    val targetCore = entry.targetRaw?.takeIf { it.isNotBlank() } ?: run {
        val parts = mutableListOf<String>()
        entry.targetSets?.let { parts.add("$it 组") }
        entry.targetReps?.let { reps ->
            parts.add(
                if (entry.targetRepsMax != null) "$reps–${entry.targetRepsMax} 次" else "$reps 次",
            )
        }
        entry.targetDurationSeconds?.let { parts.add("$it 秒") }
        entry.targetDistanceMeters?.let { parts.add("$it 米") }
        parts.joinToString(" × ").ifBlank { "按计划" }
    }
    val targetWeight = entry.targetWeightText?.takeIf { it.isNotBlank() }
    val targetLine = buildString {
        append(targetCore)
        if (targetWeight != null) append(" · ").append(targetWeight)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.exerciseName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(
                onClick = onToggleCompleted,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(
                        if (entry.completed) R.string.plan_marked_done else R.string.plan_mark_done,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.completed) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (libraryExercise != null) {
                ExerciseThumbnail(
                    exercise = libraryExercise,
                    size = 42.dp,
                    onClick = { onPreviewMedia(libraryExercise) },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.plan_action_matched_to, libraryExercise.name),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(
                    onClick = { onPreviewMedia(libraryExercise) },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.view_gif),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.plan_action_unmatched),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            TextButton(
                onClick = onReplaceAction,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.plan_change_action),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.plan_target_line, targetLine),
            style = MaterialTheme.typography.bodySmall,
        )
        if (!entry.notes.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.plan_entry_notes, entry.notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (actualSets == 0) {
                    stringResource(R.string.plan_actual_empty)
                } else {
                    stringResource(
                        R.string.plan_actual_progress,
                        actualSets,
                        (entry.targetSets ?: actualSets).coerceAtLeast(1),
                        actualDone,
                        formatAmount(actualVolume),
                    )
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = if (actualSets == 0) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            if (actualSets == 0) {
                TextButton(
                    onClick = onFill,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.plan_fill_entry),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
