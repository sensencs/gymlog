package com.example.gymlog.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCompositionAssetTest {
    private val assetDir: File by lazy {
        listOf(
            File("src/main/assets/china_food_composition"),
            File("app/src/main/assets/china_food_composition"),
        ).first { it.isDirectory }
    }

    @Test
    fun bundledCompositionJsonIsCompleteAndPer100gFieldsArePresent() {
        val files = assetDir.listFiles { file -> file.name.startsWith("merged_") && file.name.endsWith(".json") }
            ?.sortedBy { it.name }
            .orEmpty()
        assertEquals(61, files.size)
        val texts = files.map { it.readText(Charsets.UTF_8) }
        assertEquals(1677, Regex("\"foodCode\"").findAll(texts.joinToString()).count())
        assertTrue(texts.all { it.contains("\"energyKCal\"") && it.contains("\"protein\"") && it.contains("\"fat\"") && it.contains("\"CHO\"") })
        val all = texts.joinToString()
        assertTrue(all.contains("米饭（蒸，代表值）"))
        assertTrue(all.contains("鸡胸脯肉"))
        assertTrue(all.contains("鸡蛋（代表值）"))
        assertTrue(all.contains("\"energyKCal\": \"116\""))
        assertTrue(all.contains("\"protein\": \"2.6\""))
        assertTrue(all.contains("\"fat\": \"0.3\""))
        assertTrue(all.contains("\"CHO\": \"25.9\""))
    }

    @Test
    fun sourceMetadataKeepsUpstreamCommitAndUnits() {
        val source = File(assetDir, "SOURCE.md").readText(Charsets.UTF_8)
        assertTrue(source.contains("Sanotsu/china-food-composition-data"))
        assertTrue(source.contains("d15675c27582748307023b7ee7aca2a63fc52756"))
        assertTrue(source.contains("每 100g"))
    }

}
