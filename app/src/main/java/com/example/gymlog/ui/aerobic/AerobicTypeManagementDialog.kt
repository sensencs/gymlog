package com.example.gymlog.ui.aerobic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.domain.model.AerobicType
import com.example.gymlog.domain.model.DEFAULT_AEROBIC_TYPES

@Composable
fun AerobicTypeManagementDialogHost(
    uiState: AerobicRecordUiState,
    viewModel: AerobicRecordViewModel,
) {
    if (!uiState.typeManagerVisible) return
    AerobicTypeManagementDialog(
        uiState = uiState,
        onDismiss = viewModel::dismissTypeManager,
        onNameChange = viewModel::updateTypeNameInput,
        onSave = viewModel::saveType,
        onEdit = viewModel::startEditType,
        onCancelEdit = viewModel::cancelEditType,
        onRequestDelete = viewModel::requestDeleteType,
        onCancelDelete = viewModel::cancelDeleteType,
        onConfirmDelete = viewModel::confirmDeleteType,
    )
}

@Composable
private fun AerobicTypeManagementDialog(
    uiState: AerobicRecordUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onEdit: (AerobicType) -> Unit,
    onCancelEdit: () -> Unit,
    onRequestDelete: (AerobicType) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.aerobic_custom_types_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.aerobic_builtin_types_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = DEFAULT_AEROBIC_TYPES.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.aerobic_custom_types_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                if (uiState.customTypes.isEmpty()) {
                    Text(
                        text = stringResource(R.string.aerobic_no_custom_types),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    uiState.customTypes.forEach { type ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = type.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { onEdit(type) },
                                enabled = !uiState.isSaving,
                            ) {
                                Text(stringResource(R.string.aerobic_edit_record))
                            }
                            TextButton(
                                onClick = { onRequestDelete(type) },
                                enabled = !uiState.isSaving,
                            ) {
                                Text(
                                    text = stringResource(R.string.delete),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(
                        if (uiState.isEditingType) {
                            R.string.aerobic_edit_type_label
                        } else {
                            R.string.aerobic_new_type_label
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = uiState.typeNameInput,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.aerobic_type_name_label)) },
                    singleLine = true,
                    isError = uiState.typeErrorMessage != null,
                    supportingText = uiState.typeErrorMessage?.let { message ->
                        { Text(message) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uiState.isEditingType) {
                        TextButton(onClick = onCancelEdit, enabled = !uiState.isSaving) {
                            Text(stringResource(R.string.aerobic_type_cancel_edit))
                        }
                    }
                    Button(onClick = onSave, enabled = !uiState.isSaving) {
                        Text(
                            stringResource(
                                if (uiState.isEditingType) {
                                    R.string.aerobic_type_save_edit
                                } else {
                                    R.string.aerobic_type_save
                                },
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

    uiState.pendingDeleteType?.let { type ->
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(R.string.aerobic_type_delete_title)) },
            text = {
                Text(stringResource(R.string.aerobic_type_delete_message, type.name))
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
