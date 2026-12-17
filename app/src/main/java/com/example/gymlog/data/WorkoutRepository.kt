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

    /** 为同一动作追加一行默认组；沿用该动作当天上一组的重量和次数。 */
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
                    reps = latest?.reps ?: DEFAULT_REPS,
                    note = null,
                    orderIndex = (latest?.orderIndex ?: -1) + 1,
                    completed = false,
                ),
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

    suspend fun updateSetCompleted(id: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        dao.updateCompleted(id, completed)
    }

    suspend fun updateSetValues(
        id: Long,
        weightKg: Double,
        reps: Int,
        note: String?,
    ) = withContext(Dispatchers.IO) {
        if (weightKg.isFinite() && weightKg >= 0.0 && reps > 0) {
            dao.updateSetValues(
                id = id,
                weightKg = weightKg,
                reps = reps,
                note = note?.trim()?.takeIf { it.isNotEmpty() },
            )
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
        if (count !in 1..MAX_BATCH_SETS || !weightKg.isFinite() || weightKg < 0.0 || reps <= 0) {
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
                        note = null,
                        orderIndex = index,
                        completed = false,
                    )
                },
            )
        }
    }

    private companion object {
        const val DEFAULT_REPS = 10
        const val MAX_BATCH_SETS = 50
    }
}
