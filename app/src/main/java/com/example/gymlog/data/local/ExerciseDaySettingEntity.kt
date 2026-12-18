package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

enum class ExerciseRecordType {
    WEIGHT_REPS,
    REPS_ONLY,
    BODYWEIGHT,
}

/**
 * 某一天某个动作的专属设置：
 * - restSeconds 为空时使用设置页全局默认休息时长
 * - recordType 仅影响录入/展示模式，不改动已有组的重量数据
 * - orderIndex 是动作卡片在当天训练页的展示顺序
 */
@Entity(
    tableName = "exercise_day_settings",
    primaryKeys = ["date", "exerciseId"],
)
data class ExerciseDaySettingEntity(
    val date: Long,
    val exerciseId: Long,
    val restSeconds: Int? = null,
    val recordType: ExerciseRecordType = ExerciseRecordType.WEIGHT_REPS,
    val orderIndex: Int = 0,
)

@Dao
interface ExerciseDaySettingDao {
    @Query("SELECT * FROM exercise_day_settings")
    fun observeAll(): Flow<List<ExerciseDaySettingEntity>>

    @Query("SELECT * FROM exercise_day_settings WHERE date = :date AND exerciseId = :exerciseId")
    suspend fun get(date: Long, exerciseId: Long): ExerciseDaySettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: ExerciseDaySettingEntity)

    @Query("DELETE FROM exercise_day_settings WHERE date = :date AND exerciseId = :exerciseId")
    suspend fun delete(date: Long, exerciseId: Long)

    @Query("SELECT * FROM exercise_day_settings WHERE date = :date")
    suspend fun getForDate(date: Long): List<ExerciseDaySettingEntity>

    @Query("DELETE FROM exercise_day_settings WHERE date = :date")
    suspend fun deleteForDate(date: Long)

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM exercise_day_settings WHERE date = :date")
    suspend fun maxOrderIndex(date: Long): Int
}
