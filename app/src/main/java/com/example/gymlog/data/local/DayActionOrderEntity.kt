package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 某天动作卡片（计划条目或未入计划的训练动作）的统一拖拽展示顺序。
 * actionKey 与 CalendarDayAction.key 一致：plan-<entryId> / actual-<exerciseId>。
 */
@Entity(
    tableName = "day_action_order",
    primaryKeys = ["date", "actionKey"],
)
data class DayActionOrderEntity(
    val date: Long,
    val actionKey: String,
    val sortOrder: Int,
)

@Dao
interface DayActionOrderDao {
    @Query("SELECT * FROM day_action_order ORDER BY date ASC, sortOrder ASC")
    fun observeAll(): Flow<List<DayActionOrderEntity>>

    @Query("DELETE FROM day_action_order WHERE date = :date")
    suspend fun deleteForDate(date: Long)

    @Query("SELECT * FROM day_action_order WHERE date = :date ORDER BY sortOrder ASC")
    suspend fun getForDate(date: Long): List<DayActionOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<DayActionOrderEntity>)
}
