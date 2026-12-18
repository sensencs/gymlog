package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AchievementEventDao {
    @Query(
        "SELECT COALESCE((SELECT count FROM achievement_event_counter WHERE eventKey = :eventKey), 0)",
    )
    abstract fun observeCount(eventKey: String): Flow<Int>

    @Query("SELECT * FROM achievement_event_counter")
    abstract suspend fun getAll(): List<AchievementEventEntity>

    @Query("SELECT * FROM achievement_event_counter WHERE eventKey = :eventKey LIMIT 1")
    protected abstract suspend fun getByKey(eventKey: String): AchievementEventEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIgnore(entity: AchievementEventEntity): Long

    @Query("UPDATE achievement_event_counter SET count = :count, lastAt = :lastAt WHERE eventKey = :eventKey")
    protected abstract suspend fun updateByKey(eventKey: String, count: Int, lastAt: Long): Int

    /** 事务内自增计数；首次写入 count=1，之后每次 +1，避免 UPSERT 对旧 SQLite 版本的依赖。 */
    @Transaction
    open suspend fun increment(eventKey: String, at: Long): Int {
        val existing = getByKey(eventKey)
        if (existing == null) {
            insertIgnore(AchievementEventEntity(eventKey = eventKey, count = 1, lastAt = at))
            return 1
        }
        val next = existing.count + 1
        updateByKey(eventKey, next, at)
        return next
    }
}
