package com.example.gymlog.data.plan

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * 轻量 OOXML workbook 读取器：只用 Android/Java 自带 XmlPullParser 和 ZipFile，
 * 支持 sharedStrings、inlineStr、日期样式，读取所有工作表的单元格文本。
 */
object XlsxWorkbookReader {
    fun read(file: File, displayName: String): List<WorkbookSheet> {
        ZipFile(file).use { zip ->
            val sharedStringsEntry = zip.getEntry("xl/sharedStrings.xml")
            val sharedStrings = if (sharedStringsEntry != null) {
                parseSharedStrings(zip, sharedStringsEntry)
            } else {
                emptyList()
            }
            val dateStylesEntry = zip.getEntry("xl/styles.xml")
            val dateStyles = if (dateStylesEntry != null) {
                parseDateStyles(zip, dateStylesEntry)
            } else {
                BooleanArray(0)
            }
            val references = readSheetReferences(zip)
            if (references.isEmpty()) error("XLSX 文件中没有找到工作表")
            return references.mapNotNull { reference ->
                val entry = zip.getEntry(reference.path) ?: return@mapNotNull null
                WorkbookSheet(
                    name = reference.name,
                    rows = parseSheet(zip, entry, sharedStrings, dateStyles),
                )
            }
        }
    }

    private data class SheetReference(val name: String, val path: String)

    private fun newParser(input: InputStream): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(input, "UTF-8")
        return parser
    }

    private fun attr(parser: XmlPullParser, localName: String): String? {
        for (index in 0 until parser.attributeCount) {
            val name = parser.getAttributeName(index)
            if (name == localName || name.endsWith(":$localName")) {
                return parser.getAttributeValue(index)
            }
        }
        return null
    }

    private fun parseSharedStrings(zip: ZipFile, entry: ZipEntry): List<String> {
        val result = mutableListOf<String>()
        var current: StringBuilder? = null
        zip.getInputStream(entry).use { stream ->
            val parser = newParser(stream)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "si" -> current = StringBuilder()
                        "t" -> if (current != null) current.append(parser.nextText())
                    }
                } else if (event == XmlPullParser.END_TAG && parser.name == "si") {
                    current?.let { result.add(it.toString()) }
                    current = null
                }
                event = parser.next()
            }
        }
        return result
    }

    private fun parseDateStyles(zip: ZipFile, entry: ZipEntry): BooleanArray {
        val customFormats = mutableMapOf<Int, String>()
        val xfNumFmtIds = mutableListOf<Int>()
        var inCellXfs = false
        zip.getInputStream(entry).use { stream ->
            val parser = newParser(stream)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "numFmt" -> {
                            val id = attr(parser, "numFmtId")?.toIntOrNull()
                            val code = attr(parser, "formatCode")
                            if (id != null && code != null) customFormats[id] = code
                        }
                        "cellXfs" -> inCellXfs = true
                        "xf" -> if (inCellXfs) {
                            xfNumFmtIds.add(attr(parser, "numFmtId")?.toIntOrNull() ?: 0)
                        }
                    }
                } else if (event == XmlPullParser.END_TAG && parser.name == "cellXfs") {
                    inCellXfs = false
                }
                event = parser.next()
            }
        }
        return BooleanArray(xfNumFmtIds.size) { index ->
            val id = xfNumFmtIds[index]
            val builtIn = id in 14..22 || id in 45..47 || id in 27..36 || id in 50..58
            val code = customFormats[id].orEmpty().lowercase()
            val looksLikeDate = code.contains("yy") || code.contains("dd") ||
                code.contains("年") || code.contains("月") || code.contains("日") ||
                (code.contains('y') && code.contains('d'))
            builtIn || looksLikeDate
        }
    }

    private fun readSheetReferences(zip: ZipFile): List<SheetReference> {
        val names = mutableListOf<Pair<String, String>>()
        val workbookEntry = zip.getEntry("xl/workbook.xml")
        if (workbookEntry != null) {
            zip.getInputStream(workbookEntry).use { stream ->
                val parser = newParser(stream)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                        val name = attr(parser, "name")
                        val relId = attr(parser, "id")
                        if (name != null && relId != null) names.add(name to relId)
                    }
                    event = parser.next()
                }
            }
        }
        val targets = mutableMapOf<String, String>()
        val relsEntry = zip.getEntry("xl/_rels/workbook.xml.rels")
        if (relsEntry != null) {
            zip.getInputStream(relsEntry).use { stream ->
                val parser = newParser(stream)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                        val id = attr(parser, "Id")
                        val target = attr(parser, "Target")
                        if (id != null && target != null) targets[id] = target
                    }
                    event = parser.next()
                }
            }
        }
        val references = mutableListOf<SheetReference>()
        for ((name, relId) in names) {
            val target = targets[relId] ?: continue
            references.add(SheetReference(name, resolveTarget(target)))
        }
        if (references.isEmpty()) {
            zip.entries().asSequence()
                .filter { !it.isDirectory && it.name.startsWith("xl/worksheets/") && it.name.endsWith(".xml") }
                .sortedBy { it.name }
                .forEachIndexed { index, entry ->
                    references.add(SheetReference("Sheet${index + 1}", entry.name))
                }
        }
        return references
    }

    private fun resolveTarget(target: String): String {
        var normalized = target.trim().trimStart('/')
        if (!normalized.startsWith("xl/")) normalized = "xl/$normalized"
        val parts = ArrayDeque<String>()
        for (part in normalized.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(part)
            }
        }
        return parts.joinToString("/")
    }

    private fun parseSheet(
        zip: ZipFile,
        entry: ZipEntry,
        sharedStrings: List<String>,
        dateStyles: BooleanArray,
    ): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var rowCells: MutableList<String>? = null
        var cellColumn = -1
        var cellType = ""
        var cellStyle = 0
        var value: StringBuilder? = null
        var inlineText: StringBuilder? = null

        zip.getInputStream(entry).use { stream ->
            val parser = newParser(stream)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "row" -> {
                            rowCells = mutableListOf()
                            cellColumn = -1
                        }
                        "c" -> {
                            val reference = attr(parser, "r")
                            cellColumn = if (reference != null) {
                                columnIndex(reference)
                            } else {
                                (rowCells?.size ?: 0)
                            }
                            cellType = attr(parser, "t").orEmpty()
                            cellStyle = attr(parser, "s")?.toIntOrNull() ?: 0
                            value = StringBuilder()
                            inlineText = StringBuilder()
                        }
                        "v" -> {
                            val text = parser.nextText()
                            value?.append(text)
                        }
                        "t" -> if (cellType == "inlineStr") {
                            inlineText?.append(parser.nextText())
                        }
                    }
                } else if (event == XmlPullParser.END_TAG) {
                    when (parser.name) {
                        "c" -> {
                            val raw = value?.toString().orEmpty()
                            val inline = inlineText?.toString().orEmpty()
                            val text = when (cellType) {
                                "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                "inlineStr" -> inline
                                "b" -> if (raw == "1") "TRUE" else "FALSE"
                                else -> if (
                                    raw.isNotBlank() &&
                                    cellStyle in dateStyles.indices &&
                                    dateStyles[cellStyle]
                                ) {
                                    excelSerialToDate(raw) ?: raw
                                } else {
                                    normalizeNumber(raw)
                                }
                            }
                            if (text.isNotEmpty() && rowCells != null && cellColumn >= 0) {
                                while (rowCells!!.size <= cellColumn) rowCells!!.add("")
                                rowCells!![cellColumn] = text
                            }
                            cellColumn = -1
                            cellType = ""
                            value = null
                            inlineText = null
                        }
                        "row" -> {
                            rowCells?.let { rows.add(it) }
                            rowCells = null
                        }
                    }
                }
                event = parser.next()
            }
        }
        return rows
    }

    private fun columnIndex(reference: String): Int {
        var result = 0
        var index = 0
        while (index < reference.length && reference[index].isLetter()) {
            result = result * 26 + (reference[index].uppercaseChar() - 'A' + 1)
            index += 1
        }
        return result - 1
    }

    private fun normalizeNumber(raw: String): String {
        val value = raw.toDoubleOrNull() ?: return raw
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            BigDecimal(raw).stripTrailingZeros().toPlainString()
        }
    }

    private fun excelSerialToDate(raw: String): String? {
        val value = raw.toDoubleOrNull() ?: return null
        if (value < 1.0 || value > 2958465.0) return null
        return try {
            LocalDate.of(1899, 12, 30).plusDays(value.toLong()).toString()
        } catch (_: Exception) {
            null
        }
    }
}
