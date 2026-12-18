package com.example.gymlog.data

import android.content.Context
import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.repository.FoodNutritionRepository
import org.json.JSONArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 读取 assets/china_food_composition 下的《中国食物成分表》原始分类 JSON（每 100g）。
 * 首次搜索时一次性解析并缓存；缺失/非数值字段的条目不进入估算库，绝不强行补 0。
 */
class LocalFoodNutritionRepository(context: Context) : FoodNutritionRepository {
    private val appContext = context.applicationContext
    private val entries: List<FoodNutritionEntry> by lazy { loadEntries() }

    override suspend fun getAll(): List<FoodNutritionEntry> = withContext(Dispatchers.IO) { entries }

    private fun loadEntries(): List<FoodNutritionEntry> {
        val files = appContext.assets.list(ASSET_DIRECTORY)
            ?.filter { it.startsWith("merged_") && it.endsWith(".json") }
            ?.sorted()
            .orEmpty()
        val result = ArrayList<FoodNutritionEntry>(1700)
        for (fileName in files) {
            val text = appContext.assets.open("$ASSET_DIRECTORY/$fileName")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val category = fileName.removePrefix("merged_").removeSuffix(".json")
            result += parseFoodCompositionJson(text, category)
        }
        return result
    }

    private companion object {
        const val ASSET_DIRECTORY = "china_food_composition"
    }
}

/**
 * 解析上游 JSON 数组。只保留四类营养值均可解析的记录；`Tr` 按天然痕量 0 处理，
 * `—`/空值等缺失不补 0（丢弃该候选）。
 */
internal fun parseFoodCompositionJson(json: String, category: String): List<FoodNutritionEntry> {
    val array = JSONArray(json)
    val result = ArrayList<FoodNutritionEntry>(array.length())
    for (index in 0 until array.length()) {
        val item = array.optJSONObject(index) ?: continue
        val name = item.optString("foodName").trim()
        if (name.isEmpty()) continue
        val kcal = parseFoodCompositionNumber(item.optString("energyKCal")) ?: continue
        val protein = parseFoodCompositionNumber(item.optString("protein")) ?: continue
        val fat = parseFoodCompositionNumber(item.optString("fat")) ?: continue
        val carbs = parseFoodCompositionNumber(item.optString("CHO")) ?: continue
        val code = item.optString("foodCode").trim().ifEmpty { "$category-$index" }
        result += FoodNutritionEntry(
            code = code,
            name = name,
            englishName = item.optString("englishName").trim(),
            category = category,
            kcalPer100g = kcal,
            proteinPer100g = protein,
            fatPer100g = fat,
            carbsPer100g = carbs,
        )
    }
    return result
}

/** 上游数值列：支持 "Tr"/"trace" 痕量、末尾 "*" 标记；其余非数值返回 null。 */
internal fun parseFoodCompositionNumber(raw: String): Double? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    if (text.equals("Tr", ignoreCase = true) || text.equals("trace", ignoreCase = true)) return 0.0
    val cleaned = text.trimEnd('*').trim()
    val value = cleaned.toDoubleOrNull() ?: return null
    return value.takeIf { it.isFinite() && it >= 0.0 }
}
