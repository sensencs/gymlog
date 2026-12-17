package com.example.gymlog.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.ExerciseLabels
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.WorkoutEntity
import com.example.gymlog.data.matchesExerciseTokens
import com.example.gymlog.data.tokenizeExerciseQuery
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val weekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pickerVisible by rememberSaveable { mutableStateOf(false) }
    var pickedExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<WorkoutEntity?>(null) }
    val today = LocalDate.now()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            item(key = "month-header") {
                MonthHeader(
                    month = uiState.visibleMonth,
                    onPrevious = viewModel::showPreviousMonth,
                    onNext = viewModel::showNextMonth,
                )
            }
            item(key = "weekday-header") {
                WeekdayHeader()
            }
            item(key = "month-grid") {
                MonthGrid(
                    month = uiState.visibleMonth,
                    selectedDate = uiState.selectedDate,
                    today = today,
                    dayVolumes = uiState.dayVolumes,
                    onSelectDate = viewModel::selectDate,
                )
            }
            item(key = "calendar-divider") {
                HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
            }

            val selectedDate = uiState.selectedDate
            if (selectedDate == null) {
                item(key = "select-date-hint") {
                    SelectDateHint()
                }
            } else {
                item(key = "selected-date-header") {
                    SelectedDateHeader(
                        date = selectedDate,
                        totalVolume = uiState.selectedRecords.sumOf { it.volume() },
                        hasRecords = uiState.selectedRecords.isNotEmpty(),
                    )
                }
                if (uiState.selectedRecords.isEmpty()) {
                    item(key = "empty-day") {
                        EmptyDayMessage()
                    }
                } else {
                    items(
                        items = uiState.selectedRecords,
                        key = { record -> "record-${record.id}" },
                    ) { record ->
                        WorkoutRecordRow(
                            record = record,
                            onDelete = { pendingDelete = record },
                        )
                    }
                }
            }

            uiState.libraryError?.let { message ->
                item(key = "library-error") {
                    Text(
                        text = stringResource(R.string.exercises_load_failed, message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
        }

        if (uiState.selectedDate != null) {
            FloatingActionButton(
                onClick = { pickerVisible = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_workout),
                )
            }
        }
    }

    if (pickerVisible) {
        ExercisePickerDialog(
            exercises = uiState.exercises,
            isLoading = uiState.isLoadingLibrary,
            errorMessage = uiState.libraryError,
            onDismiss = { pickerVisible = false },
            onSelect = { exercise ->
                pickerVisible = false
                pickedExercise = exercise
            },
        )
    }

    pickedExercise?.let { exercise ->
        val selectedDate = uiState.selectedDate
        if (selectedDate != null) {
            WorkoutInputDialog(
                exercise = exercise,
                date = selectedDate,
                onDismiss = { pickedExercise = null },
                onConfirm = { sets, weightKg, reps, note ->
                    viewModel.addWorkout(exercise, selectedDate, sets, weightKg, reps, note)
                    pickedExercise = null
                },
            )
        }
    }

    pendingDelete?.let { record ->
        DeleteWorkoutDialog(
            record = record,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                viewModel.deleteWorkout(record)
                pendingDelete = null
            },
        )
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_month),
            )
        }
        Text(
            text = stringResource(R.string.month_title, month.year, month.monthValue),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_month),
            )
        }
    }
}

@Composable
private fun WeekdayHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        weekdayLabels.forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selectedDate: LocalDate?,
    today: LocalDate,
    dayVolumes: Map<LocalDate, Double>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val firstDay = month.atDay(1)
    // DayOfWeek: Monday = 1 ... Sunday = 7；这里按周一开始排 7 列。
    val leadingBlanks = firstDay.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val weeks = (leadingBlanks + daysInMonth + 6) / 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        repeat(weeks) { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val dayOfMonth = week * 7 + weekday - leadingBlanks + 1
                    if (dayOfMonth in 1..daysInMonth) {
                        val date = month.atDay(dayOfMonth)
                        DayCell(
                            date = date,
                            isSelected = date == selectedDate,
                            isToday = date == today,
                            totalVolume = dayVolumes[date],
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    totalVolume: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 5.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = contentColor,
            )
            if (totalVolume != null) {
                Text(
                    text = stringResource(R.string.day_cell_volume, formatAmount(totalVolume)),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    color = contentColor.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun SelectDateHint() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.select_date_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SelectedDateHeader(
    date: LocalDate,
    totalVolume: Double,
    hasRecords: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
    ) {
        Text(
            text = formatDateTitle(date),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (hasRecords) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.day_total_volume, formatAmount(totalVolume)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyDayMessage() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.empty_day_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WorkoutRecordRow(
    record: WorkoutEntity,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.exerciseName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(
                    R.string.record_detail,
                    record.sets,
                    formatAmount(record.weightKg),
                    record.reps,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!record.note.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.record_note, record.note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.record_volume, formatAmount(record.volume())),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(
                    R.string.delete_workout_description,
                    record.exerciseName,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 20.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

@Composable
private fun ExercisePickerDialog(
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
private fun WorkoutInputDialog(
    exercise: ExerciseEntity,
    date: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (sets: Int, weightKg: Double, reps: Int, note: String?) -> Unit,
) {
    var setsText by rememberSaveable { mutableStateOf("3") }
    var weightText by rememberSaveable { mutableStateOf("") }
    var repsText by rememberSaveable { mutableStateOf("10") }
    var note by rememberSaveable { mutableStateOf("") }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val setsValue = setsText.trim().toIntOrNull()
    val weightValue = weightText.trim().replace(',', '.').toDoubleOrNull()
    val repsValue = repsText.trim().toIntOrNull()
    val setsValid = setsValue != null && setsValue > 0
    val weightValid = weightValue != null && weightValue.isFinite() && weightValue >= 0
    val repsValid = repsValue != null && repsValue > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_workout_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = formatDateTitle(date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { value ->
                        setsText = value.filter { it.isDigit() }.take(4)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.sets_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showErrors && !setsValid,
                    supportingText = if (showErrors && !setsValid) {
                        { Text(stringResource(R.string.sets_error)) }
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
                    placeholder = { Text(stringResource(R.string.weight_placeholder)) },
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
                        setsValue != null && setsValue > 0 &&
                        weightValue != null && weightValue.isFinite() && weightValue >= 0 &&
                        repsValue != null && repsValue > 0
                    ) {
                        onConfirm(
                            setsValue,
                            weightValue,
                            repsValue,
                            note.trim().ifEmpty { null },
                        )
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
private fun DeleteWorkoutDialog(
    record: WorkoutEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_workout_title)) },
        text = { Text(stringResource(R.string.delete_workout_message, record.exerciseName)) },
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

private fun formatDateTitle(date: LocalDate): String {
    val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINA)
    return "${date.year}年${date.monthValue}月${date.dayOfMonth}日 $weekday"
}
