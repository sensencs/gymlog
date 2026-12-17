package com.example.gymlog.ui.settings

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.HistoryBackupRepository
import com.example.gymlog.data.HistoryCsvParser
import com.example.gymlog.data.HistoryImportMode
import com.example.gymlog.data.HistoryImportSummary
import com.example.gymlog.data.ParsedHistoryCsv
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.plan.CsvWorkbookReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class HistoryImportUiState(
    val isLoading: Boolean = false,
    val isImporting: Boolean = false,
    val error: String? = null,
    val fileName: String? = null,
    val preview: ParsedHistoryCsv? = null,
    val existingCount: Int = 0,
    val mode: HistoryImportMode = HistoryImportMode.APPEND,
    val success: HistoryImportSummary? = null,
)

class HistoryImportViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = HistoryBackupRepository(GymLogDatabase.getInstance(application))
    private val _state = MutableStateFlow(HistoryImportUiState())
    val state: StateFlow<HistoryImportUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun reset() {
        loadJob?.cancel()
        loadJob = null
        _state.value = HistoryImportUiState()
    }

    fun loadFile(uri: Uri) {
        loadJob?.cancel()
        _state.value = HistoryImportUiState(isLoading = true)
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val temp = File.createTempFile("gymlog-history-", ".import", appContext.cacheDir)
            try {
                val name = resolveDisplayName(uri) ?: "history_backup.csv"
                if (!name.lowercase().endsWith(".csv")) {
                    error("请选择 .csv 格式的历史训练记录备份文件")
                }
                val input = appContext.contentResolver.openInputStream(uri)
                    ?: error("无法打开所选文件，请重新选择")
                input.use { source ->
                    temp.outputStream().use { target -> source.copyTo(target) }
                }
                if (temp.length() == 0L) error("所选文件为空")
                val sheet = CsvWorkbookReader.read(temp, name)
                val parsed = HistoryCsvParser.parseRows(sheet.rows, name)
                val existing = repository.recordCount()
                _state.value = HistoryImportUiState(
                    fileName = name,
                    preview = parsed,
                    existingCount = existing,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.value = HistoryImportUiState(error = friendlyMessage(error))
            } finally {
                temp.delete()
            }
        }
    }

    fun setMode(mode: HistoryImportMode) {
        _state.value = _state.value.copy(mode = mode, error = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun confirmImport() {
        val current = _state.value
        val preview = current.preview ?: return
        if (current.isImporting) return
        _state.value = current.copy(isImporting = true, error = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val summary = repository.importCsv(preview.records, current.mode)
                _state.value = _state.value.copy(isImporting = false, success = summary)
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

    private fun resolveDisplayName(uri: Uri): String? {
        val fromProvider = runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val raw = fromProvider?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment
        return raw?.let { Uri.decode(it).substringAfterLast('/') }?.takeIf { it.isNotBlank() }
    }

    private fun friendlyMessage(error: Throwable): String = when (error) {
        is IllegalArgumentException -> error.message ?: "CSV 文件格式不正确"
        is java.io.IOException -> "读取文件失败：${error.message ?: "请确认文件仍可访问"}"
        else -> "解析 CSV 失败：${error.message ?: error.javaClass.simpleName}"
    }
}
