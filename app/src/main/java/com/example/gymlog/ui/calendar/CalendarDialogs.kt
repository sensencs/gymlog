package com.example.gymlog.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.example.gymlog.R
import com.example.gymlog.data.ExerciseLabels
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery

@Composable
fun ExercisePickerDialog(
    exercises: List<ExerciseEntity>,
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSelect: (ExerciseEntity) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(exercises, query) {
        val tokens = tokenizeExerciseQuery(query)
        if (tokens.isEmpty()) exercises else exercises.filter { it.matchesExerciseTokens(tokens) }
    }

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
                    text = stringResource(R.string.choose_exercise_title),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text(stringResource(R.string.search_exercises_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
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
                Text(
                    text = if (query.isBlank()) {
                        stringResource(R.string.exercise_count_all, exercises.size)
                    } else {
                        stringResource(R.string.exercise_count_filtered, filtered.size, exercises.size)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )

                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                errorMessage?.let { message ->
                    Text(
                        text = stringResource(R.string.exercises_load_failed, message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }

                if (filtered.isEmpty() && !isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.exercises_no_matches),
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
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExercisePickerRow(
    exercise: ExerciseEntity,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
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
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 20.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

private fun exerciseMeta(exercise: ExerciseEntity): String = listOfNotNull(
    exercise.bodyPart?.let { ExerciseLabels.bodyPart(it) }?.takeIf { it.isNotBlank() },
    exercise.target?.let { ExerciseLabels.target(it) }?.takeIf { it.isNotBlank() },
    exercise.equipment?.let { ExerciseLabels.equipment(it) }?.takeIf { it.isNotBlank() },
).joinToString(" · ")

@Composable
fun EditSetDialog(
    exerciseName: String,
    setNumber: Int,
    initialWeightKg: Double,
    initialReps: Int,
    initialNote: String?,
    onDismiss: () -> Unit,
    onConfirm: (weightKg: Double, reps: Int, note: String?) -> Unit,
) {
    var weightText by rememberSaveable { mutableStateOf(formatAmount(initialWeightKg)) }
    var repsText by rememberSaveable { mutableStateOf(initialReps.toString()) }
    var note by rememberSaveable { mutableStateOf(initialNote.orEmpty()) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val weightValue = weightText.trim().replace(',', '.').toDoubleOrNull()
    val repsValue = repsText.trim().toIntOrNull()
    val weightValid = weightValue != null && weightValue.isFinite() && weightValue >= 0.0
    val repsValid = repsValue != null && repsValue > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_set_title, setNumber)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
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
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.note_label)) },
                    placeholder = { Text(stringResource(R.string.note_placeholder)) },
                    maxLines = 3,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (
                        weightValue != null && weightValue.isFinite() && weightValue >= 0.0 &&
                        repsValue != null && repsValue > 0
                    ) {
                        onConfirm(weightValue, repsValue, note.trim().ifEmpty { null })
                    } else {
                        showErrors = true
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
