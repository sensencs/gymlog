package com.example.gymlog.data

import android.content.Context
import androidx.room.withTransaction
import com.example.gymlog.data.local.ExerciseAliasEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.plan.ExerciseNameMatcher
import com.example.gymlog.domain.model.ExerciseAlias
import com.example.gymlog.domain.model.ExerciseAliasSource
import com.example.gymlog.domain.repository.ExerciseAliasRepository
import com.example.gymlog.domain.repository.XunjiAliasImportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomExerciseAliasRepository(
    context: Context,
    private val database: GymLogDatabase,
) : ExerciseAliasRepository {
    private val appContext = context.applicationContext
    private val aliasDao = database.exerciseAliasDao()
    private val exerciseDao = database.exerciseDao()
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun observeAll(): Flow<List<ExerciseAlias>> =
        aliasDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeByExercise(exerciseId: Long): Flow<List<ExerciseAlias>> =
        aliasDao.observeByExercise(exerciseId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun findByNormalizedName(normalizedName: String): ExerciseAlias? =
        withContext(Dispatchers.IO) {
            aliasDao.findByNormalizedName(normalizedName)?.toDomain()
        }

    override suspend fun saveAlias(
        aliasName: String,
        exerciseId: Long?,
        source: ExerciseAliasSource,
        isPrimary: Boolean,
    ): ExerciseAlias = withContext(Dispatchers.IO) {
        val trimmed = aliasName.trim()
        require(trimmed.isNotEmpty()) { "动作别名不能为空" }
        // 别名表用于完整词表，必须保留括号里的区分信息（如 哑铃卧推 vs 哑铃卧推（锤式））。
        val normalized = ExerciseNameMatcher.normalizeSimple(trimmed)
        require(normalized.isNotEmpty()) { "动作别名没有可用的名称字符" }
        if (exerciseId != null) {
            require(exerciseDao.getById(exerciseId) != null) { "动作不存在: $exerciseId" }
        }
        val existing = aliasDao.findByNormalizedName(normalized)
        val entity = ExerciseAliasEntity(
            id = existing?.id ?: 0L,
            exerciseId = exerciseId,
            aliasName = trimmed,
            normalizedName = normalized,
            source = source,
            isPrimary = isPrimary,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
        val id = aliasDao.upsert(entity)
        entity.copy(id = existing?.id ?: id).toDomain()
    }

    override suspend fun deleteAlias(id: Long) = withContext(Dispatchers.IO) {
        aliasDao.deleteById(id)
    }

    override suspend fun seedXunjiAliasesIfNeeded(): XunjiAliasImportSummary =
        withContext(Dispatchers.IO) {
            if (preferences.getInt(KEY_SEED_VERSION, 0) >= SEED_VERSION) {
                return@withContext currentSummary()
            }
            val names = XunjiMovementNameSource(appContext).loadNames()
            database.withTransaction {
                val exercises = exerciseDao.getAll()
                if (exercises.isEmpty()) return@withTransaction
                val idByKey = exercises.associate { it.assetKey() to it.id }
                val assets = ExerciseLocalizationAssets(appContext)
                val chineseByKey = assets.loadChineseNamesByKey()
                val xunjiTargetKeys = assets.loadXunjiAliasKeys()
                val now = System.currentTimeMillis()

                // 1) 1213 个训记标准中文名：高置信映射来自 xunji_alias_map.json，其余保留待匹配。
                for (name in names) {
                    val normalized = ExerciseNameMatcher.normalizeSimple(name)
                    if (normalized.isEmpty()) continue
                    val targetId = xunjiTargetKeys[name]?.let { idByKey[it] }
                    val existing = aliasDao.findByNormalizedName(normalized)
                    if (existing == null) {
                        aliasDao.upsert(
                            ExerciseAliasEntity(
                                exerciseId = targetId,
                                aliasName = name,
                                normalizedName = normalized,
                                source = ExerciseAliasSource.XUNJI_STANDARD,
                                isPrimary = false,
                                createdAt = now,
                            ),
                        )
                    } else if (existing.source == ExerciseAliasSource.XUNJI_STANDARD &&
                        existing.exerciseId != targetId
                    ) {
                        aliasDao.upsert(existing.copy(exerciseId = targetId, aliasName = name))
                    }
                }

                // 2) 1324 动作库的中文翻译名（Gitee 中文翻译版，按唯一 key 关联），作为首选显示名。
                for ((key, chineseName) in chineseByKey) {
                    val exerciseId = idByKey[key] ?: continue
                    val normalized = ExerciseNameMatcher.normalizeSimple(chineseName)
                    if (normalized.isEmpty()) continue
                    val existing = aliasDao.findByNormalizedName(normalized)
                    if (existing == null) {
                        aliasDao.upsert(
                            ExerciseAliasEntity(
                                exerciseId = exerciseId,
                                aliasName = chineseName,
                                normalizedName = normalized,
                                source = ExerciseAliasSource.DATASET_ZH,
                                isPrimary = true,
                                createdAt = now,
                            ),
                        )
                    } else if (existing.exerciseId == exerciseId && !existing.isPrimary) {
                        aliasDao.upsert(existing.copy(isPrimary = true))
                    }
                }
                preferences.edit().putInt(KEY_SEED_VERSION, SEED_VERSION).apply()
            }
            currentSummary()
        }

    override suspend fun rematchUnresolvedAliases(): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val exercises = exerciseDao.getAll()
            val idByKey = exercises.associate { it.assetKey() to it.id }
            val xunjiTargetKeys = ExerciseLocalizationAssets(appContext).loadXunjiAliasKeys()
            var linked = 0
            for (alias in aliasDao.getUnresolvedBySource(ExerciseAliasSource.XUNJI_STANDARD)) {
                val targetId = xunjiTargetKeys[alias.aliasName]?.let { idByKey[it] } ?: continue
                aliasDao.setExerciseId(alias.id, targetId)
                linked += 1
            }
            linked
        }
    }

    private suspend fun currentSummary(): XunjiAliasImportSummary {
        val total = aliasDao.countBySource(ExerciseAliasSource.XUNJI_STANDARD)
        val matched = aliasDao.countLinkedBySource(ExerciseAliasSource.XUNJI_STANDARD)
        return XunjiAliasImportSummary(
            totalNames = total,
            matchedCount = matched,
            unresolvedCount = total - matched,
            datasetChineseCount = aliasDao.countBySource(ExerciseAliasSource.DATASET_ZH),
        )
    }

    private companion object {
        const val PREFERENCES_NAME = "exercise_alias_seed"
        const val KEY_SEED_VERSION = "xunji_seed_version"
        const val SEED_VERSION = 2
    }
}

private fun ExerciseAliasEntity.toDomain(): ExerciseAlias = ExerciseAlias(
    id = id,
    exerciseId = exerciseId,
    aliasName = aliasName,
    normalizedName = normalizedName,
    source = source,
    isPrimary = isPrimary,
)
