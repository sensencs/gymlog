package com.example.gymlog.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.ExerciseLabels
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.domain.model.ExerciseMuscleGroup
import com.example.gymlog.domain.model.resolvedMuscleGroup
import com.example.gymlog.ui.components.ExerciseGifPreviewDialog
import com.example.gymlog.ui.components.ExerciseThumbnail

@Composable
fun ExerciseLibraryScreen(
    modifier: Modifier = Modifier,
    viewModel: ExerciseViewModel = viewModel(),
    onBack: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<ExerciseEntity?>(null) }
    var previewExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (onBack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 4.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                    Text(
                        text = stringResource(R.string.tab_exercises),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::updateQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
                placeholder = { Text(stringResource(R.string.search_exercises_hint)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = if (uiState.query.isNotEmpty()) {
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

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "exercise-muscle-all") {
                    FilterChip(
                        selected = uiState.selectedMuscleGroup == null,
                        onClick = { viewModel.selectMuscleGroup(null) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.exercise_muscle_all_chip,
                                    uiState.totalCount,
                                ),
                            )
                        },
                    )
                }
                items(
                    items = ExerciseMuscleGroup.entries,
                    key = { group -> "exercise-muscle-${group.name}" },
                ) { group ->
                    FilterChip(
                        selected = uiState.selectedMuscleGroup == group,
                        onClick = { viewModel.selectMuscleGroup(group) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.exercise_muscle_chip,
                                    group.displayName,
                                    uiState.muscleGroupCounts[group] ?: 0,
                                ),
                            )
                        },
                    )
                }
            }

            val countText = when {
                uiState.isLoading -> stringResource(R.string.loading_exercises)
                uiState.query.isBlank() && uiState.selectedMuscleGroup == null ->
                    stringResource(R.string.exercise_count_all, uiState.totalCount)
                else -> stringResource(
                    R.string.exercise_count_filtered,
                    uiState.exercises.size,
                    uiState.totalCount,
                )
            }
            Text(
                text = countText,
                style = MaterialTheme.typography.labelLarge,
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

            uiState.errorMessage?.let { message ->
                Text(
                    text = stringResource(R.string.exercises_load_failed, message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }

            when {
                uiState.exercises.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(
                            items = uiState.exercises,
                            key = { exercise -> exercise.id },
                        ) { exercise ->
                            ExerciseRow(
                                exercise = exercise,
                                onDelete = { pendingDelete = exercise },
                                onPreview = { previewExercise = exercise },
                                onEdit = {
                                    editingExercise = exercise
                                    showEditor = true
                                },
                            )
                        }
                    }
                }

                !uiState.isLoading && uiState.errorMessage == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.query.isBlank() && uiState.selectedMuscleGroup == null) {
                                    R.string.exercises_empty
                                } else if (uiState.query.isBlank()) {
                                    R.string.exercises_no_group_matches
                                } else {
                                    R.string.exercises_no_matches
                                },
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> Spacer(Modifier.weight(1f))
            }
        }

        FloatingActionButton(
            onClick = {
                editingExercise = null
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.add_exercise),
            )
        }
    }

    if (showEditor) {
        CustomExerciseEditorDialog(
            initialExercise = editingExercise,
            onDismiss = {
                showEditor = false
                editingExercise = null
            },
            onConfirm = { name, muscleGroup, equipment, target, imageUri ->
                val editing = editingExercise
                if (editing == null) {
                    viewModel.addCustomExercise(name, muscleGroup, equipment, target, imageUri)
                } else {
                    viewModel.updateCustomExercise(
                        exercise = editing,
                        name = name,
                        muscleGroup = muscleGroup,
                        equipment = equipment,
                        target = target,
                        newImageUri = imageUri,
                    )
                }
                showEditor = false
                editingExercise = null
            },
        )
    }

    pendingDelete?.let { exercise ->
        DeleteExerciseDialog(
            exercise = exercise,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                viewModel.deleteExercise(exercise)
                pendingDelete = null
            },
        )
    }

    previewExercise?.let { exercise ->
        ExerciseGifPreviewDialog(
            exercise = exercise,
            onDismiss = { previewExercise = null },
        )
    }
}

@Composable
private fun ExerciseRow(
    exercise: ExerciseEntity,
    onDelete: () -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumbnail(
            exercise = exercise,
            size = 52.dp,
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
            if (exercise.displayName != null && exercise.displayName != exercise.name) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val meta = listOfNotNull(
                exercise.resolvedMuscleGroup().displayName,
                exercise.target?.let { ExerciseLabels.target(it) }?.takeIf { it.isNotBlank() },
                exercise.equipment?.let { ExerciseLabels.equipment(it) }?.takeIf { it.isNotBlank() },
                stringResource(R.string.custom_exercise).takeIf { exercise.isCustom },
            ).joinToString(" · ")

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
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.view_gif),
                style = MaterialTheme.typography.labelMedium,
            )
        }

        if (exercise.isCustom) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.edit_exercise_description, exercise.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(
                        R.string.delete_exercise_description,
                        exercise.name,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    HorizontalDivider(
        modifier = Modifier.padding(start = 74.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

@Composable
private fun DeleteExerciseDialog(
    exercise: ExerciseEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_exercise_title)) },
        text = { Text(stringResource(R.string.delete_exercise_message, exercise.name)) },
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
