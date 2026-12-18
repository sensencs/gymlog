package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.model.MealType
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

    @Query(
        """
        SELECT * FROM diet_record
        WHERE date BETWEEN :startDate AND :endDate
        ORDER BY date ASC,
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
    fun observeRange(startDate: Long, endDate: Long): Flow<List<DietRecordEntity>>

    @Query(
        """
        SELECT date AS date,
            COALESCE(SUM(calories), 0) AS calories,
            COALESCE(SUM(proteinGrams), 0.0) AS proteinGrams,
            COALESCE(SUM(fatG), 0.0) AS fatGrams,
            COALESCE(SUM(carbsG), 0.0) AS carbsGrams,
            COALESCE(SUM(fiberG), 0.0) AS fiberGrams,
            COALESCE(SUM(sodiumMg), 0.0) AS sodiumMg,
            1 AS hasRecords
        FROM diet_record
        WHERE date BETWEEN :startDate AND :endDate
        GROUP BY date
        ORDER BY date ASC
        """,
    )
    fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<DietDailyTotal>>

    @Query("SELECT COALESCE(SUM(calories), 0) FROM diet_record WHERE date = :date")
    suspend fun totalCaloriesForDate(date: Long): Int

    @Query(
        "SELECT COALESCE(SUM(calories), 0) FROM diet_record " +
            "WHERE date = :date AND mealType = :mealType",
    )
    suspend fun totalCaloriesForMeal(date: Long, mealType: MealType): Int

    @Query(
        "SELECT COALESCE(SUM(calories), 0) FROM diet_record " +
            "WHERE date BETWEEN :startDate AND :endDate",
    )
    suspend fun totalCaloriesBetween(startDate: Long, endDate: Long): Int

    @Query("SELECT COALESCE(SUM(proteinGrams), 0.0) FROM diet_record WHERE date = :date")
    suspend fun totalProteinForDate(date: Long): Double

    @Query(
        "SELECT COALESCE(SUM(proteinGrams), 0.0) FROM diet_record " +
            "WHERE date = :date AND mealType = :mealType",
    )
    suspend fun totalProteinForMeal(date: Long, mealType: MealType): Double

    @Query(
        "SELECT COALESCE(SUM(proteinGrams), 0.0) FROM diet_record " +
            "WHERE date BETWEEN :startDate AND :endDate",
    )
    suspend fun totalProteinBetween(startDate: Long, endDate: Long): Double

    @Query("SELECT COALESCE(SUM(fatG), 0.0) FROM diet_record WHERE date = :date")
    suspend fun totalFatForDate(date: Long): Double

    @Query(
        "SELECT COALESCE(SUM(fatG), 0.0) FROM diet_record " +
            "WHERE date = :date AND mealType = :mealType",
    )
    suspend fun totalFatForMeal(date: Long, mealType: MealType): Double

    @Query(
        "SELECT COALESCE(SUM(fatG), 0.0) FROM diet_record " +
            "WHERE date BETWEEN :startDate AND :endDate",
    )
    suspend fun totalFatBetween(startDate: Long, endDate: Long): Double

    @Query("SELECT COALESCE(SUM(carbsG), 0.0) FROM diet_record WHERE date = :date")
    suspend fun totalCarbsForDate(date: Long): Double

    @Query(
        "SELECT COALESCE(SUM(carbsG), 0.0) FROM diet_record " +
            "WHERE date = :date AND mealType = :mealType",
    )
    suspend fun totalCarbsForMeal(date: Long, mealType: MealType): Double

    @Query(
        "SELECT COALESCE(SUM(carbsG), 0.0) FROM diet_record " +
            "WHERE date BETWEEN :startDate AND :endDate",
    )
    suspend fun totalCarbsBetween(startDate: Long, endDate: Long): Double

    @Query(
        """
        SELECT COALESCE(SUM(calories), 0) AS calories,
            COALESCE(SUM(proteinGrams), 0.0) AS proteinGrams,
            COALESCE(SUM(fatG), 0.0) AS fatGrams,
            COALESCE(SUM(carbsG), 0.0) AS carbsGrams,
            COALESCE(SUM(fiberG), 0.0) AS fiberGrams,
            COALESCE(SUM(sodiumMg), 0.0) AS sodiumMg
        FROM diet_record
        WHERE date = :date
        """,
    )
    suspend fun macroTotalsForDate(date: Long): DietMacroTotals

    @Query(
        """
        SELECT COALESCE(SUM(calories), 0) AS calories,
            COALESCE(SUM(proteinGrams), 0.0) AS proteinGrams,
            COALESCE(SUM(fatG), 0.0) AS fatGrams,
            COALESCE(SUM(carbsG), 0.0) AS carbsGrams,
            COALESCE(SUM(fiberG), 0.0) AS fiberGrams,
            COALESCE(SUM(sodiumMg), 0.0) AS sodiumMg
        FROM diet_record
        WHERE date BETWEEN :startDate AND :endDate
        """,
    )
    suspend fun macroTotalsBetween(startDate: Long, endDate: Long): DietMacroTotals
}
