package com.example.gymlog.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.data.local.ExerciseRecordType
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.RestDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.shownName
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.ui.components.ExerciseGifPreviewDialog
import com.example.gymlog.ui.components.ExerciseThumbnail
import com.example.gymlog.ui.components.SwipeToDeleteBox
import com.example.gymlog.ui.ai.AiDatePickerDialog
import com.example.gymlog.ui.aerobic.AerobicRecordDialogHost
import com.example.gymlog.ui.aerobic.AerobicRecordViewModel
import com.example.gymlog.ui.StatsIcon
import com.example.gymlog.ui.timer.RestTimerViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val weekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")
private const val DAY_CELL_ASPECT = 0.64f

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = viewModel(),
    timerViewModel: RestTimerViewModel = viewModel(),
    aerobicViewModel: AerobicRecordViewModel = viewModel(key = "calendar-aerobic-record"),
    showCalendarGrid: Boolean = true,
    openPickerOnStart: Boolean = false,
    onOpenExerciseLibrary: () -> Unit = {},
    onOpenDayDetail: ((LocalDate) -> Unit)? = null,
    onOpenDiet: ((LocalDate) -> Unit)? = null,
    onOpenStats: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aerobicUiState by aerobicViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pickerVisible by rememberSaveable { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<Pair<WorkoutSetEntity, Int>?>(null) }
    var editingDayTitle by rememberSaveable { mutableStateOf(false) }
    var batchFillGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var pendingDeleteSet by remember { mutableStateOf<Pair<WorkoutSetEntity, Int>?>(null) }
    var pendingDeleteGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var replacingGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var detailGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var restSettingGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var recordTypeGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var editingRpe by remember { mutableStateOf<Pair<WorkoutSetEntity, Int>?>(null) }
    var pickerForCardio by rememberSaveable { mutableStateOf(false) }
    var restDayEditorInitialDate by remember { mutableStateOf<LocalDate?>(null) }
    var pendingDeleteRestDay by remember { mutableStateOf<LocalDate?>(null) }
    var planRulesDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var replacingPlanEntry by remember { mutableStateOf<PlanEntryEntity?>(null) }
    var previewMediaExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var previewMediaReplaceGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var expandedExerciseIds by remember(uiState.selectedDate) { mutableStateOf(setOf<Long>()) }
    var sortModeVisible by remember(uiState.selectedDate) { mutableStateOf(false) }
    var pendingDeleteAction by remember { mutableStateOf<CalendarDayAction?>(null) }
    var copyDatePickerSource by remember { mutableStateOf<LocalDate?>(null) }
    var pendingDeletePlanDate by remember { mutableStateOf<LocalDate?>(null) }
    val today = LocalDate.now()

    LaunchedEffect(openPickerOnStart) {
        if (openPickerOnStart) pickerVisible = true
    }
    LaunchedEffect(uiState.openDayDetailRequest) {
        val requestDate = uiState.openDayDetailRequest ?: return@LaunchedEffect
        viewModel.consumeOpenDayDetailRequest()
        onOpenDayDetail?.invoke(requestDate)
    }

    val selectedPlanEntries = uiState.selectedPlanEntries
    val selectedRestDay = uiState.selectedRestDay
    val selectedPlanTitle = uiState.selectedPlanTitle
    val selectedPlanRules = uiState.selectedPlanRules

    val planActionDate = uiState.planActionDate
        ?.takeIf { showCalendarGrid && uiState.viewMode == CalendarViewMode.TRAINING && it in uiState.plannedDates }
    val showPlanActionBar = planActionDate != null

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (showPlanActionBar) 156.dp else 104.dp),
        ) {
            if (showCalendarGrid) {
                item(key = "calendar-view-mode") {
                    CalendarModeToggle(
                        selected = uiState.viewMode,
                        onSelect = viewModel::selectViewMode,
                    )
                }
                if (uiState.viewMode == CalendarViewMode.TRAINING) {
                    item(key = "calendar-aerobic-entry") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    aerobicViewModel.openForDate(planActionDate ?: today)
                                },
                            ) {
                                Text(stringResource(R.string.aerobic_entry_button))
                            }
                        }
                    }
                }
                item(key = "month-header") {
                    MonthHeader(
                        month = uiState.visibleMonth,
                        onPrevious = viewModel::showPreviousMonth,
                        onNext = viewModel::showNextMonth,
                        onOpenStats = onOpenStats,
                        onOpenSettings = onOpenSettings,
                    )
                }
                item(key = "weekday-header") {
                    WeekdayHeader()
                }
                item(key = "month-grid") {
                    MonthGrid(
                        month = uiState.visibleMonth,
                        selectedDate = if (showCalendarGrid) planActionDate else uiState.selectedDate,
                        today = today,
                        dayVolumes = uiState.dayVolumes,
                        daySummaries = uiState.daySummaries,
                        dayAerobicSummaries = uiState.dayAerobicSummaries,
                        plannedDates = uiState.plannedDates,
                        restDays = uiState.restDays,
                        viewMode = uiState.viewMode,
                        dayDietCalories = uiState.dayDietCalories,
                        onSelectDate = { date ->
                            when {
                                uiState.viewMode == CalendarViewMode.DIET && onOpenDiet != null ->
                                    onOpenDiet(date)
                                showCalendarGrid && uiState.viewMode == CalendarViewMode.TRAINING ->
                                    viewModel.selectCalendarDay(date)
                                showCalendarGrid && onOpenDayDetail != null ->
                                    onOpenDayDetail(date)
                                else -> viewModel.selectDate(date)
                            }
                        },
                    )
                }
            }

            if (!showCalendarGrid) {
            val selectedDate = uiState.selectedDate
            if (selectedDate == null) {
                item(key = "select-date-hint") {
                    SelectDateHint()
                }
            } else {
                val fallbackTitle = formatDateTitle(selectedDate)
                val customTitle = uiState.selectedTitle?.takeIf { it.isNotBlank() }
                item(key = "selected-date-header") {
                    SelectedDateHeader(
                        date = selectedDate,
                        title = customTitle ?: fallbackTitle,
                        hasCustomTitle = customTitle != null,
                        totalVolume = uiState.selectedTotalVolume,
                        totalSets = uiState.selectedTotalSets,
                        doneSets = uiState.selectedDoneSets,
                        formalSets = uiState.selectedFormalSets,
                        warmupSets = uiState.selectedWarmupSets,
                        dropSets = uiState.selectedDropSets,
                        exerciseCount = uiState.selectedGroups.size,
                        hasRecords = uiState.selectedHasRecords,
                        onEditTitle = { editingDayTitle = true },
                        onOpenAerobic = { aerobicViewModel.openForDate(selectedDate) },
                    )
                }
                val selectedAerobicRecords = uiState.selectedAerobicRecords
                if (selectedAerobicRecords.isNotEmpty()) {
                    item(key = "selected-aerobic-section") {
                        AerobicDayRecordsSection(
                            records = selectedAerobicRecords,
                            onManage = { aerobicViewModel.openForDate(selectedDate) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                if (selectedRestDay != null) {
                    item(key = "rest-day-section") {
                        RestDaySection(
                            restDay = selectedRestDay,
                            onEdit = { restDayEditorInitialDate = selectedDate },
                            onDelete = { pendingDeleteRestDay = selectedDate },
                        )
                    }
                }
                if (selectedPlanEntries.isNotEmpty()) {
                    item(key = "plan-header") {
                        DayPlanHeader(
                            planName = selectedPlanTitle,
                            focusText = uiState.selectedPlanFocusText,
                            rulesAvailable = selectedPlanRules.isNotBlank(),
                            onViewRules = {
                                if (selectedPlanRules.isNotBlank()) {
                                    planRulesDialog = selectedPlanTitle to selectedPlanRules
                                }
                            },
                        )
                    }
                    if (uiState.selectedPlanUnfilledCount > 0) {
                        item(key = "plan-fill-all") {
                            Button(
                                onClick = {
                                    viewModel.fillPlanEntries(selectedDate, selectedPlanEntries)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                Text(stringResource(R.string.plan_fill_today))
                            }
                        }
                    }
                }
                val dayActions = uiState.selectedDayActions
                if (dayActions.isEmpty()) {
                    if (uiState.selectedRestDay == null) {
                        item(key = "empty-day") {
                            CalendarEmptyState(
                                date = selectedDate,
                                onStartStrength = {
                                    replacingGroup = null
                                    pickerForCardio = false
                                    pickerVisible = true
                                },
                                onStartCardio = {
                                    replacingGroup = null
                                    pickerForCardio = true
                                    pickerVisible = true
                                },
                                onAddRestDay = { restDayEditorInitialDate = selectedDate },
                            )
                        }
                    }
                } else {
                    dayActions.forEach { action ->
                        val actualGroup = action.actualGroup
                        if (actualGroup == null) {
                            val entry = action.planEntry ?: return@forEach
                            item(key = "day-action-${action.key}") {
                                SwipeToDeleteBox(
                                    onDeleteRequest = { pendingDeleteAction = action },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    PlannedActionCard(
                                        action = action,
                                        onFill = {
                                            viewModel.fillPlanEntries(selectedDate, listOf(entry))
                                        },
                                        onPreviewMedia = { exercise ->
                                            previewMediaReplaceGroup = null
                                            previewMediaExercise = exercise
                                        },
                                        onReplaceAction = { replacingPlanEntry = entry },
                                        onLongPress = { sortModeVisible = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        } else {
                            val expanded = actualGroup.exerciseId in expandedExerciseIds
                            val libraryExercise = uiState.exercises.firstOrNull {
                                it.id == actualGroup.exerciseId
                            }
                            item(key = "day-action-${action.key}") {
                                SwipeToDeleteBox(
                                    onDeleteRequest = { pendingDeleteAction = action },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    ExerciseCard(
                                    group = actualGroup,
                                    libraryExercise = libraryExercise,
                                    plannedAction = action,
                                    expanded = expanded,
                                    onToggleExpanded = {
                                        expandedExerciseIds = if (expanded) {
                                            expandedExerciseIds - actualGroup.exerciseId
                                        } else {
                                            expandedExerciseIds + actualGroup.exerciseId
                                        }
                                    },
                                    onPreviewMedia = {
                                        if (libraryExercise != null) {
                                            previewMediaReplaceGroup = actualGroup
                                            previewMediaExercise = libraryExercise
                                        }
                                    },
                                    onAddSet = { viewModel.addSetToExercise(actualGroup) },
                                    onBatchFill = { batchFillGroup = actualGroup },
                                    onShowDetail = { detailGroup = actualGroup },
                                    onSetRest = { restSettingGroup = actualGroup },
                                    onSetRecordType = { recordTypeGroup = actualGroup },
                                    onLongPress = { sortModeVisible = true },
                                    onReplace = {
                                        replacingGroup = actualGroup
                                        pickerForCardio = false
                                        pickerVisible = true
                                    },
                                    onClearGroup = { pendingDeleteGroup = actualGroup },
                                    onSetTypeChange = { set, type ->
                                        viewModel.updateSetType(set.id, type)
                                    },
                                    onSetDoneClick = { set ->
                                        viewModel.toggleSetDone(set, actualGroup.restSeconds)
                                    },
                                    onManualRest = {
                                        timerViewModel.start(actualGroup.restSeconds)
                                    },
                                    onDuplicateSet = { set -> viewModel.duplicateSet(set.id) },
                                    onSetWeightChange = { set, weightKg ->
                                        viewModel.updateSetWeight(set.id, weightKg)
                                    },
                                    onSetRepsChange = { set, reps ->
                                        viewModel.updateSetReps(set.id, reps)
                                    },
                                    onEditNote = { set, index -> editingNote = set to index },
                                    onEditRpe = { set, index -> editingRpe = set to index },
                                    onDeleteSet = { set, index -> pendingDeleteSet = set to index },
                                    onReplacePlanAction = action.planEntry?.let { entry ->
                                        { replacingPlanEntry = entry }
                                    },
                                    )
                                }
                            }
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
        }

        if (planActionDate != null) {
            CalendarDayPlanBar(
                date = planActionDate,
                canCopyToday = planActionDate != today,
                onEdit = { onOpenDayDetail?.invoke(planActionDate) },
                onCopyToday = { viewModel.copyDayPlan(planActionDate, LocalDate.now()) },
                onCopyTo = { copyDatePickerSource = planActionDate },
                onDelete = { pendingDeletePlanDate = planActionDate },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (!showCalendarGrid && uiState.selectedDate != null) {
            ExtendedFloatingActionButton(
                onClick = {
                    replacingGroup = null
                    pickerForCardio = false
                    pickerVisible = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.add_exercise_action)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    if (pickerVisible) {
        ExercisePickerDialog(
            title = stringResource(
                when {
                    replacingGroup != null -> R.string.replace_exercise_title
                    pickerForCardio -> R.string.choose_cardio_exercise_title
                    else -> R.string.choose_exercise_title
                },
            ),
            exercises = uiState.exercises,
            isLoading = uiState.isLoadingLibrary,
            errorMessage = uiState.libraryError,
            onDismiss = {
                pickerVisible = false
                replacingGroup = null
                pickerForCardio = false
            },
            onSelect = { exercise ->
                pickerVisible = false
                pickerForCardio = false
                val targetGroup = replacingGroup
                replacingGroup = null
                if (targetGroup != null) {
                    val planEntry = uiState.selectedDayActions
                        .firstOrNull { it.actualGroup?.exerciseId == targetGroup.exerciseId }
                        ?.planEntry
                    viewModel.requestReplaceAction(
                        planEntry = planEntry,
                        group = targetGroup,
                        targetExercise = exercise,
                    )
                    if (targetGroup.exerciseId in expandedExerciseIds) {
                        expandedExerciseIds = expandedExerciseIds - targetGroup.exerciseId + exercise.id
                    }
                } else {
                    viewModel.addExercise(exercise)
                    expandedExerciseIds = expandedExerciseIds + exercise.id
                }
            },
            onManageLibrary = onOpenExerciseLibrary,
        )
    }

    editingNote?.let { (set, index) ->
        EditSetNoteDialog(
            exerciseName = set.exerciseName,
            setNumber = index + 1,
            initialNote = set.note,
            onDismiss = { editingNote = null },
            onConfirm = { note ->
                viewModel.updateSetNote(set.id, note)
                editingNote = null
            },
        )
    }

    editingRpe?.let { (set, index) ->
        EditRpeDialog(
            exerciseName = set.exerciseName,
            setNumber = index + 1,
            initialRpe = set.rpe,
            onDismiss = { editingRpe = null },
            onConfirm = { rpe ->
                viewModel.updateSetRpe(set.id, rpe)
                editingRpe = null
            },
        )
    }

    batchFillGroup?.let { group ->
        BatchFillDialog(
            exerciseName = group.exerciseName,
            existingSetCount = group.sets.size,
            initialCount = group.sets.size.coerceIn(1, 50),
            initialWeightKg = group.sets.lastOrNull()?.weightKg ?: 0.0,
            initialReps = group.sets.lastOrNull()?.reps ?: 0,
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

    detailGroup?.let { group ->
        val libraryExercise = uiState.exercises.firstOrNull { it.id == group.exerciseId }
        ExerciseDetailDialog(
            exerciseName = libraryExercise?.shownName ?: group.exerciseName,
            libraryExercise = libraryExercise,
            history = uiState.exerciseHistories[group.exerciseId],
            onDismiss = { detailGroup = null },
            onChangeMedia = libraryExercise?.let { exercise ->
                {
                    detailGroup = null
                    previewMediaReplaceGroup = group
                    previewMediaExercise = exercise
                }
            },
            onReplaceAction = libraryExercise?.let {
                {
                    detailGroup = null
                    replacingGroup = group
                    pickerForCardio = false
                    pickerVisible = true
                }
            },
        )
    }

    restSettingGroup?.let { group ->
        SetGroupRestDialog(
            exerciseName = group.exerciseName,
            initialRestSeconds = group.restSeconds,
            globalDefaultSeconds = GymLogSettings.restSeconds(context),
            onDismiss = { restSettingGroup = null },
            onConfirm = { seconds ->
                viewModel.updateGroupRestSeconds(group, seconds)
                restSettingGroup = null
            },
        )
    }

    recordTypeGroup?.let { group ->
        SetRecordTypeDialog(
            exerciseName = group.exerciseName,
            initialType = group.recordType,
            onDismiss = { recordTypeGroup = null },
            onConfirm = { type ->
                viewModel.updateGroupRecordType(group, type)
                recordTypeGroup = null
            },
        )
    }

    val titleDate = uiState.selectedDate
    if (editingDayTitle && titleDate != null) {
        EditDayTitleDialog(
            initialTitle = uiState.selectedTitle,
            defaultTitle = formatDateTitle(titleDate),
            onDismiss = { editingDayTitle = false },
            onConfirm = { title ->
                viewModel.setDayTitle(titleDate, title)
                editingDayTitle = false
            },
        )
    }

    restDayEditorInitialDate?.let { initialDate ->
        val existing = uiState.restDays[initialDate]
        RestDayEditorDialog(
            initialDate = initialDate,
            initialReason = existing?.reason,
            initialColorHex = existing?.colorHex,
            onDismiss = { restDayEditorInitialDate = null },
            onSave = { newDate, reason, colorHex ->
                viewModel.saveRestDay(newDate, reason, colorHex)
                if (newDate != initialDate) {
                    viewModel.deleteRestDay(initialDate)
                }
                restDayEditorInitialDate = null
            },
        )
    }

    pendingDeleteRestDay?.let { date ->
        val existing = uiState.restDays[date]
        AlertDialog(
            onDismissRequest = { pendingDeleteRestDay = null },
            title = { Text(stringResource(R.string.rest_day_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.rest_day_delete_message,
                        date.toString(),
                        existing?.reason.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRestDay(date)
                        pendingDeleteRestDay = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRestDay = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    planRulesDialog?.let { (name, notes) ->
        PlanRulesDialog(
            planName = name,
            notes = notes,
            onDismiss = { planRulesDialog = null },
        )
    }

    previewMediaExercise?.let { exercise ->
        ExerciseGifPreviewDialog(
            exercise = exercise,
            onDismiss = {
                previewMediaExercise = null
                previewMediaReplaceGroup = null
            },
            onReplaceExercise = previewMediaReplaceGroup?.let { group ->
                {
                    previewMediaExercise = null
                    previewMediaReplaceGroup = null
                    replacingGroup = group
                    pickerForCardio = false
                    pickerVisible = true
                }
            },
        )
    }

    replacingPlanEntry?.let { target ->
        ExercisePickerDialog(
            title = stringResource(R.string.plan_change_action_title),
            exercises = uiState.exercises,
            isLoading = uiState.isLoadingLibrary,
            errorMessage = uiState.libraryError,
            onDismiss = { replacingPlanEntry = null },
            onSelect = { exercise ->
                val actualGroup = uiState.selectedDayActions
                    .firstOrNull { it.planEntry?.id == target.id }
                    ?.actualGroup
                viewModel.requestReplaceAction(
                    planEntry = target,
                    group = actualGroup,
                    targetExercise = exercise,
                )
                replacingPlanEntry = null
            },
            onManageLibrary = onOpenExerciseLibrary,
        )
    }

    if (sortModeVisible && uiState.selectedDayActions.isNotEmpty()) {
        DayActionSortDialog(
            actions = uiState.selectedDayActions,
            onOrderChange = viewModel::reorderDayActions,
            onDismiss = { sortModeVisible = false },
        )
    }

    pendingDeleteAction?.let { action ->
        DayActionDeleteDialog(
            action = action,
            onConfirm = {
                viewModel.deleteDayAction(action)
                pendingDeleteAction = null
            },
            onDismiss = { pendingDeleteAction = null },
        )
    }

    copyDatePickerSource?.let { sourceDate ->
        AiDatePickerDialog(
            initialDate = if (sourceDate == LocalDate.now()) sourceDate.plusDays(1) else LocalDate.now(),
            title = stringResource(R.string.plan_copy_to_title),
            onDismiss = { copyDatePickerSource = null },
            onConfirm = { targetDate ->
                viewModel.copyDayPlan(sourceDate, targetDate)
            },
        )
    }

    AerobicRecordDialogHost(
        uiState = aerobicUiState,
        viewModel = aerobicViewModel,
    )

    pendingDeletePlanDate?.let { date ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlanDate = null },
            title = { Text(stringResource(R.string.plan_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.plan_delete_confirm_message, date.toString()))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDayPlan(date)
                        pendingDeletePlanDate = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.plan_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlanDate = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    uiState.replacementPreview?.let { preview ->
        ExerciseReplacementConfirmDialog(
            preview = preview,
            onConfirm = viewModel::confirmReplacement,
            onDismiss = viewModel::dismissReplacementPreview,
        )
    }
    uiState.replacementError?.takeIf { uiState.replacementPreview == null }?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearReplacementError,
            title = { Text(stringResource(R.string.action_error_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::clearReplacementError) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
private fun CalendarModeToggle(
    selected: CalendarViewMode,
    onSelect: (CalendarViewMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            CalendarViewMode.TRAINING to stringResource(R.string.calendar_mode_training),
            CalendarViewMode.DIET to stringResource(R.string.calendar_mode_diet),
        ).forEach { (mode, label) ->
            val active = selected == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    )
                    .clickable { onSelect(mode) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenStats: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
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
        if (onOpenStats != null) {
            IconButton(onClick = onOpenStats) {
                Icon(
                    imageVector = StatsIcon,
                    contentDescription = stringResource(R.string.tab_stats),
                )
            }
        }
        if (onOpenSettings != null) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.tab_settings),
                )
            }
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
    daySummaries: Map<LocalDate, String>,
    dayAerobicSummaries: Map<LocalDate, String>,
    plannedDates: Set<LocalDate>,
    restDays: Map<LocalDate, RestDayEntity>,
    viewMode: CalendarViewMode,
    dayDietCalories: Map<LocalDate, Int>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val firstDay = month.atDay(1)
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
                            summary = daySummaries[date],
                            aerobicSummary = dayAerobicSummaries[date],
                            hasPlan = date in plannedDates,
                            restDay = restDays[date],
                            viewMode = viewMode,
                            dietCalories = dayDietCalories[date],
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(DAY_CELL_ASPECT),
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
    summary: String?,
    aerobicSummary: String?,
    hasPlan: Boolean,
    restDay: RestDayEntity?,
    viewMode: CalendarViewMode,
    dietCalories: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cellBackground = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .aspectRatio(DAY_CELL_ASPECT)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cellBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isToday -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (
                            isSelected || isToday || (hasPlan && viewMode == CalendarViewMode.TRAINING)
                        ) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        color = when {
                            isToday -> MaterialTheme.colorScheme.onPrimary
                            else -> contentColor
                        },
                    )
                }
                if (hasPlan && viewMode == CalendarViewMode.TRAINING) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                },
                            )
                            .padding(horizontal = 2.dp, vertical = 0.5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.plan_marker_short),
                            fontSize = 7.sp,
                            lineHeight = 8.sp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onTertiary
                            },
                        )
                    }
                }
                if (aerobicSummary != null && viewMode == CalendarViewMode.TRAINING) {
                    Text(
                        text = stringResource(R.string.day_cell_aerobic_marker),
                        modifier = Modifier.align(Alignment.TopStart),
                        fontSize = 7.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                    )
                }
            }
            if (viewMode == CalendarViewMode.DIET) {
                if (dietCalories != null) {
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                            .padding(vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (dietCalories > 0) {
                                stringResource(R.string.day_cell_diet_kcal, dietCalories)
                            } else {
                                stringResource(R.string.day_cell_diet_marker)
                            },
                            fontSize = 8.sp,
                            lineHeight = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                        )
                    }
                }
            } else if (totalVolume != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        .padding(vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.day_cell_volume, formatAmount(totalVolume)),
                        fontSize = 8.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            val summaryText = summary ?: if (viewMode == CalendarViewMode.TRAINING) aerobicSummary else null
            if (viewMode == CalendarViewMode.TRAINING && summaryText != null) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 10.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else if (viewMode == CalendarViewMode.TRAINING && restDay != null) {
                Spacer(Modifier.height(2.dp))
                val restColor = restColorFromHex(restDay.colorHex)
                val restContent = if (restColor.luminance() > 0.52f) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(restColor)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                ) {
                    Text(
                        text = restDayShortLabel(restDay.reason),
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = restContent,
                    )
                }
            }
        }
    }
}

@Composable
private fun restDayShortLabel(reason: String): String {
    val trimmed = reason.trim()
    return if (trimmed.length <= 3) trimmed else trimmed.take(2) + "…"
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
    title: String,
    hasCustomTitle: Boolean,
    totalVolume: Double,
    totalSets: Int,
    doneSets: Int,
    formalSets: Int,
    warmupSets: Int,
    dropSets: Int,
    exerciseCount: Int,
    hasRecords: Boolean,
    onEditTitle: () -> Unit,
    onOpenAerobic: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasCustomTitle) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatDateTitle(date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onOpenAerobic) {
                Text(stringResource(R.string.aerobic_entry_button))
            }
            IconButton(onClick = onEditTitle) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.day_title_edit_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
                    R.string.day_sets_done_summary,
                    doneSets,
                    totalSets,
                    exerciseCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.day_sets_breakdown,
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
            .padding(horizontal = 24.dp, vertical = 28.dp),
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
@OptIn(ExperimentalFoundationApi::class)
private fun ExerciseCard(
    group: ExerciseGroup,
    libraryExercise: ExerciseEntity?,
    plannedAction: CalendarDayAction? = null,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onPreviewMedia: () -> Unit,
    onAddSet: () -> Unit,
    onBatchFill: () -> Unit,
    onShowDetail: () -> Unit,
    onSetRest: () -> Unit,
    onSetRecordType: () -> Unit,
    onLongPress: () -> Unit,
    onReplace: () -> Unit,
    onClearGroup: () -> Unit,
    onSetTypeChange: (WorkoutSetEntity, SetType) -> Unit,
    onSetDoneClick: (WorkoutSetEntity) -> Unit,
    onManualRest: () -> Unit,
    onDuplicateSet: (WorkoutSetEntity) -> Unit,
    onSetWeightChange: (WorkoutSetEntity, Double) -> Unit,
    onSetRepsChange: (WorkoutSetEntity, Int) -> Unit,
    onEditNote: (WorkoutSetEntity, Int) -> Unit,
    onEditRpe: (WorkoutSetEntity, Int) -> Unit,
    onDeleteSet: (WorkoutSetEntity, Int) -> Unit,
    onReplacePlanAction: (() -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val doneSetCount = group.doneSetCount
    val groupCompleted = group.isCompleted

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onToggleExpanded,
                        onLongClick = onLongPress,
                    )
                    .padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (libraryExercise != null) {
                    ExerciseThumbnail(
                        exercise = libraryExercise,
                        size = 44.dp,
                        onClick = onPreviewMedia,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = libraryExercise?.shownName ?: group.exerciseName,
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
                            formatAmount(group.formalVolume),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.exercise_settings),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_detail_menu)) },
                            onClick = {
                                menuExpanded = false
                                onShowDetail()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.set_group_rest_menu)) },
                            onClick = {
                                menuExpanded = false
                                onSetRest()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.set_record_type_menu)) },
                            onClick = {
                                menuExpanded = false
                                onSetRecordType()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.replace_exercise_menu)) },
                            onClick = {
                                menuExpanded = false
                                onReplace()
                            },
                        )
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
                                    text = stringResource(R.string.delete_exercise_group_menu),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onClearGroup()
                            },
                        )
                    }
                }
            }

            Text(
                text = if (groupCompleted) {
                    stringResource(R.string.action_completed)
                } else {
                    stringResource(
                        R.string.action_completion_progress,
                        doneSetCount,
                        group.sets.size,
                    )
                },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = if (groupCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )

            if (plannedAction?.planEntry != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.plan_target_line,
                                plannedAction.targetText.orEmpty(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (!plannedAction.notes.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.plan_entry_notes, plannedAction.notes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (onReplacePlanAction != null) {
                        TextButton(
                            onClick = onReplacePlanAction,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.plan_change_action),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    group.sets.forEach { set ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (set.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (expanded) R.string.collapse_group else R.string.expand_group,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (expanded) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                group.sets.forEachIndexed { index, set ->
                    SwipeToDeleteBox(
                        onDeleteRequest = { onDeleteSet(set, index) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SetRow(
                            set = set,
                            index = index,
                            recordType = group.recordType,
                            onTypeChange = { type -> onSetTypeChange(set, type) },
                            onDoneClick = { onSetDoneClick(set) },
                            onManualRest = onManualRest,
                            onDuplicate = { onDuplicateSet(set) },
                            onWeightChange = { weightKg -> onSetWeightChange(set, weightKg) },
                            onRepsChange = { reps -> onSetRepsChange(set, reps) },
                            onEditNote = { onEditNote(set, index) },
                            onEditRpe = { onEditRpe(set, index) },
                            onDelete = { onDeleteSet(set, index) },
                            onClearGroup = onClearGroup,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onAddSet) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(stringResource(R.string.add_set))
                    }
                }
            }
        }
    }
}

@Composable
private fun SetRow(
    set: WorkoutSetEntity,
    index: Int,
    recordType: ExerciseRecordType,
    onTypeChange: (SetType) -> Unit,
    onDoneClick: () -> Unit,
    onManualRest: () -> Unit,
    onDuplicate: () -> Unit,
    onWeightChange: (Double) -> Unit,
    onRepsChange: (Int) -> Unit,
    onEditNote: () -> Unit,
    onEditRpe: () -> Unit,
    onDelete: () -> Unit,
    onClearGroup: () -> Unit,
) {
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var weightText by remember(set.id) { mutableStateOf(formatAmount(set.weightKg)) }
    var repsText by remember(set.id) { mutableStateOf(set.reps.toString()) }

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
    val badgeText = when (set.setType) {
        SetType.DEFAULT -> (index + 1).toString()
        SetType.WARMUP -> stringResource(R.string.set_badge_warmup)
        SetType.DROP -> stringResource(R.string.set_badge_drop)
    }
    val rowBackground = if (set.done) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        Color.Transparent
    }
    val secondaryContentColor = if (set.done) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(rowBackground)
                .padding(horizontal = if (set.done) 5.dp else 0.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 32.dp, minHeight = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (set.done) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                            } else {
                                badgeBackground
                            },
                        )
                        .clickable { typeMenuExpanded = true }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (set.done) MaterialTheme.colorScheme.onSurface else badgeContent,
                        fontWeight = FontWeight.SemiBold,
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

            Spacer(Modifier.width(6.dp))
            if (recordType == ExerciseRecordType.WEIGHT_REPS) {
                InlineNumberField(
                    value = weightText,
                    modifier = Modifier.weight(1f),
                    highlighted = set.done,
                    onValueChange = { raw ->
                        val filtered = raw
                            .filter { it.isDigit() || it == '.' || it == ',' }
                            .take(8)
                        weightText = filtered
                        val parsed = filtered.trim().replace(',', '.').toDoubleOrNull()
                        if (parsed != null && parsed.isFinite() && parsed >= 0.0 && parsed != set.weightKg) {
                            onWeightChange(parsed)
                        }
                    },
                    onFocusLost = {
                        val parsed = weightText.trim().replace(',', '.').toDoubleOrNull()
                        if (parsed != null && parsed.isFinite() && parsed >= 0.0) {
                            weightText = formatAmount(parsed)
                        } else {
                            weightText = formatAmount(set.weightKg)
                        }
                    },
                    keyboardType = KeyboardType.Decimal,
                )
                Text(
                    text = "kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryContentColor,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            } else {
                Text(
                    text = stringResource(
                        if (recordType == ExerciseRecordType.BODYWEIGHT) {
                            R.string.record_type_bodyweight
                        } else {
                            R.string.record_type_reps_only
                        },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryContentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 3.dp),
                )
            }
            Text(
                text = "×",
                style = MaterialTheme.typography.bodySmall,
                color = secondaryContentColor,
                modifier = Modifier.padding(horizontal = 1.dp),
            )
            InlineNumberField(
                value = repsText,
                modifier = Modifier.weight(1f),
                highlighted = set.done,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(4)
                    repsText = filtered
                    val parsed = filtered.toIntOrNull()
                    if (parsed != null && parsed >= 0 && parsed != set.reps) {
                        onRepsChange(parsed)
                    }
                },
                onFocusLost = {
                    val parsed = repsText.toIntOrNull()
                    repsText = if (parsed != null && parsed >= 0) parsed.toString() else set.reps.toString()
                },
                keyboardType = KeyboardType.Number,
            )
            Text(
                text = "次",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryContentColor,
                modifier = Modifier.padding(start = 2.dp),
            )
            FilledIconButton(
                onClick = onDoneClick,
                modifier = Modifier.size(38.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (set.done) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (set.done) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(
                        if (set.done) R.string.set_mark_undone else R.string.set_mark_done,
                        index + 1,
                    ),
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                IconButton(
                    onClick = { moreMenuExpanded = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.more_actions),
                        modifier = Modifier.size(20.dp),
                        tint = secondaryContentColor,
                    )
                }
                DropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.start_rest_manually)) },
                        onClick = {
                            moreMenuExpanded = false
                            onManualRest()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.duplicate_this_set)) },
                        onClick = {
                            moreMenuExpanded = false
                            onDuplicate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.mark_as_warmup)) },
                        onClick = {
                            moreMenuExpanded = false
                            if (set.setType != SetType.WARMUP) onTypeChange(SetType.WARMUP)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.mark_as_drop)) },
                        onClick = {
                            moreMenuExpanded = false
                            if (set.setType != SetType.DROP) onTypeChange(SetType.DROP)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.input_set_note)) },
                        onClick = {
                            moreMenuExpanded = false
                            onEditNote()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.set_rpe_menu)) },
                        onClick = {
                            moreMenuExpanded = false
                            onEditRpe()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete_this_set)) },
                        onClick = {
                            moreMenuExpanded = false
                            onDelete()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.clear_exercise_group),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            moreMenuExpanded = false
                            onClearGroup()
                        },
                    )
                }
            }
        }
        val extraParts = listOfNotNull(
            set.rpe?.let { stringResource(R.string.set_rpe_summary, formatAmount(it.toDouble())) },
            set.note?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.record_note, it) },
        )
        if (extraParts.isNotEmpty()) {
            Text(
                text = extraParts.joinToString(" · "),
                modifier = Modifier.padding(start = 38.dp, end = 8.dp, bottom = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InlineNumberField(
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    keyboardType: KeyboardType,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .defaultMinSize(minWidth = 38.dp)
            .onFocusChanged { state ->
                if (!state.isFocused) onFocusLost()
            },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (highlighted) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    )
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                innerTextField()
            }
        },
    )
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
