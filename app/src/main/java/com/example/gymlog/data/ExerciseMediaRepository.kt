package com.example.gymlog.data

import android.content.Context
import com.example.gymlog.data.local.ExerciseEntity
import org.json.JSONObject

data class ExerciseMedia(
    val imageUrl: String?,
    /** 同一动图的首选地址 + 备用镜像地址，按顺序尝试。 */
    val gifUrls: List<String>,
)

/**
 * 从 assets/exercise_media.json 读取预置动作的静态图/GIF 相对路径，
 * 拼成开源数据集的远程直链（GitHub raw 优先，jsDelivr 镜像备用）。
 * 自定义动作匹配不到媒体，UI 显示占位图与“暂无动图”。
 */
object ExerciseMediaRepository {
    private const val ASSET_NAME = "exercise_media.json"
    private const val RAW_BASE = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/"
    private const val CDN_BASE = "https://cdn.jsdelivr.net/gh/hasaneyldrm/exercises-dataset@main/"

    @Volatile
    private var cache: Map<String, ExerciseMedia>? = null

    fun find(context: Context, exercise: ExerciseEntity): ExerciseMedia? {
        val index = cache ?: synchronized(this) {
            cache ?: load(context.applicationContext).also { cache = it }
        }
        return index[mediaKey(exercise)]
    }

    private fun load(context: Context): Map<String, ExerciseMedia> {
        val text = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val result = HashMap<String, ExerciseMedia>(root.length())
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = root.optJSONArray(key) ?: continue
            val imagePath = value.optString(0).takeIf { it.isNotBlank() }
            val gifPath = value.optString(1).takeIf { it.isNotBlank() }
            result[key] = ExerciseMedia(
                imageUrl = imagePath?.let { RAW_BASE + it },
                gifUrls = gifPath?.let { listOf(RAW_BASE + it, CDN_BASE + it) }.orEmpty(),
            )
        }
        return result
    }

    private fun mediaKey(exercise: ExerciseEntity): String =
        listOf(
            exercise.name,
            exercise.bodyPart.orEmpty(),
            exercise.equipment.orEmpty(),
            exercise.target.orEmpty(),
        ).joinToString("|") { it.trim().lowercase() }
}
