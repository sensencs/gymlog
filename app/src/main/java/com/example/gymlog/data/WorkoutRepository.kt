package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WorkoutRepository(private val database: GymLogDatabase) {
    private val dao = database.workoutDao()

    val records: Flow<List<WorkoutSetEntity>> = dao.observeAll()

    suspend fun getAllForExport(): List<WorkoutSetEntity> = dao.getAll()

    /** 为同一动作追加一行默认组，复制当天该动作上一组的重量和次数。 */
    suspend fun addDefaultSet(
        dateEpochDay: Long,
        exerciseId: Long,
        exerciseName: String,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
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
                ),
            )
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
                    )
                },
            )
        }
    }

    suspend fun deleteSet(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun deleteExerciseSets(dateEpochDay: Long, exerciseId: Long) =
        withContext(Dispatchers.IO) {
            dao.deleteForExercise(dateEpochDay, exerciseId)
        }

    suspend fun updateSetType(id: Long, setType: SetType) = withContext(Dispatchers.IO) {
        dao.updateSetType(id, setType)
    }

    suspend fun updateSetDone(id: Long, done: Boolean) = withContext(Dispatchers.IO) {
        dao.updateDone(id, done)
    }

    suspend fun updateSetWeight(id: Long, weightKg: Double) = withContext(Dispatchers.IO) {
        if (weightKg.isFinite() && weightKg >= 0.0) dao.updateWeight(id, weightKg)
    }

    suspend fun updateSetReps(id: Long, reps: Int) = withContext(Dispatchers.IO) {
        if (reps >= 0) dao.updateReps(id, reps)
    }

    suspend fun updateSetNote(id: Long, note: String?) = withContext(Dispatchers.IO) {
        dao.updateNote(id, note?.trim()?.takeIf { it.isNotEmpty() })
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
                    )
                },
            )
        }
    }

    private companion object {
        const val DEFAULT_START_SETS = 3
        const val MAX_BATCH_SETS = 50
    }
}
