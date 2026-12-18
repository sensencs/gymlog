package com.example.gymlog.data

import com.example.gymlog.data.local.DietRecordDao
import com.example.gymlog.data.local.DietRecordEntity
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.domain.repository.DietRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomDietRepository(private val dao: DietRecordDao) : DietRepository {
    override fun observeAll(): Flow<List<DietRecord>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeByDate(date: Long): Flow<List<DietRecord>> =
        dao.observeByDate(date).map { rows -> rows.map { it.toDomain() } }

    override fun observeRange(startDate: Long, endDate: Long): Flow<List<DietRecord>> =
        dao.observeRange(startDate, endDate).map { rows -> rows.map { it.toDomain() } }

    override fun observeDailyTotals(
        startDate: Long,
        endDate: Long,
    ): Flow<List<DietDailyTotal>> = dao.observeDailyTotals(startDate, endDate)

    override suspend fun getDayCalories(date: Long): Int = dao.totalCaloriesForDate(date)

    override suspend fun getMealCalories(date: Long, mealType: MealType): Int =
        dao.totalCaloriesForMeal(date, mealType)

    override suspend fun getRangeCalories(startDate: Long, endDate: Long): Int =
        dao.totalCaloriesBetween(startDate, endDate)

    override suspend fun getDayProtein(startDate: Long): Double =
        dao.totalProteinForDate(startDate)

    override suspend fun getMealProtein(date: Long, mealType: MealType): Double =
        dao.totalProteinForMeal(date, mealType)

    override suspend fun getRangeProtein(startDate: Long, endDate: Long): Double =
        dao.totalProteinBetween(startDate, endDate)

    override suspend fun getDayFat(date: Long): Double = dao.totalFatForDate(date)

    override suspend fun getMealFat(date: Long, mealType: MealType): Double =
        dao.totalFatForMeal(date, mealType)

    override suspend fun getRangeFat(startDate: Long, endDate: Long): Double =
        dao.totalFatBetween(startDate, endDate)

    override suspend fun getDayCarbs(date: Long): Double = dao.totalCarbsForDate(date)

    override suspend fun getMealCarbs(date: Long, mealType: MealType): Double =
        dao.totalCarbsForMeal(date, mealType)

    override suspend fun getRangeCarbs(startDate: Long, endDate: Long): Double =
        dao.totalCarbsBetween(startDate, endDate)

    override suspend fun getDayMacroTotals(date: Long): DietMacroTotals =
        dao.macroTotalsForDate(date)

    override suspend fun getRangeMacroTotals(startDate: Long, endDate: Long): DietMacroTotals =
        dao.macroTotalsBetween(startDate, endDate)

    override suspend fun getById(id: Long): DietRecord? = dao.getById(id)?.toDomain()

    override suspend fun insert(record: DietRecord): Long =
        dao.insert(record.copy(id = 0L).toEntity())

    override suspend fun update(record: DietRecord) {
        require(record.id > 0L) { "更新饮食记录必须带有效 id" }
        dao.update(record.toEntity())
    }

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

private fun DietRecordEntity.toDomain(): DietRecord = DietRecord(
    id = id,
    date = date,
    mealType = mealType,
    foodName = foodName,
    amount = amount,
    calories = calories,
    note = note,
    proteinGrams = proteinGrams,
    fatGrams = fatGrams,
    carbsGrams = carbsGrams,
    fiberGrams = fiberGrams,
    sodiumMg = sodiumMg,
)

private fun DietRecord.toEntity(): DietRecordEntity = DietRecordEntity(
    id = id,
    date = date,
    mealType = mealType,
    foodName = foodName,
    amount = amount,
    calories = calories,
    note = note,
    proteinGrams = proteinGrams,
    fatGrams = fatGrams,
    carbsGrams = carbsGrams,
    fiberGrams = fiberGrams,
    sodiumMg = sodiumMg,
)
