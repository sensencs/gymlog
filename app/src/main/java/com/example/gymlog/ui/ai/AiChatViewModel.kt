package com.example.gymlog.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.AchievementEventType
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
import com.example.gymlog.domain.usecase.BuildAiChatContextUseCase
import com.example.gymlog.domain.usecase.BuildAiAnalysisReportUseCase
import com.example.gymlog.domain.usecase.BuildAiSendPromptUseCase
import com.example.gymlog.domain.usecase.ExtractAiPlanResponseUseCase
import com.example.gymlog.domain.usecase.GetDietMacroSummaryUseCase
import com.example.gymlog.domain.usecase.ObserveAerobicStatsUseCase
import com.example.gymlog.domain.usecase.ObserveDietNutritionTrendUseCase
import com.example.gymlog.domain.usecase.ObserveLatestWeightUseCase
import com.example.gymlog.domain.usecase.ObserveWeightCurveUseCase
import com.example.gymlog.domain.usecase.ResolveAiAnalysisRangeUseCase
import com.example.gymlog.domain.usecase.SendAiChatUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiChatUiState(
    val startDate: LocalDate = LocalDate.now().minusWeeks(8),
    val endDate: LocalDate = LocalDate.now(),
    val dateRangeError: String? = null,
    val messages: List<ChatUiMessage> = emptyList(),
    val inputText: String = "",
    val isSending: Boolean = false,
    val chatError: String? = null,
    val previewMessageId: Long? = null,
    val preview: AiPlanPreview? = null,
    val previewLoading: Boolean = false,
    val previewError: String? = null,
    val previewMode: AiPlanApplyMode = AiPlanApplyMode.APPEND,
    val previewStartDate: LocalDate? = null,
    val previewEndDate: LocalDate? = null,
    val isApplying: Boolean = false,
    val applyError: String? = null,
    val applyMessage: String? = null,
)

class AiChatViewModel(application: Application) : AndroidViewModel(application) {
    private val trainingPlanRepository = GymLogRepositories.trainingPlan(application)
    private val aiConfigRepository = GymLogRepositories.aiConfig(application)
    private val dietRepository = GymLogRepositories.diet(application)
    private val weightRepository = GymLogRepositories.weight(application)
    private val aerobicRepository = GymLogRepositories.aerobic(application)
    private val reportUseCase = BuildAiAnalysisReportUseCase(
        workoutRepository = GymLogRepositories.workout(application),
        trainingPlanRepository = trainingPlanRepository,
        exerciseRepository = GymLogRepositories.exercise(application),
        userProfileRepository = GymLogRepositories.userProfile(application),
    )
    private val resolveRangeUseCase = ResolveAiAnalysisRangeUseCase(trainingPlanRepository)
    private val buildPromptUseCase = BuildAiSendPromptUseCase()
    private val buildChatContextUseCase = BuildAiChatContextUseCase(
        trainingReport = reportUseCase,
        getDietMacroSummary = GetDietMacroSummaryUseCase(dietRepository),
        observeDietTrend = ObserveDietNutritionTrendUseCase(dietRepository),
        observeWeightCurve = ObserveWeightCurveUseCase(weightRepository),
        observeLatestWeight = ObserveLatestWeightUseCase(weightRepository),
        observeAerobicStats = ObserveAerobicStatsUseCase(aerobicRepository),
        buildPrompt = buildPromptUseCase,
    )
    private val sendChatUseCase = SendAiChatUseCase(GymLogRepositories.aiChat())
    private val extractAiResponseUseCase = ExtractAiPlanResponseUseCase(trainingPlanRepository)
    private val applyUseCase = ApplyAiPlanUseCase(trainingPlanRepository)
    private val achievementEvents = GymLogRepositories.achievementEvents(application)
    private val _state = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _state.asStateFlow()
    private var initialized = false
    private var nextMessageId = 1L
    private var sendJob: Job? = null
    private var previewJob: Job? = null

    /** 首次进入只解析默认日期范围；不预读数据、不发起任何 AI 请求。 */
    fun load() {
        if (initialized) return
        initialized = true
        _state.value = _state.value.copy(
            dateRangeError = null,
            messages = emptyList(),
            inputText = "",
            isSending = false,
            chatError = null,
            previewMessageId = null,
            preview = null,
            previewLoading = false,
            previewError = null,
            previewStartDate = null,
            previewEndDate = null,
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
                dateRangeError = null,
            )
        }
    }

    /** 日期选择即生效；不预读数据、不发请求，发送时按当前范围内部读取。 */
    fun setStartDate(date: LocalDate) {
        val current = _state.value
        if (date == current.startDate) return
        _state.value = current.copy(
            startDate = date,
            dateRangeError = AiDateRangeValidator.validate(date, current.endDate),
            chatError = null,
        )
    }

    fun setEndDate(date: LocalDate) {
        val current = _state.value
        if (date == current.endDate) return
        _state.value = current.copy(
            endDate = date,
            dateRangeError = AiDateRangeValidator.validate(current.startDate, date),
            chatError = null,
        )
    }

    fun updateInputText(value: String) {
        _state.value = _state.value.copy(inputText = value, chatError = null)
    }

    /**
     * 只有用户点击发送/键盘发送才调用：
     * 先按当前所选日期范围内部读取训练/饮食/体重/有氧数据并构建上下文，再发起一次网络请求。
     */
    fun sendMessage() {
        val current = _state.value
        val text = current.inputText.trim()
        if (text.isEmpty() || current.isSending) return
        val rangeError = AiDateRangeValidator.validate(current.startDate, current.endDate)
        if (rangeError != null) {
            _state.value = current.copy(dateRangeError = rangeError, chatError = rangeError)
            return
        }
        val history = current.messages.map { AiChatMessage(it.role, it.content) }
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
                val systemContext = try {
                    buildChatContextUseCase(startDate, endDate)
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Exception) {
                    _state.value = _state.value.copy(
                        isSending = false,
                        chatError = "读取所选日期数据失败：${error.message ?: "未知错误"}",
                    )
                    return@launch
                }
                val userMessage = ChatUiMessage(
                    id = nextMessageId++,
                    role = AiChatRole.USER,
                    content = text,
                    rangeStart = startDate,
                    rangeEnd = endDate,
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
                    rangeStart = startDate,
                    rangeEnd = endDate,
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
        loadPreviewFor(
            message = message,
            start = message.rangeStart ?: _state.value.startDate,
            end = message.rangeEnd ?: _state.value.endDate,
        )
    }

    private fun loadPreviewFor(message: ChatUiMessage, start: LocalDate, end: LocalDate) {
        val snapshot = _state.value
        previewJob?.cancel()
        _state.value = snapshot.copy(
            previewMessageId = message.id,
            preview = null,
            previewLoading = true,
            previewError = null,
            previewStartDate = start,
            previewEndDate = end,
            applyError = null,
            applyMessage = null,
        )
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
                        ?: "AI 回复中的计划数据无法解析，请让 AI 按 CSV 格式重新输出",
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
        loadPreviewFor(
            message = message,
            start = current.previewStartDate ?: message.rangeStart ?: current.startDate,
            end = current.previewEndDate ?: message.rangeEnd ?: current.endDate,
        )
    }

    fun dismissPlanPreview() {
        previewJob?.cancel()
        _state.value = _state.value.copy(
            previewMessageId = null,
            preview = null,
            previewLoading = false,
            previewError = null,
            previewStartDate = null,
            previewEndDate = null,
            applyError = null,
        )
    }

    fun confirmSyncPreview() {
        val current = _state.value
        val preview = current.preview ?: return
        if (current.isApplying) return
        val applyStart = current.previewStartDate ?: current.startDate
        val applyEnd = current.previewEndDate ?: current.endDate
        _state.value = current.copy(isApplying = true, applyError = null, applyMessage = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = applyUseCase(
                    applyStart,
                    applyEnd,
                    preview.entries,
                    current.previewMode,
                )
                runCatching { achievementEvents.increment(AchievementEventType.AI_PLAN_SYNC) }
                _state.value = _state.value.copy(
                    isApplying = false,
                    previewMessageId = null,
                    preview = null,
                    previewLoading = false,
                    previewError = null,
                    previewStartDate = null,
                    previewEndDate = null,
                    applyMessage = "已同步到日历计划：新增 ${result.addedCount} 条，修改 ${result.modifiedCount} 条，删除 ${result.removedCount} 条；实际训练记录未受影响。",
                )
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
