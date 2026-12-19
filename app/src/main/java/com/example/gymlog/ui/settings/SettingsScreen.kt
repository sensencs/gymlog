package com.example.gymlog.ui.settings

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.data.HomeImageStore
import com.example.gymlog.ui.profile.UserProfileSummaryViewModel
import com.example.gymlog.ui.profile.UserProfileEditViewModel
import com.example.gymlog.ui.profile.UserProfileFormFields
import com.example.gymlog.ui.ai.AiConfigViewModel
import com.example.gymlog.domain.model.ThemeMode
import com.example.gymlog.ui.theme.ThemeViewModel
import com.example.gymlog.ui.timer.RestTimerViewModel
import com.example.gymlog.timer.formatRemaining
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onImportPlan: () -> Unit = {},
    onOpenExerciseLibrary: () -> Unit = {},
    onOpenUserProfile: () -> Unit = {},
    onOpenAiAnalysis: () -> Unit = {},
    onOpenStatsCategories: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    viewModel: SettingsViewModel = viewModel(),
    timerViewModel: RestTimerViewModel = viewModel(),
    profileViewModel: UserProfileSummaryViewModel = viewModel(),
    aiConfigViewModel: AiConfigViewModel = viewModel(key = "ai-config-settings"),
    themeViewModel: ThemeViewModel = viewModel(),
    userProfileEditViewModel: UserProfileEditViewModel = viewModel(key = "user-profile-edit-inline"),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val aiConfigUiState by aiConfigViewModel.uiState.collectAsStateWithLifecycle()
    val themeUiState by themeViewModel.uiState.collectAsStateWithLifecycle()
    val profileEditUiState by userProfileEditViewModel.uiState.collectAsStateWithLifecycle()
    var isWorking by remember { mutableStateOf(false) }
    // 普通 remember：每次进入设置页都从全部收起开始，不在页面间保留展开状态。
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var hasHomeImage by remember { mutableStateOf(HomeImageStore.currentFile(context) != null) }

    val initialRestSeconds = remember { GymLogSettings.restSeconds(context) }
    var savedRestSeconds by remember { mutableStateOf(initialRestSeconds) }
    var restMinutesText by remember { mutableStateOf((initialRestSeconds / 60).toString()) }
    var restSecondsText by remember { mutableStateOf((initialRestSeconds % 60).toString()) }
    var restError by remember { mutableStateOf(false) }
    var vibrationEnabled by remember { mutableStateOf(GymLogSettings.vibrationEnabled(context)) }
    var soundEnabled by remember { mutableStateOf(GymLogSettings.soundEnabled(context)) }
    var hasOverlayPermission by remember { mutableStateOf(AndroidSettings.canDrawOverlays(context)) }
    var showHistoryImport by rememberSaveable { mutableStateOf(false) }
    val backupFileName = remember {
        "gymcat_backup_${LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))}.csv"
    }
    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null && !isWorking) {
            isWorking = true
            viewModel.saveCsvToUri(uri) { result ->
                isWorking = false
                Toast.makeText(
                    context,
                    if (result.isSuccess) R.string.csv_saved else R.string.csv_save_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val homeImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    HomeImageStore.importFromUri(context, uri)
                }
                if (result.isSuccess) hasHomeImage = true
                Toast.makeText(
                    context,
                    if (result.isSuccess) R.string.home_image_changed else R.string.home_image_change_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = AndroidSettings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                    )
                }
                Text(
                    text = stringResource(R.string.settings_export_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            Text(
                text = stringResource(R.string.settings_export_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Text(
            text = stringResource(R.string.settings_collapsible_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_user_profile_title),
            summary = if (profileUiState.summary != null) {
                stringResource(R.string.settings_summary_profile_filled)
            } else {
                stringResource(R.string.settings_summary_profile_empty)
            },
            expanded = expandedKey == "profile",
            onToggle = { expandedKey = if (expandedKey == "profile") null else "profile" },
        ) {
            LaunchedEffect(Unit) {
                userProfileEditViewModel.load()
            }
            LaunchedEffect(profileEditUiState.savedSuccess) {
                if (profileEditUiState.savedSuccess) {
                    userProfileEditViewModel.consumeSavedSuccess()
                    expandedKey = null
                }
            }
            UserProfileFormFields(
                uiState = profileEditUiState,
                onNameChange = userProfileEditViewModel::updateName,
                onAgeChange = userProfileEditViewModel::updateAge,
                onHeightChange = userProfileEditViewModel::updateHeight,
                onWeightChange = userProfileEditViewModel::updateWeight,
                onSave = userProfileEditViewModel::save,
            )
            TextButton(
                onClick = onOpenUserProfile,
            ) {
                Text(stringResource(R.string.open_user_profile_full))
            }
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_ai_analysis_title),
            summary = stringResource(R.string.settings_summary_ai_chat),
            expanded = expandedKey == "ai_chat",
            onToggle = { expandedKey = if (expandedKey == "ai_chat") null else "ai_chat" },
        ) {
            OutlinedButton(
                onClick = onOpenAiAnalysis,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.manage_ai_analysis))
            }
            Text(
                text = stringResource(R.string.settings_ai_analysis_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsNavigationCard(
            title = stringResource(R.string.settings_stats_categories_entry_title),
            summary = stringResource(R.string.settings_stats_categories_entry_subtitle),
            onClick = onOpenStatsCategories,
        )

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_ai_config_title),
            summary = when {
                aiConfigUiState.isLoading -> stringResource(R.string.settings_summary_loading)
                aiConfigUiState.isConfigured -> stringResource(R.string.settings_summary_configured)
                else -> stringResource(R.string.settings_summary_not_configured)
                },
            expanded = expandedKey == "ai_config",
            onToggle = { expandedKey = if (expandedKey == "ai_config") null else "ai_config" },
        ) {
            OutlinedTextField(
                value = aiConfigUiState.baseUrl,
                onValueChange = aiConfigViewModel::updateBaseUrl,
                modifier = Modifier.fillMaxWidth(),
                enabled = !aiConfigUiState.isLoading,
                singleLine = true,
                label = { Text(stringResource(R.string.ai_config_base_url_label)) },
                placeholder = { Text(stringResource(R.string.ai_config_base_url_placeholder)) },
                isError = aiConfigUiState.baseUrlError != null,
                supportingText = aiConfigUiState.baseUrlError?.let { message -> { Text(message) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            OutlinedTextField(
                value = aiConfigUiState.apiKey,
                onValueChange = aiConfigViewModel::updateApiKey,
                modifier = Modifier.fillMaxWidth(),
                enabled = !aiConfigUiState.isLoading,
                singleLine = true,
                label = { Text(stringResource(R.string.ai_config_api_key_label)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            OutlinedTextField(
                value = aiConfigUiState.model,
                onValueChange = aiConfigViewModel::updateModel,
                modifier = Modifier.fillMaxWidth(),
                enabled = !aiConfigUiState.isLoading,
                singleLine = true,
                label = { Text(stringResource(R.string.ai_config_model_label)) },
                placeholder = { Text(stringResource(R.string.ai_config_model_placeholder)) },
                isError = aiConfigUiState.modelError != null,
                supportingText = aiConfigUiState.modelError?.let { message -> { Text(message) } },
            )
            Button(
                onClick = aiConfigViewModel::save,
                enabled = !aiConfigUiState.isLoading && !aiConfigUiState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        if (aiConfigUiState.isSaving) R.string.user_profile_saving else R.string.ai_config_save,
                    ),
                )
            }
            Text(
                text = aiConfigUiState.savedMessage ?: stringResource(R.string.settings_ai_config_hint),
                style = MaterialTheme.typography.bodySmall,
                color = if (aiConfigUiState.savedMessage != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_theme_title),
            summary = stringResource(
                when (themeUiState.mode) {
                    ThemeMode.LIGHT -> R.string.theme_mode_light
                    ThemeMode.DARK -> R.string.theme_mode_dark
                    ThemeMode.SYSTEM -> R.string.theme_mode_system
                },
            ),
            expanded = expandedKey == "theme",
            onToggle = { expandedKey = if (expandedKey == "theme") null else "theme" },
        ) {
            Text(
                text = stringResource(R.string.settings_theme_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ThemeOptionRow(
                label = stringResource(R.string.theme_mode_light),
                selected = themeUiState.mode == ThemeMode.LIGHT,
                onClick = { themeViewModel.setThemeMode(ThemeMode.LIGHT) },
            )
            ThemeOptionRow(
                label = stringResource(R.string.theme_mode_dark),
                selected = themeUiState.mode == ThemeMode.DARK,
                onClick = { themeViewModel.setThemeMode(ThemeMode.DARK) },
            )
            ThemeOptionRow(
                label = stringResource(R.string.theme_mode_system),
                selected = themeUiState.mode == ThemeMode.SYSTEM,
                onClick = { themeViewModel.setThemeMode(ThemeMode.SYSTEM) },
            )
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_home_image_title),
            summary = if (hasHomeImage) stringResource(R.string.settings_summary_home_image_set) else stringResource(R.string.settings_summary_home_image_unset),
            expanded = expandedKey == "home_image",
            onToggle = { expandedKey = if (expandedKey == "home_image") null else "home_image" },
        ) {
            OutlinedButton(
                onClick = {
                    homeImagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_change_home_image))
            }
            Text(
                text = stringResource(R.string.settings_home_image_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_exercise_library_title),
            summary = stringResource(R.string.settings_summary_exercise_library),
            expanded = expandedKey == "exercise_library",
            onToggle = { expandedKey = if (expandedKey == "exercise_library") null else "exercise_library" },
        ) {
            OutlinedButton(
                onClick = onOpenExerciseLibrary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.manage_exercise_library))
            }
            Text(
                text = stringResource(R.string.settings_exercise_library_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_timer_section_title),
            summary = stringResource(R.string.settings_summary_timer, formatRemaining(savedRestSeconds)),
            expanded = expandedKey == "timer",
            onToggle = { expandedKey = if (expandedKey == "timer") null else "timer" },
        ) {
            Text(
                text = stringResource(R.string.settings_rest_min_sec_label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = restMinutesText,
                    onValueChange = { value ->
                        restMinutesText = value.filter { it.isDigit() }.take(2)
                        restError = false
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.rest_duration_minutes)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = restError,
                )
                OutlinedTextField(
                    value = restSecondsText,
                    onValueChange = { value ->
                        restSecondsText = value.filter { it.isDigit() }.take(2)
                        restError = false
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.rest_duration_seconds)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = restError,
                )
                Button(
                    onClick = {
                        val minutes = restMinutesText.toIntOrNull()
                        val secondsPart = restSecondsText.toIntOrNull()
                        val totalSeconds = if (minutes != null && secondsPart != null) {
                            minutes * 60 + secondsPart
                        } else {
                            -1
                        }
                        if (
                            minutes != null && secondsPart != null &&
                            minutes in 0..30 && secondsPart in 0..59 &&
                            totalSeconds in GymLogSettings.MIN_REST_SECONDS..GymLogSettings.MAX_REST_SECONDS
                        ) {
                            GymLogSettings.setRestSeconds(context, totalSeconds)
                            savedRestSeconds = totalSeconds
                            restMinutesText = (totalSeconds / 60).toString()
                            restSecondsText = (totalSeconds % 60).toString()
                            restError = false
                            Toast.makeText(context, R.string.rest_seconds_saved, Toast.LENGTH_SHORT).show()
                        } else {
                            restError = true
                        }
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            }
            if (restError) {
                Text(
                    text = stringResource(R.string.rest_min_sec_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rest_timer_sound_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_sound_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = { checked ->
                        soundEnabled = checked
                        timerViewModel.setSoundEnabled(checked)
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rest_timer_vibration_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_vibrate_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = vibrationEnabled,
                    onCheckedChange = { checked ->
                        vibrationEnabled = checked
                        timerViewModel.setVibrationEnabled(checked)
                    },
                )
            }

            Text(
                text = stringResource(R.string.settings_overlay_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            Button(
                onClick = {
                    val packageUri = Uri.parse("package:${context.packageName}")
                    val overlayIntent = Intent(
                        AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        packageUri,
                    )
                    val started = runCatching { context.startActivity(overlayIntent) }
                    if (started.isFailure) {
                        runCatching {
                            context.startActivity(
                                Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.overlay_permission_button))
            }
            Text(
                text = stringResource(
                    if (hasOverlayPermission) {
                        R.string.overlay_permission_granted
                    } else {
                        R.string.overlay_permission_missing
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (hasOverlayPermission) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = stringResource(R.string.overlay_permission_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_plan_title),
            summary = stringResource(R.string.settings_summary_plan),
            expanded = expandedKey == "plan",
            onToggle = { expandedKey = if (expandedKey == "plan") null else "plan" },
        ) {
            Button(
                onClick = onImportPlan,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.plan_import_entry))
            }
            Text(
                text = stringResource(R.string.settings_plan_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CollapsibleSettingSection(
            title = stringResource(R.string.settings_data_section_title),
            summary = stringResource(R.string.settings_summary_data),
            expanded = expandedKey == "data",
            onToggle = { expandedKey = if (expandedKey == "data") null else "data" },
        ) {
            Text(
                text = stringResource(R.string.settings_export_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = {
                    if (!isWorking) {
                        isWorking = true
                        viewModel.copyCsvToClipboard { result ->
                            isWorking = false
                            Toast.makeText(
                                context,
                                if (result.isSuccess) R.string.csv_copied else R.string.csv_copy_failed,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.copy_csv))
            }

            OutlinedButton(
                onClick = {
                    if (!isWorking) {
                        saveCsvLauncher.launch(backupFileName)
                    }
                },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.save_csv_local))
            }

            OutlinedButton(
                onClick = {
                    if (!isWorking) {
                        isWorking = true
                        viewModel.createCsvShareUri { result ->
                            isWorking = false
                            result.onSuccess { uri ->
                                val started = runCatching {
                                    context.startActivity(createCsvShareChooser(context, uri))
                                }
                                if (started.isFailure) {
                                    Toast.makeText(context, R.string.share_csv_failed, Toast.LENGTH_SHORT).show()
                                }
                            }.onFailure {
                                Toast.makeText(context, R.string.csv_export_failed, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.export_csv_file))
            }

            OutlinedButton(
                onClick = { showHistoryImport = true },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.import_history_csv))
            }
            Text(
                text = stringResource(R.string.history_import_entry_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (isWorking) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_export_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

    }

    if (showHistoryImport) {
        HistoryImportDialog(onDismiss = { showHistoryImport = false })
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun CollapsibleSettingSection(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingSectionSurface {
        SettingCardHeader(
            title = title,
            summary = summary,
            onClick = onToggle,
        ) {
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(
                    if (expanded) R.string.settings_collapse else R.string.settings_expand,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

/** 可点击进入二级页的设置卡片，复用与折叠模块完全相同的表面、标题、摘要与箭头规范。 */
@Composable
private fun SettingsNavigationCard(
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    SettingSectionSurface {
        SettingCardHeader(
            title = title,
            summary = summary,
            onClick = onClick,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingSectionSurface(
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun SettingCardHeader(
    title: String,
    summary: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (summary.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

private fun createCsvShareChooser(context: Context, uri: Uri): Intent {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.csv_share_subject))
        clipData = ClipData.newRawUri("GymCat CSV", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(sendIntent, context.getString(R.string.share_csv_chooser_title)).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
