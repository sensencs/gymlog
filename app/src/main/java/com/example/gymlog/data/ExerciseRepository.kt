package com.example.gymlog.data

import android.content.Context
import android.util.JsonReader
import com.example.gymlog.data.local.ExerciseDao
import com.example.gymlog.data.local.ExerciseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ExerciseRepository(
    private val context: Context,
    private val dao: ExerciseDao,
) {
    val exercises: Flow<List<ExerciseEntity>> = dao.observeAll()

    /**
     * 首次安装时把 assets/exercises.json 导入 Room。
     * 用 SharedPreferences 记住是否已经预置；即使用户之后删光了动作，
     * 下次启动也不会重新灌入。
     */
    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        // 动作库页面和日历页面的动作选择器都会触发预置，用互斥锁保证只导入一次。
        seedMutex.withLock {
            val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            if (preferences.getInt(KEY_SEED_VERSION, 0) >= SEED_VERSION) return@withLock

            // 如果上一次写入成功但标记没落盘，用非空表判断，避免重复导入。
            if (dao.count() == 0) {
                val exercises = context.assets.open(SEED_ASSET).use { input ->
                    input.bufferedReader(Charsets.UTF_8).use { reader ->
                        readExercises(JsonReader(reader))
                    }
                }
                dao.insertAll(exercises)
            }

            // commit() 而不是 apply()：确认预置标记已经落盘后再结束。
            preferences.edit().putInt(KEY_SEED_VERSION, SEED_VERSION).commit()
        }
    }

    suspend fun addExercise(name: String, category: String?) = withContext(Dispatchers.IO) {
        dao.insert(
            ExerciseEntity(
                name = name,
                bodyPart = category,
                isCustom = true,
            ),
        )
    }

    suspend fun deleteExercise(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    /**
     * 流式解析 17MB 的完整数据集，只读取需要的四个核心字段，
     * 其余（多语言说明、图片/GIF 路径等）直接跳过。
     */
    private fun readExercises(reader: JsonReader): List<ExerciseEntity> {
        val exercises = ArrayList<ExerciseEntity>(INITIAL_CAPACITY)
        reader.beginArray()
        while (reader.hasNext()) {
            var name = ""
            var bodyPart: String? = null
            var equipment: String? = null
            var target: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "name" -> name = reader.nextString()
                    "body_part" -> bodyPart = reader.nextString().trim().ifEmpty { null }
                    "equipment" -> equipment = reader.nextString().trim().ifEmpty { null }
                    "target" -> target = reader.nextString().trim().ifEmpty { null }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            val trimmedName = name.trim()
            if (trimmedName.isNotEmpty()) {
                exercises += ExerciseEntity(
                    name = trimmedName,
                    bodyPart = bodyPart,
                    equipment = equipment,
                    target = target,
                )
            }
        }
        reader.endArray()
        return exercises
    }

    private companion object {
        const val PREFERENCES_NAME = "exercise_library"
        const val KEY_SEED_VERSION = "seed_version"
        const val SEED_VERSION = 1
        const val SEED_ASSET = "exercises.json"
        const val INITIAL_CAPACITY = 1_400
        val seedMutex = Mutex()
    }
}
