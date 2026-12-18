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
fun ActionSortDialog(
    action: CalendarDayAction,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDismiss: () -> Unit,
) {
    val actionName = action.libraryExercise?.shownName
        ?: action.planEntry?.exerciseName
        ?: action.actualGroup?.exerciseName
        ?: ""
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    R.string.action_sort_title,
                    actionName.ifBlank { stringResource(R.string.replace_exercise_title) },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.action_sort_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onMoveUp,
                        enabled = action.canMoveUp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.move_up))
                    }
                    Spacer(Modifier.width(0.dp))
                    OutlinedButton(
                        onClick = onMoveDown,
                        enabled = action.canMoveDown,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.move_down))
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
