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

    @Query("SELECT COUNT(*) FROM workout_sets")
    suspend fun count(): Int

    @Query("DELETE FROM workout_sets")
    suspend fun deleteAll()

    @Query("DELETE FROM workout_sets WHERE date = :date AND exerciseId = :exerciseId")
    suspend fun deleteForExercise(date: Long, exerciseId: Long)

    @Query("DELETE FROM workout_sets WHERE date = :date")
    suspend fun deleteForDate(date: Long)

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

    @Query("UPDATE workout_sets SET rpe = :rpe WHERE id = :id")
    suspend fun updateRpe(id: Long, rpe: Float?)

    @Query("UPDATE workout_sets SET orderIndex = :orderIndex WHERE id = :id")
    suspend fun updateOrderIndex(id: Long, orderIndex: Int)

    @Query(
        "SELECT * FROM workout_sets WHERE date = :date AND exerciseId = :exerciseId " +
            "ORDER BY orderIndex ASC, id ASC",
    )
    suspend fun getSetsForExercise(date: Long, exerciseId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE date = :date ORDER BY exerciseId ASC, orderIndex ASC, id ASC")
    suspend fun getForDate(date: Long): List<WorkoutSetEntity>

    @Query("SELECT DISTINCT date FROM workout_sets ORDER BY date ASC")
    suspend fun getDistinctDates(): List<Long>

    @Query("SELECT * FROM workout_sets WHERE id = :id")
    suspend fun getById(id: Long): WorkoutSetEntity?

    @Query(
        "UPDATE workout_sets SET orderIndex = orderIndex + 1 " +
            "WHERE date = :date AND exerciseId = :exerciseId AND orderIndex > :orderIndex",
    )
    suspend fun shiftOrderIndexAfter(date: Long, exerciseId: Long, orderIndex: Int)

    @Query(
        "SELECT COALESCE(MAX(orderIndex), -1) FROM workout_sets " +
            "WHERE date = :date AND exerciseId = :exerciseId",
    )
    suspend fun maxSetOrderIndex(date: Long, exerciseId: Long): Int

    @Query(
        "UPDATE workout_sets SET exerciseId = :newExerciseId, exerciseName = :newExerciseName, " +
            "orderIndex = orderIndex + :orderOffset WHERE date = :date AND exerciseId = :oldExerciseId",
    )
    suspend fun reassignExercise(
        date: Long,
        oldExerciseId: Long,
        newExerciseId: Long,
        newExerciseName: String,
        orderOffset: Int,
    ): Int

    @Query(
        "SELECT * FROM workout_sets WHERE date = :date AND exerciseId = :exerciseId " +
            "ORDER BY orderIndex DESC, id DESC LIMIT 1",
    )
    suspend fun latestSet(date: Long, exerciseId: Long): WorkoutSetEntity?
}
