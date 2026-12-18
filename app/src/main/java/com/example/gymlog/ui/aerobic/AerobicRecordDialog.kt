package com.example.gymlog.ui.aerobic

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.AerobicRecord
import com.example.gymlog.ui.ai.AiDatePickerDialog
import com.example.gymlog.ui.calendar.formatAmount
import java.time.LocalDate

/** 主页/日历/训练页共用的有氧记录对话框：新增、编辑、删除同一套表单与状态。 */
@Composable
fun AerobicRecordDialogHost(
    uiState: AerobicRecordUiState,
    viewModel: AerobicRecordViewModel,
) {
    if (!uiState.dialogVisible) return
    AerobicRecordDialog(
        uiState = uiState,
        onDismiss = viewModel::dismissDialog,
        onDateChange = viewModel::updateDate,
        onTypeChange = viewModel::updateType,
        onDurationChange = viewModel::updateDuration,
        onCaloriesChange = viewModel::updateCalories,
        onDistanceChange = viewModel::updateDistance,
        onNoteChange = viewModel::updateNote,
        onSave = viewModel::save,
        onEdit = viewModel::editRecord,
        onCancelEdit = viewModel::cancelEdit,
        onRequestDelete = viewModel::requestDelete,
        onCancelDelete = viewModel::cancelDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onManageTypes = viewModel::openTypeManager,
    )
    AerobicTypeManagementDialogHost(
        uiState = uiState,
        viewModel = viewModel,
    )
}

@Composable
fun AerobicRecordDialog(
    uiState: AerobicRecordUiState,
    onDismiss: () -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onTypeChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onDistanceChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onEdit: (AerobicRecord) -> Unit,
    onCancelEdit: () -> Unit,
    onRequestDelete: (AerobicRecord) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onManageTypes: () -> Unit,
) {
    var datePickerVisible by remember { mutableStateOf(false) }
    val records = uiState.recordsForFormDate
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.aerobic_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.aerobic_date_label, uiState.formDate.toString()),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { datePickerVisible = true }) {
                        Text(stringResource(R.string.aerobic_pick_date))
                    }
                }
                Text(
                    text = stringResource(R.string.aerobic_records_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                if (records.isEmpty()) {
                    Text(
                        text = stringResource(R.string.aerobic_empty_day),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    records.forEach { record ->
                        AerobicRecordRow(
                            record = record,
                            onEdit = { onEdit(record) },
                            onDelete = { onRequestDelete(record) },
                        )
                    }
                }
                Text(
                    text = stringResource(
                        if (uiState.isEditing) R.string.aerobic_edit_title else R.string.aerobic_add_title,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.aerobic_type_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onManageTypes) {
                        Text(stringResource(R.string.aerobic_manage_types))
                    }
                }
                val typeOptions = if (
                    uiState.typeInput.isNotBlank() && uiState.typeInput !in uiState.typeOptions
                ) {
                    uiState.typeOptions + uiState.typeInput
                } else {
                    uiState.typeOptions
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    typeOptions.forEach { type ->
                        FilterChip(
                            selected = uiState.typeInput == type,
                            onClick = { onTypeChange(type) },
                            label = { Text(type) },
                        )
                    }
                }
                OutlinedTextField(
                    value = uiState.durationInput,
                    onValueChange = onDurationChange,
                    label = { Text(stringResource(R.string.aerobic_duration_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.caloriesInput,
                        onValueChange = onCaloriesChange,
                        label = { Text(stringResource(R.string.aerobic_calories_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = uiState.distanceInput,
                        onValueChange = onDistanceChange,
                        label = { Text(stringResource(R.string.aerobic_distance_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = uiState.noteInput,
                    onValueChange = onNoteChange,
                    label = { Text(stringResource(R.string.aerobic_note_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                uiState.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uiState.isEditing) {
                        TextButton(onClick = onCancelEdit) {
                            Text(stringResource(R.string.aerobic_cancel_edit))
                        }
                    }
                    Button(onClick = onSave, enabled = !uiState.isSaving) {
                        Text(
                            stringResource(
                                if (uiState.isEditing) R.string.aerobic_save_edit else R.string.aerobic_save,
                            ),
                        )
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

    if (datePickerVisible) {
        AiDatePickerDialog(
            initialDate = uiState.formDate,
            title = stringResource(R.string.aerobic_pick_date_title),
            onDismiss = { datePickerVisible = false },
            onConfirm = { date ->
                onDateChange(date)
                datePickerVisible = false
            },
        )
    }

    uiState.pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(R.string.aerobic_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.aerobic_delete_confirm_message,
                        record.date.toString(),
                        record.type,
                        record.durationMinutes,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete, enabled = !uiState.isSaving) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun AerobicRecordRow(
    record: AerobicRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${record.type} · ${record.durationMinutes} ${stringResource(R.string.aerobic_minutes_unit)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            val metrics = buildList {
                record.calories?.let { add("$it kcal") }
                record.distanceKm?.let { add("${formatAmount(it)} km") }
            }
            if (metrics.isNotEmpty()) {
                Text(
                    text = metrics.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            record.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(
            onClick = onEdit,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(stringResource(R.string.aerobic_edit_record))
        }
        TextButton(
            onClick = onDelete,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.delete),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
