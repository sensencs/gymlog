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

@Entity(tableName = "training_plans")
data class TrainingPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sourceFileName: String,
    val importedAt: Long = System.currentTimeMillis(),
    val startDate: Long,
    val totalWeeks: Int? = null,
    val notes: String? = null,
)

@Entity(
    tableName = "plan_entries",
    indices = [Index("planId"), Index("workoutDate")],
)
data class PlanEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long = 0,
    val planName: String = "",
    val workoutDate: Long,
    val weekNumber: Int? = null,
    val weekday: Int? = null,
    val exerciseName: String,
    val targetSets: Int? = null,
    val targetReps: Int? = null,
    val targetRepsMax: Int? = null,
    val targetDurationSeconds: Int? = null,
    val targetDistanceMeters: Int? = null,
    val targetRaw: String? = null,
    val targetWeightText: String? = null,
    val targetWeightKg: Double? = null,
    val notes: String? = null,
    val completed: Boolean = false,
    val itemOrder: Int = 0,
    /** 自动/手动匹配到的本地动作库 id；未匹配为 null。 */
    val exerciseId: Long? = null,
)

@Entity(tableName = "exercise_alias_mappings")
data class ExerciseAliasMappingEntity(
    @PrimaryKey val aliasKey: String,
    val aliasName: String,
    val exerciseId: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "plan_days",
    primaryKeys = ["planId", "date"],
    indices = [Index("date")],
)
data class PlanDayEntity(
    val planId: Long,
    val planName: String,
    val date: Long,
    val weekNumber: Int? = null,
    val weekday: Int? = null,
    val focus: String? = null,
    val notes: String? = null,
)

@Entity(tableName = "rest_days")
data class RestDayEntity(
    @PrimaryKey val date: Long,
    val reason: String,
    val colorHex: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface TrainingPlanDao {
    @Query("SELECT * FROM training_plans ORDER BY importedAt DESC, id DESC")
    fun observeAllPlans(): Flow<List<TrainingPlanEntity>>

    @Insert
    suspend fun insertPlan(plan: TrainingPlanEntity): Long

    @Insert
    suspend fun insertEntries(entries: List<PlanEntryEntity>)

    @Insert
    suspend fun insertDays(days: List<PlanDayEntity>)

    @Query("SELECT * FROM plan_entries ORDER BY workoutDate ASC, planId ASC, itemOrder ASC, id ASC")
    fun observeAllEntries(): Flow<List<PlanEntryEntity>>

    @Query("SELECT * FROM plan_days ORDER BY date ASC, planId ASC")
    fun observeAllDays(): Flow<List<PlanDayEntity>>

    @Query("SELECT * FROM plan_entries WHERE workoutDate = :date ORDER BY planId ASC, itemOrder ASC, id ASC")
    suspend fun getEntriesForDate(date: Long): List<PlanEntryEntity>

    @Query("SELECT * FROM plan_days WHERE date = :date ORDER BY planId ASC")
    suspend fun getDaysForDate(date: Long): List<PlanDayEntity>

    @Query("DELETE FROM plan_entries WHERE workoutDate = :date")
    suspend fun deleteEntriesForDate(date: Long)

    @Query("DELETE FROM plan_days WHERE date = :date")
    suspend fun deleteDaysForDate(date: Long)

    @Query("DELETE FROM plan_entries WHERE workoutDate >= :fromDate")
    suspend fun deleteEntriesFrom(fromDate: Long)

    @Query("DELETE FROM plan_days WHERE date >= :fromDate")
    suspend fun deleteDaysFrom(fromDate: Long)

    @Query("DELETE FROM training_plans WHERE id = :planId")
    suspend fun deletePlan(planId: Long)

    @Query("SELECT DISTINCT workoutDate FROM plan_entries ORDER BY workoutDate ASC")
    suspend fun getPlannedDates(): List<Long>

    @Query("SELECT * FROM plan_entries ORDER BY id ASC")
    suspend fun getAllEntries(): List<PlanEntryEntity>

    @Query("UPDATE plan_entries SET exerciseId = :exerciseId WHERE id = :id")
    suspend fun updateEntryExerciseId(id: Long, exerciseId: Long?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlias(mapping: ExerciseAliasMappingEntity)

    @Query("SELECT * FROM exercise_alias_mappings")
    suspend fun getAllAliases(): List<ExerciseAliasMappingEntity>

    @Query(
        "SELECT * FROM plan_entries WHERE workoutDate BETWEEN :startDate AND :endDate " +
            "ORDER BY workoutDate ASC, planId ASC, itemOrder ASC, id ASC",
    )
    suspend fun getEntriesBetween(startDate: Long, endDate: Long): List<PlanEntryEntity>

    @Update
    suspend fun updateEntry(entry: PlanEntryEntity)

    @Query("DELETE FROM plan_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)
}

@Dao
interface RestDayDao {
    @Query("SELECT * FROM rest_days ORDER BY date ASC")
    fun observeAll(): Flow<List<RestDayEntity>>

    @Query("SELECT * FROM rest_days WHERE date = :date")
    suspend fun get(date: Long): RestDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(restDay: RestDayEntity)

    @Query("DELETE FROM rest_days WHERE date = :date")
    suspend fun delete(date: Long)
}
