package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.model.FoodPortionUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculateFoodPortionUseCaseTest {
    private val rice = FoodNutritionEntry(
        code = "012401x",
        name = "米饭（蒸，代表值）",
        category = "谷类及其制品-稻米",
        kcalPer100g = 116.0,
        proteinPer100g = 2.6,
        fatPer100g = 0.3,
        carbsPer100g = 25.9,
    )
    private val useCase = CalculateFoodPortionUseCase()

    @Test
    fun gramsPortionCalculatesCaloriesAndAllMacrosPer100g() {
        val result = useCase(rice, 200.0, FoodPortionUnit.GRAMS)!!
        assertEquals(200.0, result.grams, 0.001)
        assertEquals(232, result.caloriesKcal)
        assertEquals(5.2, result.proteinGrams, 0.001)
        assertEquals(0.6, result.fatGrams, 0.001)
        assertEquals(51.8, result.carbsGrams, 0.001)
    }

    @Test
    fun servingsUseOneServingEquals100gExplicitly() {
        val result = useCase(rice, 1.2, FoodPortionUnit.SERVINGS)!!
        assertEquals(120.0, result.grams, 0.001)
        assertEquals(139, result.caloriesKcal)
        assertEquals(3.1, result.proteinGrams, 0.001)
        assertEquals(0.4, result.fatGrams, 0.001)
        assertEquals(31.1, result.carbsGrams, 0.001)
    }

    @Test
    fun invalidOrUnreasonablyLargePortionReturnsNullInsteadOfZero() {
        assertNull(useCase(rice, 0.0, FoodPortionUnit.GRAMS))
        assertNull(useCase(rice, -10.0, FoodPortionUnit.GRAMS))
        assertNull(useCase(rice, Double.NaN, FoodPortionUnit.GRAMS))
        assertNull(useCase(rice, 1001.0, FoodPortionUnit.SERVINGS))
    }
}
