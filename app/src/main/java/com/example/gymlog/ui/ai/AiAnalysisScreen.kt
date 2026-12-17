package com.example.gymlog.ui.ai

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.data.plan.AiPlanApplyMode
import com.example.gymlog.data.plan.AiPlanChange
import com.example.gymlog.data.plan.AiPlanChangeKind
import java.time.LocalDate

private enum class AiDateTarget { START, END }

@Composable
fun AiAnalysisScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiAnalysisViewModel = viewModel(key = "ai-analysis"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var dateTarget by remember { mutableStateOf<AiDateTarget?>(null) }
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { viewModel.load() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Text(
                text = stringResource(R.string.ai_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ai-description") {
                Text(
                    text = stringResource(R.string.ai_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item(key = "ai-date-range") {
                AiDateRangeCard(
                    startDate = uiState.startDate,
                    endDate = uiState.endDate,
                    onPickStart = { dateTarget = AiDateTarget.START },
                    onPickEnd = { dateTarget = AiDateTarget.END },
                )
            }
            item(key = "ai-report") {
                AiReportCard(
                    text = uiState.reportText,
                    isLoading = uiState.isReportLoading,
                    error = uiState.reportError,
                    onCopy = {
                        clipboard.setText(AnnotatedString(uiState.reportText))
                        Toast.makeText(context, R.string.ai_report_copied, Toast.LENGTH_SHORT).show()
                    },
                )
            }
            item(key = "ai-send") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_send_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.ai_send_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(uiState.promptText))
                                Toast.makeText(context, R.string.ai_prompt_copied, Toast.LENGTH_SHORT).show()
                            },
                            enabled = uiState.promptText.isNotBlank() && !uiState.isReportLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.ai_send_to_ai))
                        }
                    }
                }
            }
            item(key = "ai-return") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.ai_return_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.ai_return_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = uiState.aiReturnText,
                        onValueChange = viewModel::updateAiReturnText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        placeholder = { Text(stringResource(R.string.ai_return_placeholder)) },
                        minLines = 6,
                        maxLines = 12,
                    )
                    Button(
                        onClick = viewModel::parseAiReturnPlan,
                        enabled = !uiState.isParsing && uiState.aiReturnText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (uiState.isParsing) {
                                    R.string.ai_syncing_plan
                                } else {
                                    R.string.ai_sync_return_button
                                },
                            ),
                        )
                    }
                    uiState.aiReturnError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            item(key = "ai-paste") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.ai_fallback_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = uiState.pastedText,
                        onValueChange = viewModel::updatePastedText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        placeholder = { Text(stringResource(R.string.ai_paste_hint)) },
                        minLines = 6,
                        maxLines = 12,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = viewModel::parsePastedPlan,
                            enabled = !uiState.isParsing && uiState.pastedText.isNotBlank(),
                        ) {
                            Text(stringResource(R.string.ai_parse_preview))
                        }
                    }
                    uiState.parseError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            uiState.applyMessage?.let { message ->
                item(key = "ai-apply-success") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = message,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            val preview = uiState.preview
            if (preview != null) {
                item(key = "ai-preview-header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.ai_preview_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(
                                R.string.ai_preview_summary,
                                preview.addedCount,
                                preview.modifiedCount,
                                preview.removedCount,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.mode == AiPlanApplyMode.APPEND,
                                onClick = { viewModel.setMode(AiPlanApplyMode.APPEND) },
                                label = { Text(stringResource(R.string.ai_mode_append)) },
                            )
                            FilterChip(
                                selected = uiState.mode == AiPlanApplyMode.OVERWRITE_PERIOD,
                                onClick = { viewModel.setMode(AiPlanApplyMode.OVERWRITE_PERIOD) },
                                label = { Text(stringResource(R.string.ai_mode_overwrite)) },
                            )
                        }
                        Text(
                            text = stringResource(
                                if (uiState.mode == AiPlanApplyMode.APPEND) {
                                    R.string.ai_append_hint
                                } else {
                                    R.string.ai_overwrite_warning
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                itemsIndexed(
                    items = preview.changes,
                    key = { index, change -> "${change.kind}-${change.date}-${change.exerciseName}-$index" },
                ) { _, change ->
                    AiPlanChangeRow(change)
                }
                item(key = "ai-apply-button") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = viewModel::applyPastedPlan,
                            enabled = !uiState.isApplying && !uiState.isParsing && preview.changes.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                        ) {
                            if (uiState.isApplying) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.ai_applying),
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            } else {
                                Text(stringResource(R.string.ai_apply_plan))
                            }
                        }
                        uiState.applyError?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    dateTarget?.let { target ->
        val initial = if (target == AiDateTarget.START) uiState.startDate else uiState.endDate
        AiDatePickerDialog(
            initialDate = initial,
            title = stringResource(
                if (target == AiDateTarget.START) R.string.ai_date_pick_start else R.string.ai_date_pick_end,
            ),
            onDismiss = { dateTarget = null },
            onConfirm = { date ->
                if (target == AiDateTarget.START) viewModel.setStartDate(date) else viewModel.setEndDate(date)
            },
        )
    }
}

@Composable
internal fun AiDateRangeCard(
    startDate: LocalDate,
    endDate: LocalDate,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onApply: (() -> Unit)? = null,
    error: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.ai_date_range_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPickStart,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.ai_start_date),
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(startDate.toString(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedButton(
                    onClick = onPickEnd,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.ai_end_date),
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(endDate.toString(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (onApply != null) {
                Text(
                    text = stringResource(R.string.ai_date_range_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                error?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = onApply,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.ai_date_range_apply))
                }
            }
        }
    }
}

@Composable
private fun AiReportCard(
    text: String,
    isLoading: Boolean,
    error: String?,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.ai_report_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(
                    onClick = onCopy,
                    enabled = text.isNotBlank() && !isLoading,
                ) {
                    Text(stringResource(R.string.ai_copy_report))
                }
            }
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.ai_report_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (error != null) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                SelectionContainer {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AiPlanChangeRow(change: AiPlanChange) {
    val label = when (change.kind) {
        AiPlanChangeKind.ADD -> stringResource(R.string.ai_change_add)
        AiPlanChangeKind.MODIFY -> stringResource(R.string.ai_change_modify)
        AiPlanChangeKind.REMOVE -> stringResource(R.string.ai_change_remove)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "$label · ${change.date} · ${change.exerciseName}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            change.before?.let {
                Text(
                    text = "原计划：$it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            change.after?.let {
                Text(
                    text = "调整后：$it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
