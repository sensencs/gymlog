package com.example.gymlog.data.plan

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

object CsvWorkbookReader {
    /** 解析直接粘贴的 CSV/分隔文本（不经过文件）。 */
    fun parseText(text: String, sheetName: String = "pasted"): WorkbookSheet {
        if (text.isBlank()) error("粘贴内容为空")
        val delimiter = detectDelimiter(text)
        val rows = parseRows(text, delimiter)
        if (rows.none { row -> row.any { it.isNotBlank() } }) error("粘贴内容中没有可读取的内容")
        return WorkbookSheet(name = sheetName, rows = rows)
    }

    fun read(file: File, sheetName: String): WorkbookSheet {
        val bytes = file.readBytes()
        if (bytes.isEmpty()) error("CSV 文件为空")
        val text = decode(bytes)
        val delimiter = detectDelimiter(text)
        val rows = parseRows(text, delimiter)
        if (rows.none { row -> row.any { it.isNotBlank() } }) error("CSV 文件中没有可读取的内容")
        return WorkbookSheet(name = sheetName, rows = rows)
    }

    private fun decode(bytes: ByteArray): String {
        val offset = if (
            bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            3
        } else {
            0
        }
        val data = if (offset > 0) bytes.copyOfRange(offset, bytes.size) else bytes
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(data)).toString()
        } catch (_: Exception) {
            String(data, Charset.forName("GB18030"))
        }
    }

    private fun detectDelimiter(text: String): Char {
        val candidates = listOf(',', ';', '\t', '|')
        val sampleLines = text.lineSequence()
            .filter { it.isNotBlank() }
            .take(12)
            .toList()
        if (sampleLines.isEmpty()) return ','
        var best = candidates.first()
        var bestCount = 0
        for (candidate in candidates) {
            var count = 0
            for (line in sampleLines) {
                var inQuotes = false
                var i = 0
                while (i < line.length) {
                    val ch = line[i]
                    if (ch == '"') {
                        if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                            i += 1
                        } else {
                            inQuotes = !inQuotes
                        }
                    } else if (!inQuotes && ch == candidate) {
                        count += 1
                    }
                    i += 1
                }
            }
            if (count > bestCount) {
                best = candidate
                bestCount = count
            }
        }
        return best
    }

    private fun parseRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 1
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> {
                        if (field.isEmpty()) inQuotes = true else field.append('"')
                    }
                    delimiter -> {
                        row.add(field.toString())
                        field.setLength(0)
                    }
                    '\r', '\n' -> {
                        if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i += 1
                        row.add(field.toString())
                        field.setLength(0)
                        rows.add(row)
                        row = mutableListOf()
                    }
                    else -> field.append(ch)
                }
            }
            i += 1
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }
}
