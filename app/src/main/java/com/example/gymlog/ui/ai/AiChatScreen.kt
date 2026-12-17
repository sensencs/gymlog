package com.example.gymlog.ui.ai

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.domain.model.AiChatRole
import com.example.gymlog.domain.model.ChatUiMessage

private enum class ChatDateTarget { START, END }

@Composable
fun AiChatScreen(
    onBack: () -> Unit,
    onOpenLegacyTools: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiChatViewModel = viewModel(key = "ai-chat"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var dateTarget by remember { mutableStateOf<ChatDateTarget?>(null) }
    val analyzeSuggestion = stringResource(R.string.ai_chat_suggestion_analyze)
    val adjustSuggestion = stringResource(R.string.ai_chat_suggestion_adjust)
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(uiState.messages.size, uiState.isSending) {
        if (listState.layoutInfo.totalItemsCount > 0) {
            listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Text(
                text = stringResource(R.string.ai_chat_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onOpenLegacyTools) {
                Text(stringResource(R.string.ai_legacy_tools_entry))
            }
        }
        HorizontalDivider()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "chat-date") {
                AiDateRangeCard(
                    startDate = uiState.draftStartDate,
                    endDate = uiState.draftEndDate,
                    onPickStart = { dateTarget = ChatDateTarget.START },
                    onPickEnd = { dateTarget = ChatDateTarget.END },
                    onApply = viewModel::applyDateRange,
                    error = uiState.dateRangeError,
                )
            }
            item(key = "chat-context") {
                AiContextCard(
                    uiState = uiState,
                    onReload = viewModel::loadContext,
                )
            }
            if (uiState.messages.isEmpty()) {
                item(key = "chat-empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.ai_chat_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateInputText(analyzeSuggestion)
                                    },
                                ) {
                                    Text(stringResource(R.string.ai_chat_suggestion_analyze))
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateInputText(adjustSuggestion)
                                    },
                                ) {
                                    Text(stringResource(R.string.ai_chat_suggestion_adjust))
                                }
                            }
                        }
                    }
                }
            }
            itemsIndexed(
                items = uiState.messages,
                key = { _, message -> message.id },
            ) { _, message ->
                ChatMessageBubble(
                    message = message,
                    onSync = { viewModel.openSyncPreview(message.id) },
                )
            }
            if (uiState.isSending) {
                item(key = "chat-sending") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = stringResource(R.string.ai_chat_thinking),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                TextButton(onClick = viewModel::cancelRequest) {
                                    Text(stringResource(R.string.ai_chat_cancel_request))
                                }
                            }
                        }
                    }
                }
            }
            uiState.applyMessage?.let { message ->
                item(key = "chat-apply-message") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = message,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
        uiState.chatError?.let { message ->
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = uiState.inputText,
                onValueChange = viewModel::updateInputText,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                placeholder = { Text(stringResource(R.string.ai_chat_input_placeholder)) },
                maxLines = 4,
            )
            if (uiState.isSending) {
                OutlinedButton(onClick = viewModel::cancelRequest) {
                    Text(stringResource(R.string.ai_chat_cancel_request))
                }
            } else {
                Button(
                    onClick = viewModel::sendMessage,
                    enabled = uiState.inputText.isNotBlank(),
                ) {
                    Text(stringResource(R.string.ai_chat_send))
                }
            }
        }
    }

    dateTarget?.let { target ->
        val initial = if (target == ChatDateTarget.START) uiState.draftStartDate else uiState.draftEndDate
        AiDatePickerDialog(
            initialDate = initial,
            title = stringResource(
                if (target == ChatDateTarget.START) R.string.ai_date_pick_start else R.string.ai_date_pick_end,
            ),
            onDismiss = { dateTarget = null },
            onConfirm = { date ->
                if (target == ChatDateTarget.START) {
                    viewModel.setDraftStartDate(date)
                } else {
                    viewModel.setDraftEndDate(date)
                }
            },
        )
    }

    if (uiState.previewMessageId != null) {
        AiPlanPreviewDialog(
            preview = uiState.preview,
            isLoading = uiState.previewLoading,
            error = uiState.previewError,
            mode = uiState.previewMode,
            isApplying = uiState.isApplying,
            applyError = uiState.applyError,
            onModeChange = viewModel::setPreviewMode,
            onConfirm = viewModel::confirmSyncPreview,
            onDismiss = viewModel::dismissPlanPreview,
        )
    }
}

@Composable
private fun AiContextCard(
    uiState: AiChatUiState,
    onReload: () -> Unit,
) {
    var showContext by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_chat_context_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(
                            R.string.ai_chat_applied_range,
                            uiState.startDate.toString(),
                            uiState.endDate.toString(),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(
                    onClick = onReload,
                    enabled = !uiState.isContextLoading,
                ) {
                    Text(stringResource(R.string.ai_chat_reload_context))
                }
            }
            when {
                uiState.isContextLoading -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(R.string.ai_chat_context_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                uiState.contextError != null -> {
                    Text(
                        text = stringResource(R.string.ai_chat_context_failed, uiState.contextError),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                uiState.contextText.isNotBlank() -> {
                    Text(
                        text = stringResource(R.string.ai_chat_context_loaded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { showContext = !showContext }) {
                        Text(
                            stringResource(
                                if (showContext) R.string.ai_chat_hide_context else R.string.ai_chat_view_context,
                            ),
                        )
                    }
                    if (showContext) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = uiState.contextText,
                                    modifier = Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatUiMessage,
    onSync: () -> Unit,
) {
    val isUser = message.role == AiChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = if (isUser) {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
            } else {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)
            },
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.widthIn(max = 330.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (!isUser && message.planSyncAvailable) {
                    Spacer(Modifier.size(6.dp))
                    FilledTonalButton(onClick = onSync) {
                        Text(stringResource(R.string.ai_chat_sync_to_calendar))
                    }
                }
                if (!isUser && message.planParseWarning) {
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = stringResource(R.string.ai_chat_plan_parse_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
