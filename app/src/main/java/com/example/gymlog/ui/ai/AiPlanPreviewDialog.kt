package com.example.gymlog.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.data.plan.AiPlanApplyMode

/** AI 对话中可解析计划的预览与确认弹窗；只展示 UiState 并发送事件。 */
@Composable
fun AiPlanPreviewDialog(
    preview: com.example.gymlog.data.plan.AiPlanPreview?,
    isLoading: Boolean,
    error: String?,
    mode: AiPlanApplyMode,
    isApplying: Boolean,
    applyError: String?,
    onModeChange: (AiPlanApplyMode) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        title = { Text(stringResource(R.string.ai_plan_preview_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    isLoading -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = stringResource(R.string.ai_plan_preview_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    error != null -> {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    preview != null -> {
                        Text(
                            text = stringResource(
                                R.string.ai_preview_summary,
                                preview.addedCount,
                                preview.modifiedCount,
                                preview.removedCount,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = mode == AiPlanApplyMode.APPEND,
                                onClick = { onModeChange(AiPlanApplyMode.APPEND) },
                                label = { Text(stringResource(R.string.ai_mode_append)) },
                            )
                            FilterChip(
                                selected = mode == AiPlanApplyMode.OVERWRITE_PERIOD,
                                onClick = { onModeChange(AiPlanApplyMode.OVERWRITE_PERIOD) },
                                label = { Text(stringResource(R.string.ai_mode_overwrite)) },
                            )
                        }
                        Text(
                            text = stringResource(
                                if (mode == AiPlanApplyMode.APPEND) {
                                    R.string.ai_append_hint
                                } else {
                                    R.string.ai_overwrite_warning
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (preview.changes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.ai_preview_no_changes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            preview.changes.forEach { change -> AiPlanChangeRow(change) }
                        }
                        applyError?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = preview != null && preview.changes.isNotEmpty() && !isApplying && !isLoading,
            ) {
                Text(
                    stringResource(
                        if (isApplying) R.string.ai_applying else R.string.ai_apply_plan,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isApplying) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
