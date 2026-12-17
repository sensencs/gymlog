package com.example.gymlog.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.plan.AiPlanApplyMode
import com.example.gymlog.data.plan.AiPlanPreview
import com.example.gymlog.data.plan.AiPlanResponseExtractor
import com.example.gymlog.domain.model.AiChatMessage
import com.example.gymlog.domain.model.AiChatRole
import com.example.gymlog.domain.model.AiAnalysisDateRange
import com.example.gymlog.domain.model.ChatUiMessage
import com.example.gymlog.domain.usecase.AiConfigValidator
import com.example.gymlog.domain.usecase.AiDateRangeValidator
import com.example.gymlog.domain.usecase.ApplyAiPlanUseCase
import com.example.gymlog.domain.usecase.BuildAiAnalysisReportUseCase
import com.example.gymlog.domain.usecase.BuildAiSendPromptUseCase
import com.example.gymlog.domain.usecase.ExtractAiPlanResponseUseCase
import com.example.gymlog.domain.usecase.ResolveAiAnalysisRangeUseCase
import com.example.gymlog.domain.usecase.SendAiChatUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiChatUiState(
    val startDate: LocalDate = LocalDate.now().minusWeeks(8),
    val endDate: LocalDate = LocalDate.now(),
    val draftStartDate: LocalDate = startDate,
    val draftEndDate: LocalDate = endDate,
    val dateRangeError: String? = null,
    val isContextLoading: Boolean = true,
    val contextText: String = "",
    val contextError: String? = null,
    val messages: List<ChatUiMessage> = emptyList(),
    val inputText: String = "",
    val isSending: Boolean = false,
    val chatError: String? = null,
    val previewMessageId: Long? = null,
    val preview: AiPlanPreview? = null,
    val previewLoading: Boolean = false,
    val previewError: String? = null,
    val previewMode: AiPlanApplyMode = AiPlanApplyMode.APPEND,
    val isApplying: Boolean = false,
    val applyError: String? = null,
    val applyMessage: String? = null,
)

class AiChatViewModel(application: Application) : AndroidViewModel(application) {
    private val trainingPlanRepository = GymLogRepositories.trainingPlan(application)
    private val aiConfigRepository = GymLogRepositories.aiConfig(application)
    private val reportUseCase = BuildAiAnalysisReportUseCase(
        workoutRepository = GymLogRepositories.workout(application),
        trainingPlanRepository = trainingPlanRepository,
        exerciseRepository = GymLogRepositories.exercise(application),
        userProfileRepository = GymLogRepositories.userProfile(application),
    )
    private val resolveRangeUseCase = ResolveAiAnalysisRangeUseCase(trainingPlanRepository)
    private val buildPromptUseCase = BuildAiSendPromptUseCase()
    private val sendChatUseCase = SendAiChatUseCase(GymLogRepositories.aiChat())
    private val extractAiResponseUseCase = ExtractAiPlanResponseUseCase(trainingPlanRepository)
    private val applyUseCase = ApplyAiPlanUseCase(trainingPlanRepository)
    private val _state = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _state.asStateFlow()
    private var initialized = false
    private var nextMessageId = 1L
    private var contextJob: Job? = null
    private var sendJob: Job? = null
    private var previewJob: Job? = null

    /** 首次进入才初始化；不发起任何 AI 请求，只本地整理系统上下文。 */
    fun load() {
        if (initialized) return
        initialized = true
        _state.value = _state.value.copy(
            isContextLoading = true,
            contextError = null,
            dateRangeError = null,
            messages = emptyList(),
            inputText = "",
            isSending = false,
            chatError = null,
            previewMessageId = null,
            preview = null,
            previewLoading = false,
            previewError = null,
            applyError = null,
            applyMessage = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val range = runCatching { resolveRangeUseCase() }.getOrElse {
                val today = LocalDate.now()
                AiAnalysisDateRange(today.minusWeeks(8), today)
            }
            _state.value = _state.value.copy(
                startDate = range.startDate,
                endDate = range.endDate,
                draftStartDate = range.startDate,
                draftEndDate = range.endDate,
                dateRangeError = null,
            )
            loadContextInternal()
        }
    }

    /** DatePicker 返回后只更新待应用的草稿范围，不立即刷新上下文，也不发 AI 请求。 */
    fun setDraftStartDate(date: LocalDate) {
        val current = _state.value
        if (date == current.draftStartDate) return
        _state.value = current.copy(
            draftStartDate = date,
            dateRangeError = AiDateRangeValidator.validate(date, current.draftEndDate),
        )
    }

    fun setDraftEndDate(date: LocalDate) {
        val current = _state.value
        if (date == current.draftEndDate) return
        _state.value = current.copy(
            draftEndDate = date,
            dateRangeError = AiDateRangeValidator.validate(current.draftStartDate, date),
        )
    }

    /** 用户点击“应用日期范围”：校验后更新已应用范围并重新生成系统上下文（纯本地）。 */
    fun applyDateRange() {
        val current = _state.value
        val start = current.draftStartDate
        val end = current.draftEndDate
        val error = AiDateRangeValidator.validate(start, end)
        if (error != null) {
            _state.value = current.copy(dateRangeError = error)
            return
        }
        _state.value = current.copy(
            startDate = start,
            endDate = end,
            dateRangeError = null,
            previewMessageId = null,
            preview = null,
            previewError = null,
            applyError = null,
            applyMessage = null,
        )
        loadContextInternal()
    }

    /** 用户点击“载入训练数据”：只本地重新生成系统上下文，不发起 AI 请求。 */
    fun loadContext() {
        loadContextInternal()
    }

    private fun loadContextInternal() {
        val snapshot = _state.value
        contextJob?.cancel()
        _state.value = snapshot.copy(isContextLoading = true, contextError = null)
        contextJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val report = reportUseCase(snapshot.startDate, snapshot.endDate)
                val prompt = buildPromptUseCase(report)
                _state.value = _state.value.copy(
                    isContextLoading = false,
                    contextText = prompt,
                    contextError = null,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isContextLoading = false,
                    contextText = "",
                    contextError = error.message ?: "载入训练数据失败",
                )
            }
        }
    }

    fun updateInputText(value: String) {
        _state.value = _state.value.copy(inputText = value, chatError = null)
    }

    /** 只有用户点击发送/键盘发送才调用，且只有这里会发起一次网络请求。 */
    fun sendMessage() {
        val current = _state.value
        val text = current.inputText.trim()
        if (text.isEmpty() || current.isSending) return
        if (current.isContextLoading) {
            _state.value = current.copy(chatError = "训练数据上下文正在载入，请稍候")
            return
        }
        if (current.contextText.isBlank()) {
            _state.value = current.copy(chatError = current.contextError ?: "请先点击「载入训练数据」")
            return
        }
        val history = current.messages.map { AiChatMessage(it.role, it.content) }
        val systemContext = current.contextText
        val startDate = current.startDate
        val endDate = current.endDate
        _state.value = current.copy(isSending = true, chatError = null, applyMessage = null, applyError = null)
        sendJob?.cancel()
        sendJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val rawConfig = aiConfigRepository.getConfig()
                val validation = AiConfigValidator.validate(
                    rawConfig.baseUrl,
                    rawConfig.apiKey,
                    rawConfig.model,
                )
                val config = validation.config
                if (!validation.isValid || config == null) {
                    _state.value = _state.value.copy(
                        isSending = false,
                        chatError = "请先在设置中配置 AI 接口：${validation.firstError ?: "Base URL / API Key / 模型"}",
                    )
                    return@launch
                }
                val userMessage = ChatUiMessage(
                    id = nextMessageId++,
                    role = AiChatRole.USER,
                    content = text,
                )
                _state.value = _state.value.copy(
                    messages = _state.value.messages + userMessage,
                    inputText = "",
                )
                val reply = sendChatUseCase(
                    systemContext = systemContext,
                    history = history,
                    userMessage = text,
                    config = config,
                )
                val drafts = runCatching {
                    AiPlanResponseExtractor.extract(reply, startDate, endDate)
                }.getOrNull().orEmpty()
                val assistantMessage = ChatUiMessage(
                    id = nextMessageId++,
                    role = AiChatRole.ASSISTANT,
                    content = reply,
                    planSyncAvailable = drafts.isNotEmpty(),
                    planParseWarning = drafts.isEmpty() && looksLikePlanAdjustment(reply),
                )
                _state.value = _state.value.copy(
                    isSending = false,
                    messages = _state.value.messages + assistantMessage,
                    chatError = null,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isSending = false,
                    chatError = error.message ?: "AI 请求失败，请稍后重试",
                )
            }
        }
    }

    fun cancelRequest() {
        if (sendJob?.isActive != true && !_state.value.isSending) return
        sendJob?.cancel()
        sendJob = null
        _state.value = _state.value.copy(isSending = false, chatError = "已取消本次请求")
    }

    fun openSyncPreview(messageId: Long) {
        val message = _state.value.messages.firstOrNull {
            it.id == messageId && it.role == AiChatRole.ASSISTANT
        } ?: return
        loadPreviewFor(message)
    }

    private fun loadPreviewFor(message: ChatUiMessage) {
        val snapshot = _state.value
        previewJob?.cancel()
        _state.value = snapshot.copy(
            previewMessageId = message.id,
            preview = null,
            previewLoading = true,
            previewError = null,
            applyError = null,
            applyMessage = null,
        )
        val start = snapshot.startDate
        val end = snapshot.endDate
        val mode = snapshot.previewMode
        previewJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val preview = extractAiResponseUseCase(message.content, start, end, mode)
                _state.value = _state.value.copy(
                    preview = preview,
                    previewLoading = false,
                    previewError = null,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    preview = null,
                    previewLoading = false,
                    previewError = error.message
                        ?: "AI 回复中的计划数据无法解析，请让 AI 重新输出或使用兜底入口",
                )
            }
        }
    }

    fun setPreviewMode(mode: AiPlanApplyMode) {
        val current = _state.value
        if (current.previewMode == mode) return
        _state.value = current.copy(previewMode = mode)
        val messageId = current.previewMessageId ?: return
        val message = current.messages.firstOrNull { it.id == messageId } ?: return
        loadPreviewFor(message)
    }

    fun dismissPlanPreview() {
        previewJob?.cancel()
        _state.value = _state.value.copy(
            previewMessageId = null,
            preview = null,
            previewLoading = false,
            previewError = null,
            applyError = null,
        )
    }

    fun confirmSyncPreview() {
        val current = _state.value
        val preview = current.preview ?: return
        if (current.isApplying) return
        _state.value = current.copy(isApplying = true, applyError = null, applyMessage = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = applyUseCase(
                    current.startDate,
                    current.endDate,
                    preview.entries,
                    current.previewMode,
                )
                _state.value = _state.value.copy(
                    isApplying = false,
                    previewMessageId = null,
                    preview = null,
                    previewLoading = false,
                    previewError = null,
                    applyMessage = "已同步到日历计划：新增 ${result.addedCount} 条，修改 ${result.modifiedCount} 条，删除 ${result.removedCount} 条；实际训练记录未受影响。",
                )
                loadContextInternal()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isApplying = false,
                    applyError = "同步计划失败：${error.message ?: "未知错误"}",
                )
            }
        }
    }
}

private fun looksLikePlanAdjustment(text: String): Boolean {
    if ("计划调整数据" in text) return true
    if ("```" in text) return true
    val hasDate = Regex("\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}").containsMatchIn(text)
    val hasMetric = Regex("(?i)(sets|reps|kg|组|次)").containsMatchIn(text)
    return hasDate && hasMetric
}
