package com.example.gymlog.ui.diet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import java.time.LocalDate

/**
 * 饮食页饮水卡片：只渲染 WaterUiState 并回传事件；累计值/目标来自 Room 与 SharedPreferences，
 * 手动输入校验、目标保存均在 DietViewModel。跟随饮食页所选日期切换。
 */
@Composable
fun WaterIntakeCard(
    water: WaterUiState,
    onAdd: (Int) -> Unit,
    onManualInputChange: (String) -> Unit,
    onSubmitManual: () -> Unit,
    onOpenGoalEditor: () -> Unit,
    onSliderValueChange: (Float) -> Unit,
    onOpenTotalEditor: () -> Unit,
    onTotalInputChange: (String) -> Unit,
    onSaveTotal: () -> Unit,
    onDismissTotalEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val progress = if (water.goalMl > 0) {
        (water.totalMl.toFloat() / water.goalMl.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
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
                        text = stringResource(R.string.diet_water_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(
                            if (water.date == LocalDate.now()) {
                                R.string.diet_water_today_label
                            } else {
                                R.string.diet_water_day_label
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onOpenGoalEditor) {
                    Text(stringResource(R.string.diet_water_edit_goal))
                }
            }
            if (water.isEditingTotal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = water.totalInput,
                        onValueChange = onTotalInputChange,
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.diet_water_edit_total_label)) },
                        singleLine = true,
                        isError = water.totalError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Button(onClick = onSaveTotal) {
                        Text(stringResource(R.string.save))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismissTotalEditor) {
                        Text(stringResource(R.string.cancel))
                    }
                }
                water.totalError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.diet_water_progress, water.totalMl, water.goalMl),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenTotalEditor)
                        .padding(vertical = 2.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.diet_water_edit_total_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )
            Slider(
                value = water.totalMl.toFloat().coerceIn(0f, water.sliderMaxMl.toFloat()),
                onValueChange = onSliderValueChange,
                valueRange = 0f..water.sliderMaxMl.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.diet_water_slider_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(200, 300, 500).forEach { amount ->
                    FilledTonalButton(
                        onClick = { onAdd(amount) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    ) {
                        Text(stringResource(R.string.diet_water_quick_add, amount))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = water.manualInput,
                    onValueChange = onManualInputChange,
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.diet_water_manual_label)) },
                    singleLine = true,
                    isError = water.manualError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Button(onClick = onSubmitManual) {
                    Text(stringResource(R.string.diet_water_record_button))
                }
            }
            water.manualError?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun WaterGoalDialog(
    goalInput: String,
    error: String?,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.diet_water_goal_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.diet_water_goal_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_water_goal_field_label)) },
                    singleLine = true,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                error?.let { message ->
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
