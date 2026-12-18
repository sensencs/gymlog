package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.repository.FoodNutritionRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFoodCompositionUseCaseTest {
    private val entries = listOf(
        food("012401x", "米饭（蒸，代表值）", 116.0, "Rice, steamed"),
        food("012402", "粳米饭（蒸）", 118.0),
        food("094201", "火鸡肝", 143.0),
        food("鸡胸", "鸡胸脯肉（代表值）", 133.0),
        food("牛奶", "纯牛奶（全脂，代表值）", 65.0),
        food("西兰花", "西兰花（绿菜花）", 36.0),
        food("番茄", "番茄（西红柿）", 20.0),
    )
    private val repository = object : FoodNutritionRepository {
        override suspend fun getAll(): List<FoodNutritionEntry> = entries
    }
    private val useCase = SearchFoodCompositionUseCase(repository)

    @Test
    fun exactAndBaseNameMatchesComeFirstAndContainmentFindsMilk() = runBlocking {
        val rice = useCase("米饭")
        assertEquals("米饭（蒸，代表值）", rice.first().name)
        assertTrue(rice.any { it.name == "粳米饭（蒸）" })
        assertEquals("纯牛奶（全脂，代表值）", useCase("牛奶").first().name)
        assertEquals("番茄（西红柿）", useCase("番茄").first().name)
    }

    @Test
    fun fuzzySubsequenceAndTypoOverlapReturnNearCandidates() = runBlocking {
        assertEquals("鸡胸脯肉（代表值）", useCase("鸡胸肉").first().name)
        assertEquals("西兰花（绿菜花）", useCase("西蓝花").first().name)
        assertTrue(useCase("未知超长食物").isEmpty())
        assertTrue(useCase("   ").isEmpty())
    }

    @Test
    fun englishNameAlsoFindsChineseFoodCandidate() = runBlocking {
        val results = useCase("rice")
        assertEquals("米饭（蒸，代表值）", results.first().name)
    }

    @Test
    fun limitAndNormalizationAreApplied() = runBlocking {
        val allRice = useCase("米饭", limit = 1)
        assertEquals(1, allRice.size)
        assertEquals("米饭（蒸，代表值）", allRice.first().name)
        assertEquals("米饭蒸代表值", normalizeFoodSearchQuery(" 米 饭（蒸，代表值） "))
    }

    private fun food(code: String, name: String, kcal: Double, englishName: String = "") = FoodNutritionEntry(
        code = code,
        name = name,
        category = "测试",
        englishName = englishName,
        kcalPer100g = kcal,
        proteinPer100g = 10.0,
        fatPer100g = 1.0,
        carbsPer100g = 20.0,
    )
}
