package com.example.gymlog.ui.settings

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.CsvExporter
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.AchievementEventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = GymLogRepositories.workout(application)
    private val achievementEvents = GymLogRepositories.achievementEvents(application)

    /** 读取全部记录生成 CSV，并直接写入系统剪贴板。 */
    fun copyCsvToClipboard(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val csv = CsvExporter.build(repository.getAllForExport())
                val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(CLIPBOARD_LABEL, csv))
            }
            if (result.isSuccess) {
                runCatching { achievementEvents.increment(AchievementEventType.CSV_EXPORT) }
            }
            onResult(result)
        }
    }

    /** 把 CSV 写入 cacheDir/exports，并返回可供 FileProvider 分享的 content:// URI。 */
    fun createCsvShareUri(onResult: (Result<Uri>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val csv = CsvExporter.buildForFile(repository.getAllForExport())
                val file = withContext(Dispatchers.IO) {
                    writeCsvFile(csv)
                }
                FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file,
                )
            }
            if (result.isSuccess) {
                runCatching { achievementEvents.increment(AchievementEventType.CSV_EXPORT) }
            }
            onResult(result)
        }
    }

    /** 用 SAF CreateDocument 把完整历史记录 CSV（带 UTF-8 BOM）写到用户选择的位置。 */
    fun saveCsvToUri(uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val records = repository.getAllForExport()
                withContext(Dispatchers.IO) {
                    val csv = CsvExporter.buildForFile(records)
                    val output = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: error("无法打开保存位置")
                    output.use { stream -> stream.write(csv.toByteArray(Charsets.UTF_8)) }
                }
            }
            if (result.isSuccess) {
                runCatching { achievementEvents.increment(AchievementEventType.CSV_EXPORT) }
            }
            onResult(result)
        }
    }

    private fun writeCsvFile(csv: String): File {
        val directory = File(appContext.cacheDir, EXPORT_DIRECTORY)
        if (!directory.exists()) directory.mkdirs()
        val timestamp = LocalDateTime.now().format(FILE_NAME_FORMATTER)
        val file = File(directory, "gymlog_backup_$timestamp.csv")
        file.writeBytes(csv.toByteArray(Charsets.UTF_8))
        return file
    }

    private companion object {
        const val CLIPBOARD_LABEL = "gymlog CSV"
        const val EXPORT_DIRECTORY = "exports"
        val FILE_NAME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
    }
}
