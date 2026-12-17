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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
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
    var editingSet by remember { mutableStateOf<Pair<WorkoutSetEntity, Int>?>(null) }
    var batchFillGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var pendingDeleteSet by remember { mutableStateOf<Pair<WorkoutSetEntity, Int>?>(null) }
    var pendingDeleteGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    val today = LocalDate.now()

    val allSets = uiState.selectedGroups.flatMap { it.sets }
    val formalSets = allSets.count { it.setType == SetType.DEFAULT }
    val warmupSets = allSets.count { it.setType == SetType.WARMUP }
    val dropSets = allSets.count { it.setType == SetType.DROP }
    val totalVolume = allSets
        .filter { it.setType == SetType.DEFAULT }
        .sumOf { it.weightKg * it.reps }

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
                        totalVolume = totalVolume,
                        totalSets = allSets.size,
                        formalSets = formalSets,
                        warmupSets = warmupSets,
                        dropSets = dropSets,
                        hasRecords = allSets.isNotEmpty(),
                    )
                }
                if (uiState.selectedGroups.isEmpty()) {
                    item(key = "empty-day") {
                        EmptyDayMessage()
                    }
                } else {
                    uiState.selectedGroups.forEach { group ->
                        item(key = "group-${group.exerciseId}") {
                            ExerciseGroupHeader(
                                group = group,
                                onAddSet = { viewModel.addSetToExercise(group) },
                                onBatchFill = { batchFillGroup = group },
                                onDelete = { pendingDeleteGroup = group },
                            )
                        }
                        itemsIndexed(
                            items = group.sets,
                            key = { _, set -> "set-${set.id}" },
                        ) { index, set ->
                            SetRow(
                                set = set,
                                index = index,
                                onTypeChange = { type -> viewModel.updateSetType(set.id, type) },
                                onCompletedChange = { checked ->
                                    viewModel.updateSetCompleted(set.id, checked)
                                },
                                onEdit = { editingSet = set to index },
                                onDelete = { pendingDeleteSet = set to index },
                            )
                        }
                        item(key = "group-bottom-space-${group.exerciseId}") {
                            Spacer(Modifier.height(6.dp))
                        }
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
                    contentDescription = stringResource(R.string.add_exercise),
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
                viewModel.addExercise(exercise)
            },
        )
    }

    editingSet?.let { (set, index) ->
        EditSetDialog(
            exerciseName = set.exerciseName,
            setNumber = index + 1,
            initialWeightKg = set.weightKg,
            initialReps = set.reps,
            initialNote = set.note,
            onDismiss = { editingSet = null },
            onConfirm = { weightKg, reps, note ->
                viewModel.updateSetValues(set.id, weightKg, reps, note)
                editingSet = null
            },
        )
    }

    batchFillGroup?.let { group ->
        BatchFillDialog(
            exerciseName = group.exerciseName,
            existingSetCount = group.sets.size,
            initialCount = group.sets.size.coerceIn(1, 50),
            initialWeightKg = group.sets.lastOrNull()?.weightKg ?: 0.0,
            initialReps = group.sets.lastOrNull()?.reps ?: 10,
            onDismiss = { batchFillGroup = null },
            onConfirm = { count, weightKg, reps ->
                viewModel.batchFill(group, count, weightKg, reps)
                batchFillGroup = null
            },
        )
    }

    pendingDeleteSet?.let { (set, index) ->
        DeleteSetDialog(
            exerciseName = set.exerciseName,
            setNumber = index + 1,
            onDismiss = { pendingDeleteSet = null },
            onConfirm = {
                viewModel.deleteSet(set.id)
                pendingDeleteSet = null
            },
        )
    }

    pendingDeleteGroup?.let { group ->
        DeleteExerciseGroupDialog(
            exerciseName = group.exerciseName,
            setCount = group.sets.size,
            onDismiss = { pendingDeleteGroup = null },
            onConfirm = {
                viewModel.deleteExerciseGroup(group)
                pendingDeleteGroup = null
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
    // DayOfWeek: Monday = 1 ... Sunday = 7；按周一开始排 7 列。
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
    totalSets: Int,
    formalSets: Int,
    warmupSets: Int,
    dropSets: Int,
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
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.day_total_volume, formatAmount(totalVolume)),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.day_sets_summary,
                    totalSets,
                    formalSets,
                    warmupSets,
                    dropSets,
                ),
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
private fun ExerciseGroupHeader(
    group: ExerciseGroup,
    onAddSet: () -> Unit,
    onBatchFill: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val formalVolume = group.sets
        .filter { it.setType == SetType.DEFAULT }
        .sumOf { it.weightKg * it.reps }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.group_summary,
                        group.sets.size,
                        formatAmount(formalVolume),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onAddSet,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(stringResource(R.string.add_set))
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.more_actions),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.batch_fill_title)) },
                        onClick = {
                            menuExpanded = false
                            onBatchFill()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.delete_exercise_group_title),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SetRow(
    set: WorkoutSetEntity,
    index: Int,
    onTypeChange: (SetType) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val badgeBackground = when (set.setType) {
        SetType.DEFAULT -> MaterialTheme.colorScheme.primaryContainer
        SetType.WARMUP -> MaterialTheme.colorScheme.tertiaryContainer
        SetType.DROP -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeContent = when (set.setType) {
        SetType.DEFAULT -> MaterialTheme.colorScheme.onPrimaryContainer
        SetType.WARMUP -> MaterialTheme.colorScheme.onTertiaryContainer
        SetType.DROP -> MaterialTheme.colorScheme.onErrorContainer
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = (index + 1).toString(),
                modifier = Modifier.width(18.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))

            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBackground)
                        .clickable { typeMenuExpanded = true }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(setTypeShortLabel(set.setType)),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeContent,
                        fontWeight = FontWeight.Medium,
                    )
                }
                DropdownMenu(
                    expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false },
                ) {
                    SetType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(stringResource(setTypeMenuLabel(type))) },
                            onClick = {
                                typeMenuExpanded = false
                                if (type != set.setType) onTypeChange(type)
                            },
                            trailingIcon = if (type == set.setType) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            SetValueChip(text = formatAmount(set.weightKg), onClick = onEdit)
            Text(
                text = "kg",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Text(
                text = "×",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            SetValueChip(text = set.reps.toString(), onClick = onEdit)
            Text(
                text = "次",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )
            Spacer(Modifier.weight(1f))
            Checkbox(
                checked = set.completed,
                onCheckedChange = onCompletedChange,
            )
            Box {
                IconButton(
                    onClick = { moreMenuExpanded = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.more_actions),
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.edit_set_menu)) },
                        onClick = {
                            moreMenuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.delete_this_set),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            moreMenuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
        if (!set.note.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.record_note, set.note),
                modifier = Modifier.padding(start = 22.dp, end = 8.dp, bottom = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SetValueChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private fun setTypeShortLabel(type: SetType): Int = when (type) {
    SetType.DEFAULT -> R.string.set_type_default
    SetType.WARMUP -> R.string.set_type_warmup
    SetType.DROP -> R.string.set_type_drop
}

private fun setTypeMenuLabel(type: SetType): Int = when (type) {
    SetType.DEFAULT -> R.string.set_type_default_group
    SetType.WARMUP -> R.string.set_type_warmup_group
    SetType.DROP -> R.string.set_type_drop_group
}

private fun formatDateTitle(date: LocalDate): String {
    val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINA)
    return "${date.year}年${date.monthValue}月${date.dayOfMonth}日 $weekday"
}
