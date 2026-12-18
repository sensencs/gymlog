package com.example.gymlog.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import com.example.gymlog.data.local.shownName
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

/** 某天计划的紧凑标题/规则入口；不再重复列出整个“今日计划”下拉区。 */
@Composable
fun DayPlanHeader(
    planName: String,
    focusText: String,
    rulesAvailable: Boolean,
    onViewRules: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (planName.isBlank()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = planName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (focusText.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = focusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (rulesAvailable) {
                TextButton(onClick = onViewRules) {
                    Text(stringResource(R.string.plan_rules_button))
                }
            }
        }
    }
}

/** 只有计划、尚未生成实际组的动作卡片。 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun PlannedActionCard(
    action: CalendarDayAction,
    onFill: () -> Unit,
    onPreviewMedia: (ExerciseEntity) -> Unit,
    onReplaceAction: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (action.planEntry == null) return
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .combinedClickable(onClick = {}, onLongClick = onLongPress),
    ) {
        PlanEntryRow(
            action = action,
            onFill = onFill,
            onPreviewMedia = onPreviewMedia,
            onReplaceAction = onReplaceAction,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun PlanEntryRow(
    action: CalendarDayAction,
    onFill: () -> Unit,
    onPreviewMedia: (ExerciseEntity) -> Unit,
    onReplaceAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = action.planEntry ?: return
    val libraryExercise = action.libraryExercise
    val actualSets = action.actualSets
    val actualDone = action.actualDone
    val targetLine = action.targetText.orEmpty()
    Column(
        modifier = modifier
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
            Text(
                text = when {
                    actualSets == 0 -> stringResource(R.string.action_not_started)
                    action.isCompleted -> stringResource(R.string.action_completed)
                    else -> stringResource(
                        R.string.action_completion_progress,
                        actualDone,
                        actualSets,
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (action.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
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
                    text = stringResource(R.string.plan_action_matched_to, libraryExercise.shownName),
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
        if (!action.notes.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.plan_entry_notes, action.notes),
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
                        action.targetSets,
                        actualDone,
                        formatAmount(action.actualVolume),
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
