package com.example.gymlog.data

import android.content.Context
import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.repository.FoodNutritionRepository
import org.json.JSONArray

/** 内置常见食物营养表，纯本地 JSON，不联网。 */
class LocalFoodNutritionRepository(context: Context) : FoodNutritionRepository {
    private val appContext = context.applicationContext
    private val entries: List<FoodNutritionEntry> by lazy { loadEntries() }

    override fun find(foodName: String): FoodNutritionEntry? {
        val query = normalize(foodName)
        if (query.isEmpty()) return null
        var best: FoodNutritionEntry? = null
        var bestKeyLength = 0
        for (entry in entries) {
            val names = listOf(entry.name) + entry.aliases
            for (raw in names) {
                val key = normalize(raw)
                if (key.isEmpty()) continue
                if (query == key) return entry
                if (key.length >= 2 && query.contains(key) && key.length > bestKeyLength) {
                    best = entry
                    bestKeyLength = key.length
                }
            }
        }
        return best
    }

    private fun loadEntries(): List<FoodNutritionEntry> {
        val text = appContext.assets.open(ASSET_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val array = JSONArray(text)
        val result = ArrayList<FoodNutritionEntry>(array.length())
        for (index in 0 until array.length()) {
            val objectValue = array.getJSONObject(index)
            val aliases = objectValue.optJSONArray("aliases")
            val aliasList = if (aliases == null) emptyList() else List(aliases.length()) { i ->
                aliases.optString(i)
            }.filter { it.isNotBlank() }
            result += FoodNutritionEntry(
                name = objectValue.getString("name"),
                aliases = aliasList,
                kcalPer100g = objectValue.getDouble("kcalPer100g"),
                proteinPer100g = objectValue.getDouble("proteinPer100g"),
                servingGrams = objectValue.getDouble("servingGrams"),
                fatPer100g = objectValue.optDouble("fatPer100g", 0.0),
                carbsPer100g = objectValue.optDouble("carbsPer100g", 0.0),
            )
        }
        return result
    }

    private fun normalize(value: String): String =
        value.trim().lowercase().replace(Regex("[\\s\\-_/（）()·,，]"), "")

    private companion object {
        const val ASSET_NAME = "food_nutrition.json"
    }
}
