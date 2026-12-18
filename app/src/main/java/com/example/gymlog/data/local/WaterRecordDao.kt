package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.gymlog.domain.model.WaterDailyTotal
import com.example.gymlog.domain.model.WaterRangeSummary
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WaterRecordDao {
    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_record WHERE date = :date")
    abstract fun observeDayTotal(date: Long): Flow<Int>

    @Query(
        """
        SELECT date AS date, amountMl AS amountMl
        FROM water_record
        WHERE date BETWEEN :startDate AND :endDate
        ORDER BY date ASC
        """,
    )
    abstract fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<WaterDailyTotal>>

    @Query(
        """
        SELECT COALESCE(SUM(amountMl), 0) AS totalMl,
            COUNT(DISTINCT date) AS recordedDays
        FROM water_record
        WHERE date BETWEEN :startDate AND :endDate
        """,
    )
    abstract fun observeRangeSummary(startDate: Long, endDate: Long): Flow<WaterRangeSummary>

    @Query("SELECT * FROM water_record WHERE date = :date LIMIT 1")
    protected abstract suspend fun getByDate(date: Long): WaterRecordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIgnore(record: WaterRecordEntity): Long

    @Query("UPDATE water_record SET amountMl = :amountMl, timestamp = :timestamp WHERE date = :date")
    protected abstract suspend fun updateByDate(date: Long, amountMl: Int, timestamp: Long?): Int

    @Query("DELETE FROM water_record WHERE date = :date")
    protected abstract suspend fun deleteByDate(date: Long): Int

    /** 单日累计增减；减少超过当前值时钳制为 0 并移除当天记录，不产生负数记录。 */
    @Transaction
    open suspend fun adjustDayTotal(date: Long, deltaMl: Int, timestamp: Long?): Int {
        val current = getByDate(date)?.amountMl ?: 0
        return setDayTotalInternal(date, (current + deltaMl).coerceAtLeast(0), timestamp)
    }

    @Transaction
    open suspend fun setDayTotal(date: Long, totalMl: Int, timestamp: Long?): Int =
        setDayTotalInternal(date, totalMl.coerceAtLeast(0), timestamp)

    private suspend fun setDayTotalInternal(date: Long, totalMl: Int, timestamp: Long?): Int {
        if (totalMl <= 0) {
            deleteByDate(date)
            return 0
        }
        val existing = getByDate(date)
        if (existing == null) {
            insertIgnore(
                WaterRecordEntity(
                    date = date,
                    amountMl = totalMl,
                    timestamp = timestamp,
                ),
            )
        } else {
            updateByDate(date, totalMl, timestamp)
        }
        return totalMl
    }
}
