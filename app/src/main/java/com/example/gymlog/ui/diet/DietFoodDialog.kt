package com.example.gymlog.ui.diet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.model.FoodPortionUnit

/**
 * 添加/编辑饮食记录：所有输入值、搜索结果、自动营养值与校验错误都来自 DietViewModel UiState；
 * 本 Composable 只渲染候选/份量/营养字段并把用户事件回传 ViewModel，不自行计算营养。
 */
@Composable
fun DietFoodDialog(
    form: DietFoodFormState,
    error: String?,
    onFoodNameChange: (String) -> Unit,
    onFoodSelected: (FoodNutritionEntry) -> Unit,
    onStartManualEntry: () -> Unit,
    onPortionAmountChange: (String) -> Unit,
    onPortionUnitChange: (FoodPortionUnit) -> Unit,
    onResetAutoNutrition: () -> Unit,
    onAmountChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onFatChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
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
                    placeholder = {
                        if (form.selectedFood == null) {
                            Text(stringResource(R.string.diet_food_search_placeholder))
                        }
                    },
                    singleLine = true,
                )

                val selectedFood = form.selectedFood
                if (selectedFood != null) {
                    Text(
                        text = stringResource(R.string.diet_food_selected, selectedFood.name),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                    )
                    Text(
                        text = per100gText(selectedFood),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.diet_portion_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = form.portionUnit == FoodPortionUnit.GRAMS,
                            onClick = { onPortionUnitChange(FoodPortionUnit.GRAMS) },
                            label = { Text(stringResource(R.string.diet_portion_grams)) },
                        )
                        FilterChip(
                            selected = form.portionUnit == FoodPortionUnit.SERVINGS,
                            onClick = { onPortionUnitChange(FoodPortionUnit.SERVINGS) },
                            label = { Text(stringResource(R.string.diet_portion_servings)) },
                        )
                    }
                    OutlinedTextField(
                        value = form.portionAmountText,
                        onValueChange = onPortionAmountChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.diet_portion_amount_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    if (form.portionUnit == FoodPortionUnit.SERVINGS) {
                        Text(
                            text = stringResource(R.string.diet_portion_servings_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    if (form.foodName.isNotBlank()) {
                        when {
                            form.isSearching -> {
                                Text(
                                    text = stringResource(R.string.diet_food_searching),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                            form.searchCandidates.isNotEmpty() -> {
                                Text(
                                    text = stringResource(R.string.diet_food_candidates_hint),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.primary,
                                )
                                form.searchCandidates.forEach { candidate ->
                                    FoodCandidateRow(
                                        candidate = candidate,
                                        onClick = { onFoodSelected(candidate) },
                                    )
                                }
                                if (!form.isManualEntry) {
                                    TextButton(onClick = onStartManualEntry) {
                                        Text(stringResource(R.string.diet_food_manual_button))
                                    }
                                }
                            }
                            form.searchPerformed -> {
                                Text(
                                    text = stringResource(R.string.diet_food_not_found),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else if (!form.isManualEntry) {
                        Text(
                            text = stringResource(R.string.diet_food_search_initial_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onStartManualEntry) {
                            Text(stringResource(R.string.diet_food_manual_button))
                        }
                    }
                    if (form.isManualEntry) {
                        if (form.editingId != null && !form.isSearching && !form.searchPerformed) {
                            Text(
                                text = stringResource(R.string.diet_manual_edit_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedTextField(
                            value = form.amount,
                            onValueChange = onAmountChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.diet_manual_amount_label)) },
                            singleLine = true,
                        )
                        Text(
                            text = stringResource(R.string.diet_manual_nutrition_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val showNutrition = selectedFood != null || form.isManualEntry
                if (showNutrition) {
                    if (selectedFood != null) {
                        Text(
                            text = stringResource(R.string.diet_auto_nutrition_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        if (!form.caloriesAuto || !form.proteinAuto || !form.fatAuto || !form.carbsAuto) {
                            TextButton(onClick = onResetAutoNutrition) {
                                Text(stringResource(R.string.diet_auto_nutrition_reset))
                            }
                        }
                    }
                    NutritionFields(
                        form = form,
                        onCaloriesChange = onCaloriesChange,
                        onProteinChange = onProteinChange,
                        onFatChange = onFatChange,
                        onCarbsChange = onCarbsChange,
                    )
                }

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
                        color = colorScheme.error,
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

@Composable
private fun FoodCandidateRow(
    candidate: FoodNutritionEntry,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = candidate.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = per100gText(candidate),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun per100gText(food: FoodNutritionEntry): String = stringResource(
    R.string.diet_food_per_100g,
    formatFoodNumber(food.kcalPer100g),
    formatFoodNumber(food.proteinPer100g),
    formatFoodNumber(food.fatPer100g),
    formatFoodNumber(food.carbsPer100g),
)

@Composable
private fun NutritionFields(
    form: DietFoodFormState,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onFatChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
) {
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
}
