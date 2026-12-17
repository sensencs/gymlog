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
                val now = System.currentTimeMillis()
                val rows = names.map { name ->
                    val matched = ExerciseNameMatcher.match(name, exercises)
                    ExerciseAliasEntity(
                        exerciseId = matched?.exercise?.id,
                        aliasName = name,
                        normalizedName = ExerciseNameMatcher.normalizeSimple(name),
                        source = ExerciseAliasSource.XUNJI_STANDARD,
                        isPrimary = false,
                        createdAt = now,
                    )
                }
                // IGNORE 保留已经存在的手动映射，不覆盖用户纠正过的关系。
                aliasDao.insertAll(rows)
                preferences.edit().putInt(KEY_SEED_VERSION, SEED_VERSION).apply()
            }
            currentSummary()
        }

    override suspend fun rematchUnresolvedAliases(): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val exercises = exerciseDao.getAll()
            val unresolved = aliasDao.getUnresolved()
            var linked = 0
            for (alias in unresolved) {
                val matched = ExerciseNameMatcher.match(alias.aliasName, exercises) ?: continue
                aliasDao.setExerciseId(alias.id, matched.exercise.id)
                linked += 1
            }
            linked
        }
    }

    private suspend fun currentSummary(): XunjiAliasImportSummary {
        val total = aliasDao.count()
        val matched = aliasDao.countLinked()
        return XunjiAliasImportSummary(
            totalNames = total,
            matchedCount = matched,
            unresolvedCount = total - matched,
        )
    }

    private companion object {
        const val PREFERENCES_NAME = "exercise_alias_seed"
        const val KEY_SEED_VERSION = "xunji_seed_version"
        const val SEED_VERSION = 1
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
