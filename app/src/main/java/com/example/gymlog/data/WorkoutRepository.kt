package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseRecordType
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.DayActionOrderEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WorkoutRepository(private val database: GymLogDatabase) {
    private val dao = database.workoutDao()
    private val metaDao = database.exerciseDaySettingDao()
    private val sessionDao = database.workoutSessionDao()
    private val dayActionOrderDao = database.dayActionOrderDao()

    val records: Flow<List<WorkoutSetEntity>> = dao.observeAll()
    val dayActionOrders: Flow<List<DayActionOrderEntity>> = dayActionOrderDao.observeAll()

    private suspend fun touchSession(date: Long, now: Long = System.currentTimeMillis()) {
        sessionDao.touch(date, now)
    }

    suspend fun getAllForExport(): List<WorkoutSetEntity> = dao.getAll()

    private suspend fun ensureMeta(date: Long, exerciseId: Long) {
        if (metaDao.get(date, exerciseId) == null) {
            metaDao.upsert(
                ExerciseDaySettingEntity(
                    date = date,
                    exerciseId = exerciseId,
                    orderIndex = metaDao.maxOrderIndex(date) + 1,
                ),
            )
        }
    }

    /** 为同一动作追加一行默认组，复制当天该动作上一组的重量和次数。 */
    suspend fun addDefaultSet(
        dateEpochDay: Long,
        exerciseId: Long,
        exerciseName: String,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            ensureMeta(dateEpochDay, exerciseId)
            val latest = dao.latestSet(dateEpochDay, exerciseId)
            dao.insert(
                WorkoutSetEntity(
                    date = dateEpochDay,
                    exerciseId = exerciseId,
                    exerciseName = latest?.exerciseName ?: exerciseName,
                    setType = SetType.DEFAULT,
                    weightKg = latest?.weightKg ?: 0.0,
                    reps = latest?.reps ?: 0,
                    done = false,
                    orderIndex = (latest?.orderIndex ?: -1) + 1,
                    note = null,
                    rpe = null,
                ),
            )
            touchSession(dateEpochDay)
        }
    }

    /** 从动作库加入一个动作：默认追加 3 组空行（0kg × 0 次，未完成）。 */
    suspend fun addExerciseSets(
        dateEpochDay: Long,
        exerciseId: Long,
        exerciseName: String,
        count: Int = DEFAULT_START_SETS,
    ) = withContext(Dispatchers.IO) {
        if (count !in 1..MAX_BATCH_SETS) return@withContext
        database.withTransaction {
            ensureMeta(dateEpochDay, exerciseId)
            val latest = dao.latestSet(dateEpochDay, exerciseId)
            val startIndex = (latest?.orderIndex ?: -1) + 1
            val resolvedName = latest?.exerciseName ?: exerciseName
            dao.insertAll(
                List(count) { offset ->
                    WorkoutSetEntity(
                        date = dateEpochDay,
                        exerciseId = exerciseId,
                        exerciseName = resolvedName,
                        setType = SetType.DEFAULT,
                        weightKg = 0.0,
                        reps = 0,
                        done = false,
                        orderIndex = startIndex + offset,
                        note = null,
                        rpe = null,
                    )
                },
            )
            touchSession(dateEpochDay)
        }
    }

    suspend fun deleteSet(id: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val target = dao.getById(id) ?: return@withTransaction
            dao.deleteById(id)
            // 删除后把同一动作剩余组的 orderIndex 重排为 0..n-1，容量和组序号随 Flow 立即刷新。
            val remaining = dao.getSetsForExercise(target.date, target.exerciseId)
            remaining.forEachIndexed { index, set ->
                if (set.orderIndex != index) dao.updateOrderIndex(set.id, index)
            }
            touchSession(target.date)
        }
    }

    suspend fun deleteExerciseSets(dateEpochDay: Long, exerciseId: Long) =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                dao.deleteForExercise(dateEpochDay, exerciseId)
                metaDao.delete(dateEpochDay, exerciseId)
                touchSession(dateEpochDay)
            }
        }

    suspend fun updateSetType(id: Long, setType: SetType) = withContext(Dispatchers.IO) {
        val target = dao.getById(id) ?: return@withContext
        dao.updateSetType(id, setType)
        touchSession(target.date)
    }

    suspend fun updateSetDone(id: Long, done: Boolean) = withContext(Dispatchers.IO) {
        val target = dao.getById(id) ?: return@withContext
        dao.updateDone(id, done)
        touchSession(target.date)
    }

    suspend fun updateSetWeight(id: Long, weightKg: Double) = withContext(Dispatchers.IO) {
        if (weightKg.isFinite() && weightKg >= 0.0) {
            val target = dao.getById(id) ?: return@withContext
            dao.updateWeight(id, weightKg)
            touchSession(target.date)
        }
    }

    suspend fun updateSetReps(id: Long, reps: Int) = withContext(Dispatchers.IO) {
        if (reps >= 0) {
            val target = dao.getById(id) ?: return@withContext
            dao.updateReps(id, reps)
            touchSession(target.date)
        }
    }

    suspend fun updateSetNote(id: Long, note: String?) = withContext(Dispatchers.IO) {
        val target = dao.getById(id) ?: return@withContext
        dao.updateNote(id, note?.trim()?.takeIf { it.isNotEmpty() })
        touchSession(target.date)
    }

    suspend fun updateSetRpe(id: Long, rpe: Float?) = withContext(Dispatchers.IO) {
        if (rpe == null || (rpe.isFinite() && rpe >= 0f && rpe <= 10f)) {
            val target = dao.getById(id) ?: return@withContext
            dao.updateRpe(id, rpe)
            touchSession(target.date)
        }
    }

    /** 复制一组（重量、次数、组类型），插入到原组的下一行；完成状态、备注和 RPE 不带过去。 */
    suspend fun duplicateSet(setId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val original = dao.getById(setId) ?: return@withTransaction
            dao.shiftOrderIndexAfter(original.date, original.exerciseId, original.orderIndex)
            dao.insert(
                WorkoutSetEntity(
                    date = original.date,
                    exerciseId = original.exerciseId,
                    exerciseName = original.exerciseName,
                    setType = original.setType,
                    weightKg = original.weightKg,
                    reps = original.reps,
                    done = false,
                    orderIndex = original.orderIndex + 1,
                    note = null,
                    rpe = null,
                ),
            )
            touchSession(original.date)
        }
    }

    /** 用一个动作当天的全部新默认组替换旧组（批量填充）。 */
    suspend fun replaceExerciseSets(
        dateEpochDay: Long,
        exerciseId: Long,
        exerciseName: String,
        count: Int,
        weightKg: Double,
        reps: Int,
    ) = withContext(Dispatchers.IO) {
        if (count !in 1..MAX_BATCH_SETS || !weightKg.isFinite() || weightKg < 0.0 || reps < 0) {
            return@withContext
        }
        database.withTransaction {
            ensureMeta(dateEpochDay, exerciseId)
            dao.deleteForExercise(dateEpochDay, exerciseId)
            dao.insertAll(
                List(count) { index ->
                    WorkoutSetEntity(
                        date = dateEpochDay,
                        exerciseId = exerciseId,
                        exerciseName = exerciseName,
                        setType = SetType.DEFAULT,
                        weightKg = weightKg,
                        reps = reps,
                        done = false,
                        orderIndex = index,
                        note = null,
                        rpe = null,
                    )
                },
            )
            touchSession(dateEpochDay)
        }
    }

    suspend fun updateGroupRestSeconds(
        dateEpochDay: Long,
        exerciseId: Long,
        restSeconds: Int?,
    ) = withContext(Dispatchers.IO) {
        val normalized = restSeconds?.coerceIn(1, 3600)
        database.withTransaction {
            ensureMeta(dateEpochDay, exerciseId)
            val meta = metaDao.get(dateEpochDay, exerciseId) ?: return@withTransaction
            metaDao.upsert(meta.copy(restSeconds = normalized))
        }
    }

    suspend fun updateGroupRecordType(
        dateEpochDay: Long,
        exerciseId: Long,
        recordType: ExerciseRecordType,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            ensureMeta(dateEpochDay, exerciseId)
            val meta = metaDao.get(dateEpochDay, exerciseId) ?: return@withTransaction
            metaDao.upsert(meta.copy(recordType = recordType))
        }
    }

    suspend fun reorderExerciseGroups(dateEpochDay: Long, orderedExerciseIds: List<Long>) =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                orderedExerciseIds.forEachIndexed { index, exerciseId ->
                    val existing = metaDao.get(dateEpochDay, exerciseId)
                    metaDao.upsert(
                        (existing ?: ExerciseDaySettingEntity(dateEpochDay, exerciseId))
                            .copy(orderIndex = index),
                    )
                }
            }
        }

    /** 保存某天全部动作卡片的统一拖拽顺序（计划条目与未入计划的实际动作共用）。 */
    suspend fun replaceDayActionOrder(
        dateEpochDay: Long,
        orderedActionKeys: List<String>,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            dayActionOrderDao.deleteForDate(dateEpochDay)
            if (orderedActionKeys.isNotEmpty()) {
                dayActionOrderDao.insertAll(
                    orderedActionKeys.distinct().mapIndexed { index, key ->
                        DayActionOrderEntity(
                            date = dateEpochDay,
                            actionKey = key,
                            sortOrder = index,
                        )
                    },
                )
            }
        }
    }

    /**
     * 用新动作替换当天某个动作的全部组：
     * 保留每组重量、次数、组类型、完成状态等；若新动作当天已有组则追加到其后。
     * 动作级设置（专属休息、记录类型、卡片顺序）一起迁移到新动作。
     */
    suspend fun replaceExercise(
        dateEpochDay: Long,
        oldExerciseId: Long,
        newExerciseId: Long,
        newExerciseName: String,
    ) = withContext(Dispatchers.IO) {
        if (oldExerciseId == newExerciseId) return@withContext
        database.withTransaction {
            val oldMeta = metaDao.get(dateEpochDay, oldExerciseId)
            val targetMeta = metaDao.get(dateEpochDay, newExerciseId)
            val targetMaxOrder = dao.maxSetOrderIndex(dateEpochDay, newExerciseId)
            val offset = targetMaxOrder + 1
            val moved = dao.reassignExercise(
                date = dateEpochDay,
                oldExerciseId = oldExerciseId,
                newExerciseId = newExerciseId,
                newExerciseName = newExerciseName,
                orderOffset = offset,
            )
            if (moved > 0) {
                if (targetMeta == null) {
                    val newOrder = oldMeta?.orderIndex ?: (metaDao.maxOrderIndex(dateEpochDay) + 1)
                    metaDao.delete(dateEpochDay, oldExerciseId)
                    metaDao.upsert(
                        ExerciseDaySettingEntity(
                            date = dateEpochDay,
                            exerciseId = newExerciseId,
                            restSeconds = oldMeta?.restSeconds,
                            recordType = oldMeta?.recordType ?: ExerciseRecordType.WEIGHT_REPS,
                            orderIndex = newOrder,
                        ),
                    )
                } else {
                    metaDao.delete(dateEpochDay, oldExerciseId)
                }
                touchSession(dateEpochDay)
            }
        }
    }

    private companion object {
        const val DEFAULT_START_SETS = 3
        const val MAX_BATCH_SETS = 50
    }
}
