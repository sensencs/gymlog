package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseAliasDao {
    @Query("SELECT * FROM exercise_alias ORDER BY aliasName ASC")
    fun observeAll(): Flow<List<ExerciseAliasEntity>>

    @Query(
        "SELECT * FROM exercise_alias WHERE exerciseId = :exerciseId " +
            "ORDER BY isPrimary DESC, aliasName ASC",
    )
    fun observeByExercise(exerciseId: Long): Flow<List<ExerciseAliasEntity>>

    @Query("SELECT * FROM exercise_alias WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): ExerciseAliasEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alias: ExerciseAliasEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(aliases: List<ExerciseAliasEntity>): List<Long>

    @Query("UPDATE exercise_alias SET exerciseId = :exerciseId WHERE id = :id")
    suspend fun setExerciseId(id: Long, exerciseId: Long?)

    @Query("UPDATE exercise_alias SET exerciseId = NULL WHERE exerciseId IS NOT NULL")
    suspend fun clearAllExerciseLinks()

    @Query("SELECT * FROM exercise_alias WHERE exerciseId IS NULL ORDER BY id ASC")
    suspend fun getUnresolved(): List<ExerciseAliasEntity>

    @Query("DELETE FROM exercise_alias WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM exercise_alias")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM exercise_alias WHERE exerciseId IS NOT NULL")
    suspend fun countLinked(): Int
}
