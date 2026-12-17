package com.example.gymlog.data

import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

class WorkoutSessionRepository(private val database: GymLogDatabase) {
    private val dao = database.workoutSessionDao()

    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeAll()

    suspend fun get(date: Long): WorkoutSessionEntity? = dao.get(date)

    suspend fun touch(date: Long, now: Long = System.currentTimeMillis()) = dao.touch(date, now)
}
