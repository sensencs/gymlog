package com.example.gymlog.data

import android.content.Context
import org.json.JSONObject

/** 读取预置中文翻译名和训记别名映射资产，只做解析，不写库。 */
class ExerciseLocalizationAssets(context: Context) {
    private val appContext = context.applicationContext

    fun loadChineseNamesByKey(): Map<String, String> =
        readStringMap("exercise_zh.json")

    /** 训记中文标准名 -> 预置动作唯一 key（仅包含已匹配的高置信名称）。 */
    fun loadXunjiAliasKeys(): Map<String, String> =
        readStringMap("xunji_alias_map.json")

    private fun readStringMap(assetName: String): Map<String, String> {
        val text = appContext.assets.open(assetName)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val json = JSONObject(text)
        val result = HashMap<String, String>(json.length())
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = json.optString(key)
            if (value.isNotBlank()) result[key] = value
        }
        return result
    }
}
