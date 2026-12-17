package com.example.gymlog.data

import android.content.Context
import android.net.Uri
import com.example.gymlog.data.local.ExerciseEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File

data class ExerciseMedia(
    /** 静态图地址（主镜像、原地址、备用 CDN），按顺序尝试。 */
    val imageUrls: List<String>,
    /** 同一动图的可达镜像 + 原地址 + 备用镜像，按顺序尝试。 */
    val gifUrls: List<String>,
    val isLocalOverride: Boolean = false,
) {
    val imageUrl: String? get() = imageUrls.firstOrNull()
}

/**
 * 从 assets/exercise_media.json 读取预置动作的静态图/GIF 相对路径，
 * 拼成开源数据集的远程直链（GitHub raw 优先，jsDelivr 镜像备用）。
 * 自定义动作匹配不到媒体，UI 显示占位图与“暂无动图”。
 */
object ExerciseMediaRepository {
    private const val ASSET_NAME = "exercise_media.json"
    private const val RAW_BASE = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/"
    private const val CDN_BASE = "https://cdn.jsdelivr.net/gh/hasaneyldrm/exercises-dataset@main/"
    /** jsDelivr 国内镜像，在手机当前网络可达，作为首选。 */
    private const val CN_CDN_BASE = "https://cdn.jsdmirror.com/gh/hasaneyldrm/exercises-dataset@main/"
    /**
     * raw.githubusercontent.com / cdn.jsdelivr.net 在部分国内网络不可达。
     * gh-proxy.com 可以直接代理 raw 文件；把它放在首位，同时保留原地址供已有磁盘缓存和海外网络使用。
     */
    private const val MIRROR_PREFIX = "https://gh-proxy.com/"

    @Volatile
    private var cache: Map<String, ExerciseMedia>? = null
    private val _overrideVersion = MutableStateFlow(0L)
    val overrideVersion: StateFlow<Long> = _overrideVersion

    fun notifyMediaChanged() {
        _overrideVersion.value = _overrideVersion.value + 1L
    }

    fun find(context: Context, exercise: ExerciseEntity): ExerciseMedia? {
        GymLogSettings.localExerciseImagePath(context, exercise.id)?.let { localPath ->
            return ExerciseMedia(
                imageUrls = listOf(Uri.fromFile(File(localPath)).toString()),
                gifUrls = emptyList(),
                isLocalOverride = true,
            )
        }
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
                imageUrls = imagePath?.let { mediaUrls(it) }.orEmpty(),
                gifUrls = gifPath?.let { mediaUrls(it) }.orEmpty(),
            )
        }
        return result
    }

    private fun mediaUrls(path: String): List<String> {
        val raw = RAW_BASE + path
        return listOf(CN_CDN_BASE + path, MIRROR_PREFIX + raw, raw, CDN_BASE + path)
    }

    private fun mediaKey(exercise: ExerciseEntity): String =
        listOf(
            exercise.name,
            exercise.bodyPart.orEmpty(),
            exercise.equipment.orEmpty(),
            exercise.target.orEmpty(),
        ).joinToString("|") { it.trim().lowercase() }
}
