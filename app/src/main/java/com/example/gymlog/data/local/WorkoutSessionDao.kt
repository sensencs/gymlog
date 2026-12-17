package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_session ORDER BY date DESC")
    fun observeAll(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_session WHERE date = :date LIMIT 1")
    suspend fun get(date: Long): WorkoutSessionEntity?

    @Query(
        """
        INSERT INTO workout_session (`date`, `startedAt`, `lastActivityAt`)
        VALUES (:date, :now, :now)
        ON CONFLICT(`date`) DO UPDATE SET `lastActivityAt` = excluded.`lastActivityAt`
        """,
    )
    suspend fun touch(date: Long, now: Long)
}
