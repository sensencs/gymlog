package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.repository.FoodNutritionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EstimateFoodNutritionUseCaseTest {
    private val rice = FoodNutritionEntry(
        name = "米饭",
        aliases = listOf("白米饭"),
        kcalPer100g = 116.0,
        proteinPer100g = 2.6,
        servingGrams = 200.0,
        fatPer100g = 0.3,
        carbsPer100g = 25.9,
    )
    private val chicken = FoodNutritionEntry(
        name = "鸡胸肉",
        aliases = listOf("鸡胸"),
        kcalPer100g = 165.0,
        proteinPer100g = 31.0,
        servingGrams = 100.0,
        fatPer100g = 3.6,
        carbsPer100g = 0.0,
    )
    private val repository = object : FoodNutritionRepository {
        override fun find(foodName: String): FoodNutritionEntry? =
            listOf(rice, chicken).firstOrNull { entry ->
                val names = listOf(entry.name) + entry.aliases
                names.any { it == foodName || foodName.contains(it) }
            }
    }
    private val useCase = EstimateFoodNutritionUseCase(repository)

    @Test
    fun gramsMlKgAndServingUnitsEstimateCaloriesAndProtein() {
        val grams = useCase("米饭", "200g")!!
        assertEquals(232, grams.caloriesKcal)
        assertEquals(5.2, grams.proteinGrams, 0.001)
        assertEquals(200.0, grams.estimatedGrams, 0.001)
        assertEquals(0.6, grams.fatGrams, 0.001)
        assertEquals(51.8, grams.carbsGrams, 0.001)

        val bowl = useCase("白米饭", "1碗")!!
        assertEquals(232, bowl.caloriesKcal)
        assertEquals(5.2, bowl.proteinGrams, 0.001)

        val halfBowl = useCase("米饭", "半碗")!!
        assertEquals(116, halfBowl.caloriesKcal)
        assertEquals(2.6, halfBowl.proteinGrams, 0.001)

        val chicken = useCase("水煮鸡胸肉", "2个")!!
        assertEquals(330, chicken.caloriesKcal)
        assertEquals(62.0, chicken.proteinGrams, 0.001)
        assertEquals(7.2, chicken.fatGrams, 0.001)
        assertEquals(0.0, chicken.carbsGrams, 0.001)

        val kg = useCase("鸡胸肉", "0.5kg")!!
        assertEquals(825, kg.caloriesKcal)
        assertEquals(155.0, kg.proteinGrams, 0.001)

        val ml = useCase("米饭", "300毫升")!!
        assertEquals(300.0, ml.estimatedGrams, 0.001)
    }

    @Test
    fun blankAndRangeAmountsFallBackOrAverage() {
        assertEquals(232, useCase("米饭", "")!!.caloriesKcal)
        val range = useCase("米饭", "100-200g")!!
        assertEquals(150.0, range.estimatedGrams, 0.001)
        assertEquals(174, range.caloriesKcal)
        assertEquals(3.9, range.proteinGrams, 0.001)
    }

    @Test
    fun unknownFoodOrInvalidServingReturnsNullForManualEntry() {
        assertNull(useCase("未知食物", "100g"))
        assertNull(useCase("", "100g"))
        assertNull(estimateGrams("100g", 0.0))
    }
}
