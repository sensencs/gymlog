package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** 某一天的训练标题；没有记录时界面使用日期作为默认标题。 */
@Entity(tableName = "day_titles")
data class DayTitleEntity(
    @PrimaryKey val date: Long,
    val title: String,
)

@Dao
interface DayTitleDao {
    @Query("SELECT * FROM day_titles")
    fun observeAll(): Flow<List<DayTitleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(title: DayTitleEntity)

    @Query("DELETE FROM day_titles WHERE date = :date")
    suspend fun deleteByDate(date: Long)

    @Query("SELECT * FROM day_titles WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: Long): DayTitleEntity?
}
