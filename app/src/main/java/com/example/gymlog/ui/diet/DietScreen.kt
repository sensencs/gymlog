package com.example.gymlog.ui.diet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.domain.model.DietMealSection
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import java.time.LocalDate

@Composable
fun DietScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DietViewModel = viewModel(),
    initialDate: LocalDate? = null,
    initialMealType: MealType? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(onBack = onBack)
    LaunchedEffect(initialDate, initialMealType) {
        viewModel.selectDate(initialDate ?: LocalDate.now())
        if (initialMealType != null) {
            viewModel.openFoodForm(initialMealType)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Text(
                text = stringResource(R.string.diet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "diet-date") {
                DietDateSelector(
                    date = uiState.selectedDate,
                    onPrevious = viewModel::previousDay,
                    onNext = viewModel::nextDay,
                    onToday = viewModel::goToday,
                )
            }
            item(key = "diet-water") {
                WaterIntakeCard(
                    water = uiState.water,
                    onAdd = viewModel::addWater,
                    onOpenGoalEditor = viewModel::openWaterGoalEditor,
                    onDragFraction = viewModel::updateWaterFromCupDrag,
                    onOpenTotalEditor = viewModel::openWaterTotalEditor,
                    onTotalInputChange = viewModel::updateWaterTotalInput,
                    onSaveTotal = viewModel::saveWaterTotalEditor,
                    onDismissTotalEditor = viewModel::dismissWaterTotalEditor,
                )
            }
            item(key = "diet-total") {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = stringResource(R.string.diet_total_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.diet_kcal_value, uiState.totalCalories),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(
                                R.string.diet_macros_inline,
                                formatMacroGrams(uiState.totalProteinGrams),
                                formatMacroGrams(uiState.totalFatGrams),
                                formatMacroGrams(uiState.totalCarbsGrams),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (uiState.isLoading) {
                item(key = "diet-loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            uiState.error?.let { message ->
                item(key = "diet-error") {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            items(uiState.meals, key = { it.mealType.name }) { section ->
                DietMealCard(
                    section = section,
                    onAdd = {
                        viewModel.openFoodForm(section.mealType)
                    },
                    onEdit = { record -> viewModel.openFoodForm(record.mealType, record) },
                    onDelete = viewModel::deleteFood,
                )
            }
        }
    }

    uiState.foodForm?.let { form ->
        DietFoodDialog(
            form = form,
            error = uiState.formError,
            onFoodNameChange = viewModel::updateFoodName,
            onFoodSelected = viewModel::selectFoodCandidate,
            onStartManualEntry = viewModel::startManualEntry,
            onPortionAmountChange = viewModel::updatePortionAmount,
            onPortionUnitChange = viewModel::updatePortionUnit,
            onResetAutoNutrition = viewModel::resetAutoNutrition,
            onAmountChange = viewModel::updateAmount,
            onCaloriesChange = viewModel::updateCalories,
            onProteinChange = viewModel::updateProtein,
            onFatChange = viewModel::updateFat,
            onCarbsChange = viewModel::updateCarbs,
            onNoteChange = viewModel::updateNote,
            onSave = { viewModel.saveFood() },
            onDismiss = viewModel::dismissFoodForm,
        )
    }
    if (uiState.water.goalDialogVisible) {
        WaterGoalDialog(
            goalInput = uiState.water.goalInput,
            error = uiState.water.goalError,
            onValueChange = viewModel::updateWaterGoalInput,
            onSave = viewModel::saveWaterGoal,
            onDismiss = viewModel::dismissWaterGoalEditor,
        )
    }
}

@Composable
private fun DietDateSelector(
    date: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.diet_previous_day),
                )
            }
            Text(
                text = formatDietDate(date),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.diet_next_day),
                )
            }
        }
        if (date != LocalDate.now()) {
            TextButton(onClick = onToday) {
                Text(stringResource(R.string.diet_today))
            }
        }
    }
}

@Composable
private fun DietMealCard(
    section: DietMealSection,
    onAdd: () -> Unit,
    onEdit: (DietRecord) -> Unit,
    onDelete: (Long) -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = mealTitle(section.mealType),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.diet_kcal_value, section.subtotalCalories),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            R.string.diet_macros_inline,
                            formatMacroGrams(section.subtotalProteinGrams),
                            formatMacroGrams(section.subtotalFatGrams),
                            formatMacroGrams(section.subtotalCarbsGrams),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (section.records.isEmpty()) {
                Spacer(Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.diet_meal_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                section.records.forEach { record ->
                    DietFoodRow(
                        record = record,
                        onEdit = { onEdit(record) },
                        onDelete = { onDelete(record.id) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onAdd) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.diet_add_food))
                }
            }
        }
    }
}

@Composable
private fun DietFoodRow(
    record: DietRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.foodName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            val detail = listOfNotNull(
                record.amount.takeIf { it.isNotBlank() },
                record.note?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (record.calories == null) {
                    "— kcal"
                } else {
                    stringResource(R.string.diet_kcal_value, record.calories)
                },
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = stringResource(
                    R.string.diet_macros_inline,
                        formatMacroGrams(record.proteinGrams),
                        formatMacroGrams(record.fatGrams),
                        formatMacroGrams(record.carbsGrams),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.diet_edit_food, record.foodName),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.diet_delete_food, record.foodName),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
