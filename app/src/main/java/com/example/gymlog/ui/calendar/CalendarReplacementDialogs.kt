package com.example.gymlog.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.data.local.shownName
import java.time.LocalDate

@Composable
fun ExerciseReplacementConfirmDialog(
    preview: ExerciseReplacementPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val targetName = preview.targetExercise.shownName
    val planDates = preview.planEntriesToUpdate
        .map { LocalDate.ofEpochDay(it.workoutDate) }
        .distinct()
        .sorted()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.replace_action_confirm_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.replace_action_confirm_from_to,
                        preview.oldExerciseName.ifBlank { "—" },
                        targetName,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (preview.oldSetCount > 0) {
                    Text(
                        text = stringResource(
                            R.string.replace_action_confirm_actual,
                            preview.oldSetCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (preview.planEntriesToUpdate.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.replace_action_confirm_plan_count,
                            preview.planEntriesToUpdate.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val datesText = if (planDates.size > 8) {
                        planDates.take(8).joinToString("、") { it.toString() } +
                            " …（共 ${planDates.size} 天）"
                    } else {
                        planDates.joinToString("、") { it.toString() }
                    }
                    Text(
                        text = stringResource(R.string.replace_action_confirm_plan_dates, datesText),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (preview.oldSetCount == 0) {
                    Text(
                        text = stringResource(R.string.replace_action_confirm_no_targets),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                preview.aliasSourceName?.takeIf { it.isNotBlank() }?.let { alias ->
                    if (alias != targetName) {
                        Text(
                            text = stringResource(
                                R.string.replace_action_confirm_alias,
                                alias,
                                targetName,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.replace_action_confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
fun DayActionDeleteDialog(
    action: CalendarDayAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val actionName = action.libraryExercise?.shownName
        ?: action.planEntry?.exerciseName
        ?: action.actualGroup?.exerciseName
        ?: ""
    val hasPlan = action.planEntry != null
    val hasActual = action.actualGroup != null
    val message = when {
        hasPlan && hasActual -> stringResource(
            R.string.day_action_delete_both,
            actionName,
            action.actualSets,
        )
        hasPlan -> stringResource(R.string.day_action_delete_plan_only, actionName)
        else -> stringResource(
            R.string.day_action_delete_actual_only,
            actionName,
            action.actualSets,
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.day_action_delete_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
