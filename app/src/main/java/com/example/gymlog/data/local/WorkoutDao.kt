package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_sets ORDER BY date ASC, id ASC")
    fun observeAll(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY date ASC, id ASC")
    suspend fun getAll(): List<WorkoutSetEntity>

    @Insert
    suspend fun insert(set: WorkoutSetEntity): Long

    @Insert
    suspend fun insertAll(sets: List<WorkoutSetEntity>)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM workout_sets WHERE date = :date AND exerciseId = :exerciseId")
    suspend fun deleteForExercise(date: Long, exerciseId: Long)

    @Query("UPDATE workout_sets SET setType = :setType WHERE id = :id")
    suspend fun updateSetType(id: Long, setType: SetType)

    @Query("UPDATE workout_sets SET done = :done WHERE id = :id")
    suspend fun updateDone(id: Long, done: Boolean)

    @Query("UPDATE workout_sets SET weightKg = :weightKg WHERE id = :id")
    suspend fun updateWeight(id: Long, weightKg: Double)

    @Query("UPDATE workout_sets SET reps = :reps WHERE id = :id")
    suspend fun updateReps(id: Long, reps: Int)

    @Query("UPDATE workout_sets SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    @Query(
        "SELECT * FROM workout_sets WHERE date = :date AND exerciseId = :exerciseId " +
            "ORDER BY orderIndex DESC, id DESC LIMIT 1",
    )
    suspend fun latestSet(date: Long, exerciseId: Long): WorkoutSetEntity?
}
