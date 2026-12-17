package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.StatsFocusExerciseEntity
import com.example.gymlog.domain.repository.StatsFocusRepository
import kotlinx.coroutines.flow.Flow

class RoomStatsFocusRepository(private val database: GymLogDatabase) : StatsFocusRepository {
    private val dao = database.statsFocusExerciseDao()

    override fun observeFocusExerciseIds(): Flow<List<Long>> = dao.observeAll()

    override suspend fun addFocusExercise(exerciseId: Long) {
        database.withTransaction {
            val existing = dao.getAll()
            if (existing.any { it.exerciseId == exerciseId }) return@withTransaction
            dao.upsert(
                StatsFocusExerciseEntity(
                    exerciseId = exerciseId,
                    sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                ),
            )
        }
    }

    override suspend fun removeFocusExercise(exerciseId: Long) {
        database.withTransaction {
            dao.delete(exerciseId)
        }
    }

    override suspend fun replaceFocusExercises(exerciseIds: List<Long>) {
        database.withTransaction {
            dao.clear()
            exerciseIds.distinct().forEachIndexed { index, exerciseId ->
                dao.upsert(StatsFocusExerciseEntity(exerciseId = exerciseId, sortOrder = index))
            }
        }
    }
}
