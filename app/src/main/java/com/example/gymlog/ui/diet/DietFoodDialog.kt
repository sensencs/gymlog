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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.MealType

/** 添加一条饮食记录的表单；只负责收集输入，校验在 DietViewModel。 */
@Composable
fun DietFoodDialog(
    mealType: MealType,
    error: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (foodName: String, amount: String, caloriesText: String, note: String) -> Unit,
) {
    var foodName by rememberSaveable(mealType) { mutableStateOf("") }
    var amount by rememberSaveable(mealType) { mutableStateOf("") }
    var caloriesText by rememberSaveable(mealType) { mutableStateOf("") }
    var note by rememberSaveable(mealType) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            onClearError()
            onDismiss()
        },
        title = { Text(stringResource(R.string.diet_add_food_title, mealTitle(mealType))) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = foodName,
                    onValueChange = {
                        foodName = it
                        onClearError()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_food_name_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        onClearError()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_amount_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = {
                        caloriesText = it.filter { ch -> ch.isDigit() }.take(6)
                        onClearError()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.diet_calories_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        onClearError()
                    },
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
            TextButton(onClick = { onConfirm(foodName, amount, caloriesText, note) }) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClearError()
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
