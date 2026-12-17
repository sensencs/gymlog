package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "stats_focus_exercise")
data class StatsFocusExerciseEntity(
    @PrimaryKey val exerciseId: Long,
    val sortOrder: Int,
)

@Dao
interface StatsFocusExerciseDao {
    @Query("SELECT exerciseId FROM stats_focus_exercise ORDER BY sortOrder ASC, exerciseId ASC")
    fun observeAll(): Flow<List<Long>>

    @Query("SELECT * FROM stats_focus_exercise ORDER BY sortOrder ASC, exerciseId ASC")
    suspend fun getAll(): List<StatsFocusExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StatsFocusExerciseEntity)

    @Query("DELETE FROM stats_focus_exercise WHERE exerciseId = :exerciseId")
    suspend fun delete(exerciseId: Long)

    @Query("DELETE FROM stats_focus_exercise")
    suspend fun clear()
}
