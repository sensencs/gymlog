package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AiConfigDao {
    @Query("SELECT * FROM ai_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<AiConfigEntity?>

    @Query("SELECT * FROM ai_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): AiConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: AiConfigEntity)
}
