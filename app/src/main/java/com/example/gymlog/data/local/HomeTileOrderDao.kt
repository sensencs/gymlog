package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HomeTileOrderDao {
    @Query("SELECT * FROM home_tile_order ORDER BY position ASC")
    abstract fun observeAll(): Flow<List<HomeTileOrderEntity>>

    @Query("SELECT * FROM home_tile_order ORDER BY position ASC")
    abstract suspend fun getAll(): List<HomeTileOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertAll(rows: List<HomeTileOrderEntity>)

    @Query("DELETE FROM home_tile_order")
    protected abstract suspend fun clear()

    /** 全量替换排序配置，保证 position 连续且不残留旧磁贴。 */
    @Transaction
    open suspend fun replaceAll(rows: List<HomeTileOrderEntity>) {
        clear()
        insertAll(rows)
    }
}
