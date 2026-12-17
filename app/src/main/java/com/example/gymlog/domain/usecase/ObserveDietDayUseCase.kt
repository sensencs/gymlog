package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietDaySummary
import com.example.gymlog.domain.model.DietMealSection
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.domain.repository.DietRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 按天观察饮食记录，并在 UseCase 内计算每餐小计与全天总卡路里。 */
class ObserveDietDayUseCase(private val repository: DietRepository) {
    operator fun invoke(dateEpochDay: Long): Flow<DietDaySummary> =
        repository.observeByDate(dateEpochDay).map { records ->
            buildDietDaySummary(dateEpochDay, records)
        }
}

internal fun buildDietDaySummary(
    dateEpochDay: Long,
    records: List<DietRecord>,
): DietDaySummary {
    val byMeal = records.groupBy { it.mealType }
    val meals = MealType.entries.map { meal ->
        val items = byMeal[meal].orEmpty().sortedBy { it.id }
        DietMealSection(
            mealType = meal,
            records = items,
            subtotalCalories = items.sumOf { it.calories ?: 0 },
            subtotalProteinGrams = items.sumOf { it.proteinGrams ?: 0.0 },
        )
    }
    return DietDaySummary(
        dateEpochDay = dateEpochDay,
        meals = meals,
        totalCalories = meals.sumOf { it.subtotalCalories },
        totalProteinGrams = meals.sumOf { it.subtotalProteinGrams },
    )
}
