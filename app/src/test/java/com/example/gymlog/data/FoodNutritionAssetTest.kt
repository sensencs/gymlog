package com.example.gymlog.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodNutritionAssetTest {
    private val assetText: String by lazy {
        listOf(
            File("src/main/assets/food_nutrition.json"),
            File("app/src/main/assets/food_nutrition.json"),
        ).first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun localNutritionTableHasCommonFoodsWithCaloriesAndProtein() {
        assertEquals(49, Regex("\"kcalPer100g\"").findAll(assetText).count())
        assertEquals(49, Regex("\"fatPer100g\"").findAll(assetText).count())
        assertEquals(49, Regex("\"carbsPer100g\"").findAll(assetText).count())
        assertTrue(assetText.contains("\"name\":\"米饭\""))
        assertTrue(assetText.contains("\"name\":\"鸡胸肉\""))
        assertTrue(assetText.contains("\"name\":\"鸡蛋\""))
        assertTrue(assetText.contains("\"proteinPer100g\""))
        assertTrue(assetText.contains("\"fatPer100g\":0.3"))
        assertTrue(assetText.contains("\"carbsPer100g\":25.9"))
    }
}
