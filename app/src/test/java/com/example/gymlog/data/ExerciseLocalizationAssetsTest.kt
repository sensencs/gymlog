package com.example.gymlog.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseLocalizationAssetsTest {
    private fun assetFile(name: String): File =
        listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name"),
        ).first { it.isFile }

    private fun keyCount(json: String): Int = Regex("\"[^\"]+\":").findAll(json).count()

    @Test
    fun chineseTranslationAssetCoversBuiltinLibrary() {
        val source = assetFile("exercises.json").readText(Charsets.UTF_8)
        val zh = assetFile("exercise_zh.json").readText(Charsets.UTF_8)
        assertEquals(1324, Regex("\"id\":\\s*\"\\d{4}\"").findAll(source).count())
        assertEquals(1318, keyCount(zh))
        assertTrue(zh.contains("\"3/4 sit-up|waist|body weight|abs\":\"四分之三仰卧起坐\""))
    }

    @Test
    fun xunjiAliasMapOptionsAreHighConfidenceAndReportMatchedCount() {
        val xunji = assetFile("xunji_movements_zh.txt")
            .readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toSet()
        val aliasMap = assetFile("xunji_alias_map.json").readText(Charsets.UTF_8)
        assertEquals(1213, xunji.size)
        assertEquals(245, keyCount(aliasMap))
        assertTrue(aliasMap.contains("\"杠铃卧推\":\"barbell bench press|chest|barbell|pectorals\""))
        val keys = Regex("\"([^\"]+)\":").findAll(aliasMap).map { it.groupValues[1] }.toList()
        assertTrue(keys.all { it in xunji })
    }
}
