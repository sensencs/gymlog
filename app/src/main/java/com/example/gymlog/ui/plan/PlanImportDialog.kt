package com.example.gymlog.ui.plan

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.plan.PlanImportMode
import com.example.gymlog.data.plan.ExerciseNameMatcher
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.ui.calendar.ExercisePickerDialog
import com.example.gymlog.ui.components.ExerciseGifPreviewDialog
import com.example.gymlog.ui.components.ExerciseThumbnail
import java.time.LocalDate

@Composable
fun PlanImportScreen(
    onDismiss: () -> Unit,
    viewModel: PlanImportViewModel = viewModel(key = "plan-import"),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val success = state.success
    var previewMediaExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var replacingActionName by remember { mutableStateOf<String?>(null) }
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.loadFile(uri)
    }
    LaunchedEffect(Unit) {
        viewModel.reset()
    }
    BackHandler(enabled = !state.isImporting) {
        onDismiss()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        val previewVisible = success == null && !state.isParsing &&
            state.template != null && state.scheduled != null
        val keptEntriesForTopButton = state.scheduled?.entries?.count { entry ->
            entry.date?.toEpochDay()?.let { epoch -> epoch !in state.skipDates } == true
        } ?: 0
        val canConfirmFromTop = !state.isImporting && state.startDateValid &&
            keptEntriesForTopButton > 0
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                enabled = !state.isImporting,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                )
                            }
                            Text(
                                text = stringResource(R.string.plan_import_title),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (previewVisible) {
                                TextButton(
                                    onClick = { filePicker.launch(arrayOf("*/*")) },
                                    enabled = !state.isImporting,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    Text(stringResource(R.string.plan_import_choose_again_short))
                                }
                                TextButton(
                                    onClick = viewModel::confirmImport,
                                    enabled = canConfirmFromTop,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    Text(stringResource(R.string.plan_import_confirm_top_button))
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            },
            bottomBar = {
                if (previewVisible) {
                    PlanImportConfirmBar(
                        state = state,
                        onConfirm = viewModel::confirmImport,
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when {
                    success != null -> PlanImportSuccessContent(
                        success = success,
                        onDone = onDismiss,
                    )
                    state.isParsing -> PlanImportLoadingContent()
                    state.template == null || state.scheduled == null -> PlanChooseFileContent(
                        error = state.error,
                        onPickFile = { filePicker.launch(arrayOf("*/*")) },
                        onDismissError = viewModel::clearError,
                    )
                    else -> PlanImportPreviewContent(
                        state = state,
                        onStartDateChange = viewModel::updateStartDateText,
                        onUseToday = { viewModel.updateStartDateText(LocalDate.now().toString()) },
                        onToggleSkipDate = viewModel::toggleSkipDate,
                        onToggleWeekdaySkip = viewModel::toggleWeekdaySkip,
                        onModeChange = viewModel::setMode,
                        onPreviewMedia = { exercise -> previewMediaExercise = exercise },
                        onReplaceAction = { rawName -> replacingActionName = rawName },
                    )
                }
            }
        }
    }

    previewMediaExercise?.let { exercise ->
        ExerciseGifPreviewDialog(
            exercise = exercise,
            onDismiss = { previewMediaExercise = null },
        )
    }
    replacingActionName?.let { rawName ->
        ExercisePickerDialog(
            title = stringResource(R.string.plan_change_action_title),
            exercises = state.exercises,
            isLoading = false,
            errorMessage = null,
            onDismiss = { replacingActionName = null },
            onSelect = { exercise ->
                viewModel.remapPlanAction(rawName, exercise)
                replacingActionName = null
            },
        )
    }
}

@Composable
private fun PlanChooseFileContent(
    error: String?,
    onPickFile: () -> Unit,
    onDismissError: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(96.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "XLSX",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.plan_import_pick_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.plan_import_pick_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (error != null) {
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    TextButton(onClick = onDismissError) {
                        Text(stringResource(R.string.plan_import_dismiss_error))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onPickFile,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.plan_import_pick_button))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.plan_import_supported_formats),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlanImportLoadingContent() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.plan_import_parsing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlanImportPreviewContent(
    state: PlanImportUiState,
    onStartDateChange: (String) -> Unit,
    onUseToday: () -> Unit,
    onToggleSkipDate: (Long) -> Unit,
    onToggleWeekdaySkip: (Int) -> Unit,
    onModeChange: (PlanImportMode) -> Unit,
    onPreviewMedia: (ExerciseEntity) -> Unit,
    onReplaceAction: (String) -> Unit,
) {
    val template = state.template ?: return
    val scheduled = state.scheduled ?: return
    val weekdays = scheduled.dates.map { it.dayOfWeek.value }.distinct().sorted()
    val uniqueActions = template.entries
        .map { it.exerciseName }
        .distinctBy { ExerciseNameMatcher.aliasKey(it) }

    LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.error?.let { message ->
                item(key = "error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = message,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            item(key = "file-summary") {
                Column {
                    Text(
                        text = template.planName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.plan_import_file_name, state.fileName.orEmpty()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "detected-headers") {
                PlanSectionCard(title = stringResource(R.string.plan_import_detected_headers)) {
                    Text(
                        text = template.detectedHeaders.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (template.sampleRows.isNotEmpty()) {
                item(key = "sample-rows") {
                    PlanSectionCard(title = stringResource(R.string.plan_import_preview_rows)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            template.sampleRows.forEach { row ->
                                Text(
                                    text = row.joinToString("  ·  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "action-matches") {
                PlanSectionCard(title = stringResource(R.string.plan_import_action_matching)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.plan_import_action_matching_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        uniqueActions.forEach { rawName ->
                            val matchedExercise = state.actionMatches[ExerciseNameMatcher.aliasKey(rawName)]
                                ?.let { id -> state.exercises.firstOrNull { it.id == id } }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (matchedExercise != null) {
                                    ExerciseThumbnail(
                                        exercise = matchedExercise,
                                        size = 44.dp,
                                        onClick = { onPreviewMedia(matchedExercise) },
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
                                        text = rawName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (matchedExercise != null) {
                                        Text(
                                            text = stringResource(
                                                R.string.plan_action_matched_to,
                                                matchedExercise.shownName,
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.plan_action_unmatched),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                                if (matchedExercise != null) {
                                    TextButton(
                                        onClick = { onPreviewMedia(matchedExercise) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.view_gif),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { onReplaceAction(rawName) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.plan_change_action),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "start-date") {
                PlanSectionCard(title = stringResource(R.string.plan_import_start_date_title)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.startDateText,
                            onValueChange = onStartDateChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.plan_import_start_date_label)) },
                            placeholder = { Text(stringResource(R.string.plan_import_today_placeholder)) },
                            singleLine = true,
                            isError = !state.startDateValid,
                            supportingText = if (!state.startDateValid) {
                                { Text(stringResource(R.string.plan_import_date_error)) }
                            } else {
                                null
                            },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onUseToday) {
                                Text(stringResource(R.string.plan_import_use_today))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.plan_import_schedule_summary,
                                    scheduled.dayCount,
                                    scheduled.entryCount,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(R.string.plan_import_week_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "skip-header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.plan_import_skip_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.plan_import_skip_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        weekdays.forEach { weekday ->
                            val dates = scheduled.dates.filter { it.dayOfWeek.value == weekday }
                            val allSkipped = dates.isNotEmpty() && dates.all { it.toEpochDay() in state.skipDates }
                            FilterChip(
                                selected = allSkipped,
                                onClick = { onToggleWeekdaySkip(weekday) },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.plan_import_weekday_chip,
                                            weekdayLabel(weekday),
                                            dates.size,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            items(scheduled.dates, key = { it.toEpochDay() }) { date ->
                val epoch = date.toEpochDay()
                val skipped = epoch in state.skipDates
                val hasRecord = epoch in state.existingRecordDates
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (skipped) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surface,
                        )
                        .clickable { onToggleSkipDate(epoch) }
                        .padding(start = 2.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = skipped,
                        onCheckedChange = { onToggleSkipDate(epoch) },
                    )
                    Text(
                        text = formatPlanDate(date),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (hasRecord) {
                        Text(
                            text = stringResource(R.string.plan_import_has_record),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item(key = "mode") {
                PlanSectionCard(title = stringResource(R.string.plan_import_mode_title)) {
                    Column {
                        PlanModeRow(
                            label = stringResource(R.string.plan_import_mode_append),
                            description = stringResource(R.string.plan_import_mode_append_hint),
                            selected = state.mode == PlanImportMode.APPEND,
                            onClick = { onModeChange(PlanImportMode.APPEND) },
                        )
                        PlanModeRow(
                            label = stringResource(R.string.plan_import_mode_overwrite),
                            description = stringResource(R.string.plan_import_mode_overwrite_hint),
                            selected = state.mode == PlanImportMode.OVERWRITE_FUTURE,
                            onClick = { onModeChange(PlanImportMode.OVERWRITE_FUTURE) },
                        )
                        Text(
                            text = stringResource(R.string.plan_import_actual_safe_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            if (!template.rulesText.isNullOrBlank()) {
                item(key = "rules-preview") {
                    PlanSectionCard(title = stringResource(R.string.plan_import_notes_title)) {
                        Text(
                            text = template.rulesText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 8,
                        )
                    }
                }
            }

            item(key = "bottom-space") {
                Spacer(Modifier.height(8.dp))
            }
        }
}

@Composable
private fun PlanImportConfirmBar(
    state: PlanImportUiState,
    onConfirm: () -> Unit,
) {
    val scheduled = state.scheduled ?: return
    val keptEntries = scheduled.entries.count { entry ->
        entry.date?.toEpochDay()?.let { epoch -> epoch !in state.skipDates } == true
    }
    val keptDates = scheduled.dates.count { it.toEpochDay() !in state.skipDates }
    val skippedCount = scheduled.dates.size - keptDates
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        ) {
            state.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = stringResource(
                    R.string.plan_import_confirm_summary,
                    keptDates,
                    keptEntries,
                    skippedCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onConfirm,
                enabled = !state.isImporting && state.startDateValid && keptEntries > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                if (state.isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.plan_import_confirm_button_summary,
                            keptDates,
                            keptEntries,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            content()
        }
    }
}

@Composable
private fun PlanModeRow(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlanImportSuccessContent(
    success: PlanImportSuccess,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(84.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.plan_import_success_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = success.planName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                R.string.plan_import_success_summary,
                success.dayCount,
                success.entryCount,
                success.targetSetCount,
            ),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (success.skippedDayCount > 0) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.plan_import_success_skipped, success.skippedDayCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(stringResource(R.string.plan_import_done))
        }
    }
}

private fun weekdayLabel(weekday: Int): String = listOf("一", "二", "三", "四", "五", "六", "日")[weekday - 1]

private fun formatPlanDate(date: LocalDate): String =
    "${date} 周${weekdayLabel(date.dayOfWeek.value)}"
