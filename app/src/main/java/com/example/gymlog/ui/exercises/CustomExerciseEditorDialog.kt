package com.example.gymlog.ui.exercises

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.gymlog.R
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.ExerciseMuscleGroup
import com.example.gymlog.domain.model.resolvedMuscleGroup
import com.example.gymlog.ui.components.ExerciseThumbnail

/** 新建/编辑自定义动作：名称、分类、器械、肌群和本地图片/GIF。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseEditorDialog(
    initialExercise: ExerciseEntity?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, muscleGroup: ExerciseMuscleGroup, equipment: String?, target: String?, imageUri: Uri?) -> Unit,
) {
    val editing = initialExercise != null
    var name by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.name.orEmpty())
    }
    var selectedMuscleGroupName by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.resolvedMuscleGroup()?.name)
    }
    val selectedMuscleGroup = ExerciseMuscleGroup.fromStored(selectedMuscleGroupName)
    var equipment by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.equipment.orEmpty())
    }
    var target by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.target.orEmpty())
    }
    var pickedImage by remember { mutableStateOf<Uri?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) pickedImage = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (editing) R.string.edit_exercise_title else R.string.add_exercise_title,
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
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.custom_exercise_name_label)) },
                    placeholder = { Text(stringResource(R.string.exercise_name_placeholder)) },
                    singleLine = true,
                )
                Text(
                    text = stringResource(R.string.custom_exercise_muscle_group_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ExerciseMuscleGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedMuscleGroup == group,
                            onClick = { selectedMuscleGroupName = group.name },
                            label = { Text(group.displayName) },
                        )
                    }
                }
                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.exercise_equipment_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.exercise_target_label)) },
                    singleLine = true,
                )
                val selectedUri = pickedImage
                if (selectedUri != null) {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = stringResource(R.string.exercise_image_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else if (initialExercise != null) {
                    ExerciseThumbnail(exercise = initialExercise, size = 96.dp)
                }
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.choose_exercise_image))
                }
                if (selectedUri != null) {
                    TextButton(onClick = { pickedImage = null }) {
                        Text(stringResource(R.string.clear_picked_exercise_image))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    selectedMuscleGroup?.let { group ->
                        onConfirm(
                            name.trim(),
                            group,
                            equipment.trim().takeIf { it.isNotEmpty() },
                            target.trim().takeIf { it.isNotEmpty() },
                            pickedImage,
                        )
                    }
                },
                enabled = name.isNotBlank() && selectedMuscleGroup != null,
            ) {
                Text(stringResource(if (editing) R.string.save else R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
