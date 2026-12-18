package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** 实际有氧运动记录；date 为 LocalDate.toEpochDay()。 */
@Entity(
    tableName = "aerobic_record",
    indices = [Index("date")],
)
data class AerobicRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: Long,
    val type: String,
    val durationMinutes: Int,
    val calories: Int? = null,
    val distanceKm: Double? = null,
    val note: String? = null,
)

@Dao
interface AerobicRecordDao {
    @Query("SELECT * FROM aerobic_record ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<AerobicRecordEntity>>

    @Query(
        "SELECT * FROM aerobic_record WHERE date BETWEEN :startDate AND :endDate " +
            "ORDER BY date ASC, id ASC",
    )
    fun observeRange(startDate: Long, endDate: Long): Flow<List<AerobicRecordEntity>>

    @Query("SELECT * FROM aerobic_record WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, id ASC")
    suspend fun getRange(startDate: Long, endDate: Long): List<AerobicRecordEntity>

    @Query("SELECT * FROM aerobic_record WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AerobicRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AerobicRecordEntity): Long

    @Query("DELETE FROM aerobic_record WHERE id = :id")
    suspend fun deleteById(id: Long)
}
