package com.example.gymlog.ui.diet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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

/**
 * 添加/编辑饮食记录：所有输入值和校验错误都来自 DietViewModel UiState，
 * 本 Composable 只渲染字段并把输入事件回传 ViewModel。
 */
@Composable
fun DietFoodDialog(
    form: DietFoodFormState,
    error: String?,
    onFoodNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onFatChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (form.editingId != null) {
                        R.string.diet_edit_food_title
                    } else {
                        R.string.diet_add_food_title
                    },
                    mealTitle(form.mealType),
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.foodName,
                    onValueChange = onFoodNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_food_name_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = form.amount,
                    onValueChange = onAmountChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_amount_label)) },
                    singleLine = true,
                )
                if (form.matchedFoodName != null) {
                    Text(
                        text = stringResource(R.string.diet_estimated_from, form.matchedFoodName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (form.foodName.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.diet_not_estimated_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = form.caloriesText,
                    onValueChange = onCaloriesChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_calories_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = form.proteinText,
                    onValueChange = onProteinChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_protein_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    value = form.fatText,
                    onValueChange = onFatChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_fat_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    value = form.carbsText,
                    onValueChange = onCarbsChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_carbs_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    value = form.note,
                    onValueChange = onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_note_label)) },
                    singleLine = true,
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
                Text(stringResource(if (form.editingId != null) R.string.save else R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
