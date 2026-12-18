package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** 统计分类显示偏好；仅控制统计页入口，不关联/删除任何业务表数据。 */
@Entity(tableName = "stats_category_setting")
data class StatsCategorySettingEntity(
    @PrimaryKey val mode: String,
    val sortOrder: Int,
    val isVisible: Boolean = true,
)

@Dao
interface StatsCategorySettingDao {
    @Query("SELECT * FROM stats_category_setting ORDER BY sortOrder ASC, mode ASC")
    fun observeAll(): Flow<List<StatsCategorySettingEntity>>

    @Query("SELECT * FROM stats_category_setting ORDER BY sortOrder ASC, mode ASC")
    suspend fun getAll(): List<StatsCategorySettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<StatsCategorySettingEntity>)
}
