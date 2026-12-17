package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DietRecordDao {
    @Query(
        """
        SELECT * FROM diet_record
        ORDER BY date DESC,
            CASE mealType
                WHEN 'BREAKFAST' THEN 0
                WHEN 'LUNCH' THEN 1
                WHEN 'DINNER' THEN 2
                WHEN 'SNACK' THEN 3
                ELSE 4
            END,
            id ASC
        """,
    )
    fun observeAll(): Flow<List<DietRecordEntity>>

    @Query(
        """
        SELECT * FROM diet_record
        WHERE date = :date
        ORDER BY
            CASE mealType
                WHEN 'BREAKFAST' THEN 0
                WHEN 'LUNCH' THEN 1
                WHEN 'DINNER' THEN 2
                WHEN 'SNACK' THEN 3
                ELSE 4
            END,
            id ASC
        """,
    )
    fun observeByDate(date: Long): Flow<List<DietRecordEntity>>

    @Query("SELECT * FROM diet_record WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DietRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: DietRecordEntity): Long

    @Update
    suspend fun update(record: DietRecordEntity)

    @Query("DELETE FROM diet_record WHERE id = :id")
    suspend fun deleteById(id: Long)
}
