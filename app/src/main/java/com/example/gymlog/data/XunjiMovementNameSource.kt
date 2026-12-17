package com.example.gymlog.data

import android.content.Context

/**
 * 训记标准动作中文名来源（Foveluy/Xunji-movements, 1213 个名称）。
 * 只负责读取和清洗 asset 文本，不做匹配或写库。
 */
class XunjiMovementNameSource(context: Context) {
    private val appContext = context.applicationContext

    fun loadNames(): List<String> =
        appContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .distinct()
                .toList()
        }

    companion object {
        const val ASSET_NAME = "xunji_movements_zh.txt"
    }
}
