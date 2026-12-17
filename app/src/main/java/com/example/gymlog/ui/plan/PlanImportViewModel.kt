package com.example.gymlog.ui.plan

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.plan.PlanEntryDraft
import com.example.gymlog.data.plan.PlanFileReader
import com.example.gymlog.data.plan.PlanImportMode
import com.example.gymlog.data.plan.PlanScheduler
import com.example.gymlog.data.plan.PlanTemplate
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.data.plan.PlanWorkbookParser
import com.example.gymlog.data.plan.ScheduledPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PlanImportSuccess(
    val planName: String,
    val dayCount: Int,
    val entryCount: Int,
    val targetSetCount: Int,
    val skippedDayCount: Int,
)

data class PlanImportUiState(
    val isParsing: Boolean = false,
    val isImporting: Boolean = false,
    val error: String? = null,
    val fileName: String? = null,
    val template: PlanTemplate? = null,
    val scheduled: ScheduledPlan? = null,
    val startDateText: String = LocalDate.now().toString(),
    val startDateValid: Boolean = true,
    val existingRecordDates: Set<Long> = emptySet(),
    val skipDates: Set<Long> = emptySet(),
    val mode: PlanImportMode = PlanImportMode.APPEND,
    val success: PlanImportSuccess? = null,
)

class PlanImportViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TrainingPlanRepository(GymLogDatabase.getInstance(application))
    private val _state = MutableStateFlow(PlanImportUiState())
    val state: StateFlow<PlanImportUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun reset() {
        loadJob?.cancel()
        loadJob = null
        _state.value = PlanImportUiState()
    }

    fun loadFile(uri: Uri) {
        loadJob?.cancel()
        _state.value = PlanImportUiState(isParsing = true)
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val workbook = PlanFileReader.read(getApplication(), uri)
                val template = PlanWorkbookParser.parse(workbook)
                val recordDates = repository.getRecordDates()
                val start = LocalDate.now()
                val scheduled = PlanScheduler.schedule(template, start)
                val skip = scheduled.dates
                    .filter { it.toEpochDay() in recordDates }
                    .map { it.toEpochDay() }
                    .toSet()
                _state.value = PlanImportUiState(
                    fileName = workbook.fileName,
                    template = template,
                    scheduled = scheduled,
                    startDateText = start.toString(),
                    existingRecordDates = recordDates,
                    skipDates = skip,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.value = PlanImportUiState(error = friendlyMessage(error))
            }
        }
    }

    fun updateStartDateText(text: String) {
        val current = _state.value
        val template = current.template ?: run {
            _state.value = current.copy(startDateText = text)
            return
        }
        val parsed = PlanTextParsing.parseDate(text)
        if (parsed == null) {
            _state.value = current.copy(startDateText = text, startDateValid = false, error = null)
            return
        }
        val scheduled = PlanScheduler.schedule(template, parsed)
        val skip = scheduled.dates
            .filter { it.toEpochDay() in current.existingRecordDates }
            .map { it.toEpochDay() }
            .toSet()
        _state.value = current.copy(
            startDateText = text,
            startDateValid = true,
            scheduled = scheduled,
            skipDates = skip,
            error = null,
        )
    }

    fun toggleSkipDate(epochDay: Long) {
        val current = _state.value
        val skip = current.skipDates.toMutableSet()
        if (!skip.add(epochDay)) skip.remove(epochDay)
        _state.value = current.copy(skipDates = skip, error = null)
    }

    fun toggleWeekdaySkip(weekday: Int) {
        val current = _state.value
        val dates = current.scheduled?.dates.orEmpty()
            .filter { it.dayOfWeek.value == weekday }
            .map { it.toEpochDay() }
        if (dates.isEmpty()) return
        val skip = current.skipDates.toMutableSet()
        if (dates.all { it in skip }) skip.removeAll(dates.toSet()) else skip.addAll(dates)
        _state.value = current.copy(skipDates = skip, error = null)
    }

    fun setMode(mode: PlanImportMode) {
        _state.value = _state.value.copy(mode = mode, error = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun confirmImport() {
        val current = _state.value
        val template = current.template ?: return
        val scheduled = current.scheduled ?: return
        if (current.isImporting) return
        val startDate = PlanTextParsing.parseDate(current.startDateText)
        if (startDate == null) {
            _state.value = current.copy(error = "开始日期格式无效，请使用 yyyy-MM-dd")
            return
        }
        val keptEntries: List<PlanEntryDraft> = scheduled.entries.filter { entry ->
            val date = entry.date ?: return@filter false
            date.toEpochDay() !in current.skipDates
        }
        val keptDays = scheduled.days.filter { day ->
            val date = day.date ?: return@filter false
            date.toEpochDay() !in current.skipDates
        }
        if (keptEntries.isEmpty()) {
            _state.value = current.copy(error = "所有计划日期都被跳过了，请至少保留一天或调整开始日期")
            return
        }
        val filtered = ScheduledPlan(
            entries = keptEntries,
            days = keptDays,
            dates = keptDays.mapNotNull { it.date },
        )
        _state.value = current.copy(isImporting = true, error = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val summary = repository.importPlan(
                    planName = template.planName,
                    fileName = current.fileName ?: template.sourceFileName,
                    startDate = startDate,
                    totalWeeks = keptEntries.mapNotNull { it.weekNumber }.maxOrNull(),
                    notes = template.rulesText,
                    scheduled = filtered,
                    mode = current.mode,
                )
                _state.value = _state.value.copy(
                    isImporting = false,
                    success = PlanImportSuccess(
                        planName = summary.planName,
                        dayCount = summary.dayCount,
                        entryCount = summary.entryCount,
                        targetSetCount = summary.targetSetCount,
                        skippedDayCount = scheduled.dates.size - keptDays.size,
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.value = _state.value.copy(
                    isImporting = false,
                    error = "导入失败：${error.message ?: error.javaClass.simpleName}",
                )
            }
        }
    }

    private fun friendlyMessage(error: Throwable): String = when (error) {
        is IllegalArgumentException -> error.message ?: "无法解析所选训练计划文件"
        is java.io.IOException -> "读取文件失败：${error.message ?: "请确认文件仍可访问"}"
        else -> "解析训练计划失败：${error.message ?: error.javaClass.simpleName}"
    }
}
