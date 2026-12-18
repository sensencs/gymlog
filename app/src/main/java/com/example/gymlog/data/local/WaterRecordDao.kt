package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gymlog.domain.model.WaterRangeSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterRecordDao {
    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_record WHERE date = :date")
    fun observeDayTotal(date: Long): Flow<Int>

    @Query(
        """
        SELECT COALESCE(SUM(amountMl), 0) AS totalMl,
            COUNT(DISTINCT date) AS recordedDays
        FROM water_record
        WHERE date BETWEEN :startDate AND :endDate
        """,
    )
    fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary>

    @Insert
    suspend fun insert(record: WaterRecordEntity): Long
}
