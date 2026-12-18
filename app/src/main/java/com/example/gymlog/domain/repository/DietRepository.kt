package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.DietDailyTotal
import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.model.MealType
import kotlinx.coroutines.flow.Flow

interface DietRepository {
    fun observeAll(): Flow<List<DietRecord>>

    fun observeByDate(date: Long): Flow<List<DietRecord>>

    /** 周/月统计：按日期区间观察全部记录。 */
    fun observeRange(startDate: Long, endDate: Long): Flow<List<DietRecord>>

    /** 周/月统计：按天聚合卡路里，缺记录日期不返回（由 UseCase 补 0）。 */
    fun observeDailyTotals(startDate: Long, endDate: Long): Flow<List<DietDailyTotal>>

    suspend fun getDayCalories(date: Long): Int

    suspend fun getMealCalories(date: Long, mealType: MealType): Int

    suspend fun getRangeCalories(startDate: Long, endDate: Long): Int

    suspend fun getDayProtein(startDate: Long): Double

    suspend fun getMealProtein(date: Long, mealType: MealType): Double

    suspend fun getRangeProtein(startDate: Long, endDate: Long): Double

    suspend fun getDayFat(date: Long): Double

    suspend fun getMealFat(date: Long, mealType: MealType): Double

    suspend fun getRangeFat(startDate: Long, endDate: Long): Double

    suspend fun getDayCarbs(date: Long): Double

    suspend fun getMealCarbs(date: Long, mealType: MealType): Double

    suspend fun getRangeCarbs(startDate: Long, endDate: Long): Double

    /** 单日宏量营养汇总（卡路里/蛋白质/脂肪/碳水，含预留纤维/钠）。 */
    suspend fun getDayMacroTotals(date: Long): DietMacroTotals

    suspend fun getRangeMacroTotals(startDate: Long, endDate: Long): DietMacroTotals

    suspend fun getById(id: Long): DietRecord?

    /** 返回新记录 id。 */
    suspend fun insert(record: DietRecord): Long

    suspend fun update(record: DietRecord)

    suspend fun delete(id: Long)
}
