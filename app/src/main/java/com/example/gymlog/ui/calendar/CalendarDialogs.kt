package com.example.gymlog.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.ExerciseLabels
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.data.local.ExerciseRecordType
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import com.example.gymlog.domain.model.resolvedMuscleGroup
import com.example.gymlog.domain.model.ExerciseCategoryFilter
import com.example.gymlog.ui.components.ExerciseGifPreviewDialog
import com.example.gymlog.ui.components.ExerciseThumbnail
import com.example.gymlog.ui.components.ExerciseAnimatedMedia
import com.example.gymlog.ui.exercises.ExerciseCategoryChips
import com.example.gymlog.ui.exercises.ExercisePickerViewModel

@Composable
fun ExercisePickerDialog(
    title: String,
    onDismiss: () -> Unit,
    onSelect: (ExerciseEntity) -> Unit,
    onManageLibrary: (() -> Unit)? = null,
    viewModel: ExercisePickerViewModel = viewModel(key = "exercise-picker"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var previewExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    val query = uiState.query
    val filtered = uiState.exercises

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text(stringResource(R.string.search_exercises_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = stringResource(R.string.clear_search),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                )
                ExerciseCategoryChips(
                    selected = uiState.selectedCategory,
                    counts = uiState.categoryCounts,
                    onSelect = viewModel::selectCategory,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                )
                Text(
                    text = if (query.isBlank() && uiState.selectedCategory == ExerciseCategoryFilter.ALL) {
                        stringResource(R.string.exercise_count_all, uiState.totalCount)
                    } else {
                        stringResource(
                            R.string.exercise_count_filtered,
                            filtered.size,
                            uiState.totalCount,
                        )
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )

                if (uiState.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (filtered.isEmpty() && !uiState.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                if (query.isBlank() && uiState.selectedCategory != ExerciseCategoryFilter.ALL) {
                                    R.string.exercises_no_group_matches
                                } else {
                                    R.string.exercises_no_matches
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    ) {
                        items(
                            items = filtered,
                            key = { exercise -> "picker-${exercise.id}" },
                        ) { exercise ->
                            ExercisePickerRow(
                                exercise = exercise,
                                onClick = { onSelect(exercise) },
                                onPreview = { previewExercise = exercise },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (onManageLibrary != null) {
                        TextButton(onClick = onManageLibrary) {
                            Text(stringResource(R.string.manage_exercise_library))
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        }
    }

    previewExercise?.let { exercise ->
        ExerciseGifPreviewDialog(
            exercise = exercise,
            onDismiss = { previewExercise = null },
        )
    }
}

@Composable
private fun ExercisePickerRow(
    exercise: ExerciseEntity,
    onClick: () -> Unit,
    onPreview: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumbnail(
            exercise = exercise,
            size = 48.dp,
            onClick = onPreview,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.shownName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = exerciseMeta(exercise)
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(
            onClick = onPreview,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 8.dp,
                vertical = 4.dp,
            ),
        ) {
            Text(
                text = stringResource(R.string.view_gif),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

private fun exerciseMeta(exercise: ExerciseEntity): String = listOfNotNull(
    exercise.resolvedMuscleGroup().displayName,
    exercise.target?.let { ExerciseLabels.target(it) }?.takeIf { it.isNotBlank() },
    exercise.equipment?.let { ExerciseLabels.equipment(it) }?.takeIf { it.isNotBlank() },
).joinToString(" · ")

@Composable
fun EditSetNoteDialog(
    exerciseName: String,
    setNumber: Int,
    initialNote: String?,
    onDismiss: () -> Unit,
    onConfirm: (note: String?) -> Unit,
) {
    var note by rememberSaveable { mutableStateOf(initialNote.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_note_title, setNumber)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.note_label)) },
                    placeholder = { Text(stringResource(R.string.note_placeholder)) },
                    maxLines = 4,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(note.trim().ifEmpty { null })
                },
            ) {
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
fun EditDayTitleDialog(
    initialTitle: String?,
    defaultTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(initialTitle.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_day_title_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { value -> title = value.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.day_title_label)) },
                    placeholder = { Text(defaultTitle) },
                    singleLine = true,
                )
                Text(
                    text = stringResource(R.string.day_title_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title.trim()) }) {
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
fun BatchFillDialog(
    exerciseName: String,
    existingSetCount: Int,
    initialCount: Int,
    initialWeightKg: Double,
    initialReps: Int,
    onDismiss: () -> Unit,
    onConfirm: (count: Int, weightKg: Double, reps: Int) -> Unit,
) {
    var countText by rememberSaveable { mutableStateOf(initialCount.toString()) }
    var weightText by rememberSaveable { mutableStateOf(formatAmount(initialWeightKg)) }
    var repsText by rememberSaveable { mutableStateOf(initialReps.toString()) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val countValue = countText.trim().toIntOrNull()
    val weightValue = weightText.trim().replace(',', '.').toDoubleOrNull()
    val repsValue = repsText.trim().toIntOrNull()
    val countValid = countValue != null && countValue in 1..50
    val weightValid = weightValue != null && weightValue.isFinite() && weightValue >= 0.0
    val repsValid = repsValue != null && repsValue > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.batch_fill_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.batch_fill_replace_note, existingSetCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { value ->
                        countText = value.filter { it.isDigit() }.take(2)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.batch_fill_count_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showErrors && !countValid,
                    supportingText = if (showErrors && !countValid) {
                        { Text(stringResource(R.string.batch_fill_count_error)) }
                    } else {
                        null
                    },
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { value ->
                        weightText = value
                            .filter { it.isDigit() || it == '.' || it == ',' }
                            .take(8)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.weight_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = showErrors && !weightValid,
                    supportingText = if (showErrors && !weightValid) {
                        { Text(stringResource(R.string.weight_error)) }
                    } else {
                        null
                    },
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { value ->
                        repsText = value.filter { it.isDigit() }.take(4)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.reps_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showErrors && !repsValid,
                    supportingText = if (showErrors && !repsValid) {
                        { Text(stringResource(R.string.reps_error)) }
                    } else {
                        null
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (
                        countValue != null && countValue in 1..50 &&
                        weightValue != null && weightValue.isFinite() && weightValue >= 0.0 &&
                        repsValue != null && repsValue > 0
                    ) {
                        onConfirm(countValue, weightValue, repsValue)
                    } else {
                        showErrors = true
                    }
                },
            ) {
                Text(stringResource(R.string.batch_fill_confirm))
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
fun DeleteSetDialog(
    exerciseName: String,
    setNumber: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_set_title)) },
        text = { Text(stringResource(R.string.delete_set_message, exerciseName, setNumber)) },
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

@Composable
fun DeleteExerciseGroupDialog(
    exerciseName: String,
    setCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_exercise_group_title)) },
        text = { Text(stringResource(R.string.delete_exercise_group_message, exerciseName, setCount)) },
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

@Composable
fun ExerciseDetailDialog(
    exerciseName: String,
    libraryExercise: ExerciseEntity?,
    history: ExerciseHistorySummary?,
    onDismiss: () -> Unit,
    onChangeMedia: (() -> Unit)? = null,
    onReplaceAction: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_detail_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                if (libraryExercise != null) {
                    ExerciseAnimatedMedia(
                        exercise = libraryExercise,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                    )
                }
                if (libraryExercise == null) {
                    Text(
                        text = stringResource(R.string.action_detail_no_library),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    libraryExercise.bodyPart?.takeIf { it.isNotBlank() }?.let { raw ->
                        Text(
                            text = stringResource(
                                R.string.action_detail_body_part,
                                ExerciseLabels.bodyPart(raw),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    libraryExercise.target?.takeIf { it.isNotBlank() }?.let { raw ->
                        Text(
                            text = stringResource(
                                R.string.action_detail_target,
                                ExerciseLabels.target(raw),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    libraryExercise.equipment?.takeIf { it.isNotBlank() }?.let { raw ->
                        Text(
                            text = stringResource(
                                R.string.action_detail_equipment,
                                ExerciseLabels.equipment(raw),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = stringResource(R.string.action_detail_history),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.action_detail_total_sets,
                        history?.totalSets ?: 0,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.action_detail_max_weight,
                        formatAmount(history?.maxWeightKg ?: 0.0),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.action_detail_one_rm,
                        formatAmount(history?.estimatedOneRm ?: 0.0),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.action_detail_formal_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onChangeMedia != null) {
                    TextButton(
                        onClick = onChangeMedia,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                    ) {
                        Text(stringResource(R.string.media_change_image))
                    }
                }
                if (onReplaceAction != null) {
                    TextButton(
                        onClick = onReplaceAction,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                    ) {
                        Text(stringResource(R.string.media_replace_action))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        },
    )
}

@Composable
fun SetGroupRestDialog(
    exerciseName: String,
    initialRestSeconds: Int?,
    globalDefaultSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (restSeconds: Int?) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialRestSeconds?.toString().orEmpty()) }
    var showError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.set_group_rest_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        text = value.filter { it.isDigit() }.take(4)
                        showError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.set_group_rest_label)) },
                    placeholder = { Text(globalDefaultSeconds.toString()) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.set_group_rest_error)) }
                    } else {
                        null
                    },
                )
                Text(
                    text = stringResource(R.string.set_group_rest_global_hint, globalDefaultSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.isBlank()) {
                        onConfirm(null)
                    } else {
                        val seconds = text.toIntOrNull()
                        if (seconds != null && seconds in 1..3600) {
                            onConfirm(seconds)
                        } else {
                            showError = true
                        }
                    }
                },
            ) {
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
fun SetRecordTypeDialog(
    exerciseName: String,
    initialType: ExerciseRecordType,
    onDismiss: () -> Unit,
    onConfirm: (ExerciseRecordType) -> Unit,
) {
    var selected by remember { mutableStateOf(initialType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.set_record_type_title)) },
        text = {
            Column {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                ExerciseRecordType.entries.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = type }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == type,
                            onClick = { selected = type },
                        )
                        Text(
                            text = stringResource(exerciseRecordTypeLabel(type)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.set_record_type_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }) {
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
fun EditRpeDialog(
    exerciseName: String,
    setNumber: Int,
    initialRpe: Float?,
    onDismiss: () -> Unit,
    onConfirm: (rpe: Float?) -> Unit,
) {
    var text by rememberSaveable {
        mutableStateOf(initialRpe?.let { formatAmount(it.toDouble()) }.orEmpty())
    }
    var showError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_rpe_title, setNumber)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        text = value
                            .filter { it.isDigit() || it == '.' || it == ',' }
                            .take(4)
                        showError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.rpe_label)) },
                    placeholder = { Text(stringResource(R.string.rpe_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.rpe_error)) }
                    } else {
                        null
                    },
                )
                Text(
                    text = stringResource(R.string.rpe_optional_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.isBlank()) {
                        onConfirm(null)
                    } else {
                        val parsed = text.trim().replace(',', '.').toFloatOrNull()
                        if (parsed != null && parsed.isFinite() && parsed in 0f..10f) {
                            onConfirm(parsed)
                        } else {
                            showError = true
                        }
                    }
                },
            ) {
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

private fun exerciseRecordTypeLabel(type: ExerciseRecordType): Int = when (type) {
    ExerciseRecordType.WEIGHT_REPS -> R.string.record_type_weight_reps
    ExerciseRecordType.REPS_ONLY -> R.string.record_type_reps_only
    ExerciseRecordType.BODYWEIGHT -> R.string.record_type_bodyweight
}
