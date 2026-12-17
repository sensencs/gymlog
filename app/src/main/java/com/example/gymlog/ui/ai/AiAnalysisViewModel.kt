package com.example.gymlog.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.plan.AiPlanApplyMode
import com.example.gymlog.data.plan.AiPlanPreview
import com.example.gymlog.domain.model.AiAnalysisDateRange
import com.example.gymlog.domain.usecase.ApplyAiPlanUseCase
import com.example.gymlog.domain.usecase.BuildAiAnalysisReportUseCase
import com.example.gymlog.domain.usecase.PreviewAiPlanTextUseCase
import com.example.gymlog.domain.usecase.ResolveAiAnalysisRangeUseCase
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiAnalysisUiState(
    val startDate: LocalDate = LocalDate.now().minusWeeks(8),
    val endDate: LocalDate = LocalDate.now(),
    val reportText: String = "",
    val isReportLoading: Boolean = true,
    val reportError: String? = null,
    val pastedText: String = "",
    val isParsing: Boolean = false,
    val parseError: String? = null,
    val preview: AiPlanPreview? = null,
    val mode: AiPlanApplyMode = AiPlanApplyMode.APPEND,
    val isApplying: Boolean = false,
    val applyMessage: String? = null,
    val applyError: String? = null,
)

class AiAnalysisViewModel(application: Application) : AndroidViewModel(application) {
    private val trainingPlanRepository = GymLogRepositories.trainingPlan(application)
    private val reportUseCase = BuildAiAnalysisReportUseCase(
        workoutRepository = GymLogRepositories.workout(application),
        trainingPlanRepository = trainingPlanRepository,
        exerciseRepository = GymLogRepositories.exercise(application),
        userProfileRepository = GymLogRepositories.userProfile(application),
    )
    private val resolveRangeUseCase = ResolveAiAnalysisRangeUseCase(trainingPlanRepository)
    private val previewUseCase = PreviewAiPlanTextUseCase(trainingPlanRepository)
    private val applyUseCase = ApplyAiPlanUseCase(trainingPlanRepository)
    private val _state = MutableStateFlow(AiAnalysisUiState())
    val uiState: StateFlow<AiAnalysisUiState> = _state.asStateFlow()
    private var reportJob: kotlinx.coroutines.Job? = null
    private var parseJob: kotlinx.coroutines.Job? = null

    /** 每次进入页面时刷新默认范围与报告。 */
    fun load() {
        _state.value = _state.value.copy(
            isReportLoading = true,
            reportError = null,
            pastedText = "",
            preview = null,
            parseError = null,
            applyMessage = null,
            applyError = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val range = runCatching { resolveRangeUseCase() }.getOrElse {
                val today = LocalDate.now()
                AiAnalysisDateRange(today.minusWeeks(8), today)
            }
            _state.value = _state.value.copy(
                startDate = range.startDate,
                endDate = range.endDate,
            )
            refreshReport()
        }
    }

    fun setStartDate(date: LocalDate) {
        val current = _state.value
        if (date == current.startDate) return
        _state.value = current.copy(
            startDate = date,
            endDate = if (date > current.endDate) date else current.endDate,
            preview = null,
            parseError = null,
            applyMessage = null,
            applyError = null,
        )
        refreshReport()
    }

    fun setEndDate(date: LocalDate) {
        val current = _state.value
        if (date == current.endDate) return
        _state.value = current.copy(
            endDate = date,
            startDate = if (date < current.startDate) date else current.startDate,
            preview = null,
            parseError = null,
            applyMessage = null,
            applyError = null,
        )
        refreshReport()
    }

    fun updatePastedText(value: String) {
        _state.value = _state.value.copy(
            pastedText = value,
            preview = null,
            parseError = null,
            applyMessage = null,
            applyError = null,
        )
    }

    fun setMode(mode: AiPlanApplyMode) {
        if (_state.value.mode == mode) return
        _state.value = _state.value.copy(mode = mode, applyMessage = null, applyError = null)
        if (_state.value.preview != null) parsePastedPlan()
    }

    fun parsePastedPlan() {
        val current = _state.value
        if (current.pastedText.isBlank()) {
            _state.value = current.copy(parseError = "请先粘贴 AI 建议或调整后的计划", preview = null)
            return
        }
        parseJob?.cancel()
        _state.value = current.copy(isParsing = true, parseError = null, applyError = null, applyMessage = null)
        val text = current.pastedText
        val start = current.startDate
        val end = current.endDate
        val mode = current.mode
        parseJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching { previewUseCase(text, start, end, mode) }
                .onSuccess { preview ->
                    _state.value = _state.value.copy(isParsing = false, preview = preview)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isParsing = false,
                        preview = null,
                        parseError = error.message ?: "解析失败，请检查文本格式",
                    )
                }
        }
    }

    fun applyPastedPlan() {
        val current = _state.value
        val preview = current.preview ?: return
        if (current.isApplying) return
        _state.value = current.copy(isApplying = true, applyError = null, applyMessage = null)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                applyUseCase(current.startDate, current.endDate, preview.entries, current.mode)
            }.onSuccess { result ->
                _state.value = _state.value.copy(
                    isApplying = false,
                    preview = null,
                    pastedText = "",
                    applyMessage = "已同步到日历计划：新增 ${result.addedCount} 条，修改 ${result.modifiedCount} 条，删除 ${result.removedCount} 条；实际训练记录未受影响。",
                )
                refreshReport()
            }.onFailure { error ->
                _state.value = _state.value.copy(
                    isApplying = false,
                    applyError = "同步计划失败：${error.message ?: "未知错误"}",
                )
            }
        }
    }

    fun clearApplyError() {
        _state.value = _state.value.copy(applyError = null)
    }

    private fun refreshReport() {
        val snapshot = _state.value
        reportJob?.cancel()
        _state.value = snapshot.copy(isReportLoading = true, reportError = null)
        reportJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching { reportUseCase(snapshot.startDate, snapshot.endDate) }
                .onSuccess { text ->
                    _state.value = _state.value.copy(isReportLoading = false, reportText = text)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isReportLoading = false,
                        reportError = error.message ?: "生成分析文本失败",
                    )
                }
        }
    }
}
