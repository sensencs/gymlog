package com.example.gymlog.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import com.example.gymlog.data.local.ExerciseAliasDao
import com.example.gymlog.data.local.ExerciseDao
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.ExerciseMuscleGroup
import com.example.gymlog.domain.model.countExercisesByMuscleGroup
import com.example.gymlog.domain.model.filterExercisesByMuscleGroup
import com.example.gymlog.domain.model.resolveExerciseMuscleGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ExerciseRepository(
    private val context: Context,
    private val dao: ExerciseDao,
    private val aliasDao: ExerciseAliasDao,
) {
    val exercises: Flow<List<ExerciseEntity>> =
        combine(dao.observeAll(), aliasDao.observeAll()) { rows, aliases ->
            enrichExercisesWithAliases(rows, aliases)
        }

    /** 按标准肌肉分类查询；复用现有动作库 Flow 与中文别名，不复制 DAO 查询。 */
    fun observeByMuscleGroup(group: ExerciseMuscleGroup?): Flow<List<ExerciseEntity>> =
        exercises.map { filterExercisesByMuscleGroup(it, group) }

    /** 按标准分类统计动作数（全部分类均返回，未出现分类为 0）。 */
    fun observeMuscleGroupCounts(): Flow<Map<ExerciseMuscleGroup, Int>> =
        exercises.map(::countExercisesByMuscleGroup)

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

    suspend fun addCustomExercise(
        name: String,
        muscleGroup: ExerciseMuscleGroup,
        equipment: String? = null,
        target: String? = null,
        imageUri: Uri? = null,
    ): Long = withContext(Dispatchers.IO) {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "动作名称不能为空" }
        val id = dao.insert(
            ExerciseEntity(
                name = trimmedName,
                bodyPart = muscleGroup.displayName,
                equipment = equipment?.trim()?.takeIf { it.isNotEmpty() },
                target = target?.trim()?.takeIf { it.isNotEmpty() },
                isCustom = true,
                muscleGroup = muscleGroup.name,
            ),
        )
        if (imageUri != null) {
            val imageResult = ExerciseImageOverrideStore.importFromUri(context, id, imageUri)
            if (imageResult.isFailure) {
                dao.deleteById(id)
                throw imageResult.exceptionOrNull() ?: error("保存动作图片失败")
            }
        }
        id
    }

    /** 只允许编辑自定义动作；系统预置动作保持不可修改。 */
    suspend fun updateCustomExercise(
        id: Long,
        name: String,
        muscleGroup: ExerciseMuscleGroup,
        equipment: String?,
        target: String?,
        newImageUri: Uri? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext false
        if (!existing.isCustom) return@withContext false
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return@withContext false
        dao.update(
            existing.copy(
                name = trimmedName,
                bodyPart = muscleGroup.displayName,
                equipment = equipment?.trim()?.takeIf { it.isNotEmpty() },
                target = target?.trim()?.takeIf { it.isNotEmpty() },
                muscleGroup = muscleGroup.name,
            ),
        )
        if (newImageUri != null) {
            val imageResult = ExerciseImageOverrideStore.importFromUri(context, id, newImageUri)
            if (imageResult.isFailure) {
                throw imageResult.exceptionOrNull() ?: error("保存动作图片失败")
            }
        }
        true
    }

    /** 只删除自定义动作；预置系统动作永远不删除。 */
    suspend fun deleteExercise(id: Long): Boolean = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext false
        if (!existing.isCustom) return@withContext false
        dao.deleteById(id)
        ExerciseImageOverrideStore.restoreDefault(context, id)
        true
    }

    suspend fun getAllEnriched(): List<ExerciseEntity> = withContext(Dispatchers.IO) {
        enrichExercisesWithAliases(dao.getAll(), aliasDao.getAll())
    }

    /** 分类 + 关键词搜索；复用现有中文/别名 token 搜索规则。 */
    suspend fun searchByMuscleGroupAndKeyword(
        muscleGroup: ExerciseMuscleGroup?,
        keyword: String,
    ): List<ExerciseEntity> = withContext(Dispatchers.IO) {
        val inGroup = filterExercisesByMuscleGroup(getAllEnriched(), muscleGroup)
        val tokens = tokenizeExerciseQuery(keyword)
        if (tokens.isEmpty()) inGroup else inGroup.filter { it.matchesExerciseTokens(tokens) }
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
                    muscleGroup = resolveExerciseMuscleGroup(bodyPart, target).name,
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
