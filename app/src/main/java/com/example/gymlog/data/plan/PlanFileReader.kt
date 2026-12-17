package com.example.gymlog.data.plan

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object PlanFileReader {
    fun read(context: Context, uri: Uri): ParsedWorkbook {
        val resolver = context.applicationContext.contentResolver
        val displayName = resolveDisplayName(context, uri) ?: "训练计划"
        val lowerName = displayName.lowercase()
        val extension = lowerName.substringAfterLast('.', "")
        val temp = File.createTempFile("gymlog-plan-", ".import", context.cacheDir)
        try {
            val input = resolver.openInputStream(uri)
                ?: error("无法打开所选文件，请重新选择")
            input.use { source ->
                temp.outputStream().use { target -> source.copyTo(target) }
            }
            if (temp.length() == 0L) error("所选文件为空")
            val headerBytes = ByteArray(4)
            val headerCount = temp.inputStream().use { it.read(headerBytes) }
            val looksLikeZip = headerCount >= 2 &&
                headerBytes[0] == 0x50.toByte() &&
                headerBytes[1] == 0x4B.toByte()
            val format = when {
                extension == "xlsx" || extension == "xlsm" || looksLikeZip -> "xlsx"
                extension == "csv" || extension == "tsv" -> "csv"
                extension.isNotEmpty() -> error(
                    "暂不支持 .$extension 格式，请选择 .xlsx 或 .csv 训练计划文件",
                )
                else -> if (looksLikeZip) "xlsx" else "csv"
            }
            return try {
                val sheets = if (format == "xlsx") {
                    XlsxWorkbookReader.read(temp, displayName)
                } else {
                    listOf(CsvWorkbookReader.read(temp, displayName.substringBeforeLast('.')))
                }
                ParsedWorkbook(fileName = displayName, sheets = sheets)
            } catch (error: Exception) {
                throw IllegalArgumentException(
                    if (format == "xlsx") {
                        "无法解析 XLSX 文件，文件可能损坏或不是有效的 Excel 工作簿：${error.message ?: "未知错误"}"
                    } else {
                        "无法解析 CSV 文件：${error.message ?: "未知错误"}"
                    },
                    error,
                )
            }
        } finally {
            temp.delete()
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        val fromProvider = runCatching {
            context.contentResolver.query(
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
}
