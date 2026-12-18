package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "weight_record",
    indices = [Index("date")],
)
data class WeightRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val weightKg: Double,
    val note: String? = null,
)

data class WeightDailyAggregateRow(
    val date: String,
    val averageWeightKg: Double,
    val entriesCount: Int,
)

@Dao
interface WeightRecordDao {
    @Query("SELECT * FROM weight_record ORDER BY date ASC, id ASC")
    fun observeAll(): Flow<List<WeightRecordEntity>>

    @Query(
        "SELECT * FROM weight_record WHERE date BETWEEN :startDate AND :endDate " +
            "ORDER BY date ASC, id ASC",
    )
    fun observeRange(startDate: String, endDate: String): Flow<List<WeightRecordEntity>>

    @Query("SELECT * FROM weight_record WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WeightRecordEntity?

    @Query(
        "SELECT * FROM weight_record WHERE date BETWEEN :startDate AND :endDate " +
            "ORDER BY date ASC, id ASC",
    )
    suspend fun getRange(startDate: String, endDate: String): List<WeightRecordEntity>

    @Query("SELECT * FROM weight_record ORDER BY date DESC, id DESC LIMIT 1")
    suspend fun getLatest(): WeightRecordEntity?

    @Query("SELECT * FROM weight_record ORDER BY date DESC, id DESC LIMIT 1")
    fun observeLatest(): Flow<WeightRecordEntity?>

    @Query(
        """
        SELECT date AS date,
            AVG(weightKg) AS averageWeightKg,
            COUNT(*) AS entriesCount
        FROM weight_record
        GROUP BY date
        ORDER BY date ASC
        """,
    )
    fun observeDailyAggregates(): Flow<List<WeightDailyAggregateRow>>

    @Query(
        """
        SELECT date AS date,
            AVG(weightKg) AS averageWeightKg,
            COUNT(*) AS entriesCount
        FROM weight_record
        WHERE date BETWEEN :startDate AND :endDate
        GROUP BY date
        ORDER BY date ASC
        """,
    )
    fun observeDailyAggregates(
        startDate: String,
        endDate: String,
    ): Flow<List<WeightDailyAggregateRow>>

    @Query(
        """
        SELECT date AS date,
            AVG(weightKg) AS averageWeightKg,
            COUNT(*) AS entriesCount
        FROM weight_record
        WHERE date BETWEEN :startDate AND :endDate
        GROUP BY date
        ORDER BY date ASC
        """,
    )
    suspend fun getDailyAggregates(
        startDate: String,
        endDate: String,
    ): List<WeightDailyAggregateRow>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: WeightRecordEntity): Long

    @Update
    suspend fun update(record: WeightRecordEntity)

    @Query("DELETE FROM weight_record WHERE id = :id")
    suspend fun deleteById(id: Long)
}
