package com.example.gymlog.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gymlog.R

/** 每日饮食目标编辑弹窗：只渲染 HomeUiState 中的编辑草稿与错误，校验/持久化在 ViewModel/UseCase。 */
@Composable
fun DietGoalsDialog(
    editor: DietGoalEditorState,
    onValueChange: (DietGoalField, String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.diet_goal_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.diet_goal_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GoalField(
                    value = editor.proteinText,
                    label = stringResource(R.string.diet_goal_protein_label),
                    isError = editor.error != null,
                    onValueChange = { onValueChange(DietGoalField.PROTEIN, it) },
                )
                GoalField(
                    value = editor.carbsText,
                    label = stringResource(R.string.diet_goal_carbs_label),
                    isError = editor.error != null,
                    onValueChange = { onValueChange(DietGoalField.CARBS, it) },
                )
                GoalField(
                    value = editor.fatText,
                    label = stringResource(R.string.diet_goal_fat_label),
                    isError = editor.error != null,
                    onValueChange = { onValueChange(DietGoalField.FAT, it) },
                )
                GoalField(
                    value = editor.waterText,
                    label = stringResource(R.string.diet_goal_water_label),
                    isError = editor.error != null,
                    onValueChange = { onValueChange(DietGoalField.WATER, it) },
                )
                editor.error?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(stringResource(R.string.save))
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
private fun GoalField(
    value: String,
    label: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}
