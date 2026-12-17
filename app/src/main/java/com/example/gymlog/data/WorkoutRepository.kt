package com.example.gymlog.data

import com.example.gymlog.data.local.WorkoutDao
import com.example.gymlog.data.local.WorkoutEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WorkoutRepository(private val dao: WorkoutDao) {
    val records: Flow<List<WorkoutEntity>> = dao.observeAll()

    suspend fun getAllForExport(): List<WorkoutEntity> = dao.getAll()

    suspend fun addWorkout(workout: WorkoutEntity) = withContext(Dispatchers.IO) {
        dao.insert(workout)
    }

    suspend fun deleteWorkout(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }
}
