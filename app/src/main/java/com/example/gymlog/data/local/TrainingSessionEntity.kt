package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 当天训练计时会话状态（一天一条）。
 * snapshotJson 保存进入本次会话前当天训练数据的快照，用于“放弃训练”回滚；
 * 完成保存后清空快照并保留 Finished 状态 / 用时。
 */
@Entity(tableName = "training_session")
data class TrainingSessionEntity(
    @PrimaryKey val date: Long,
    val state: String,
    val startTime: Long,
    val elapsedSeconds: Int = 0,
    val runningSince: Long? = null,
    val snapshotJson: String? = null,
)

@Dao
interface TrainingSessionDao {
    @Query("SELECT * FROM training_session WHERE date = :date LIMIT 1")
    suspend fun get(date: Long): TrainingSessionEntity?

    @Query("SELECT * FROM training_session ORDER BY date DESC")
    fun observeAll(): Flow<List<TrainingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrainingSessionEntity)

    @Query("DELETE FROM training_session WHERE date = :date")
    suspend fun delete(date: Long)
}
