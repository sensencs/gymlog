package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.repository.FoodNutritionRepository

/** 本地食物库模糊搜索：领域层只负责读取条目与排序，屏幕代码不参与匹配。 */
class SearchFoodCompositionUseCase(
    private val repository: FoodNutritionRepository,
) {
    suspend operator fun invoke(query: String, limit: Int = DEFAULT_LIMIT): List<FoodNutritionEntry> {
        val normalized = normalizeFoodSearchQuery(query)
        if (normalized.isEmpty()) return emptyList()
        return searchFoodComposition(repository.getAll(), normalized, limit)
    }

    companion object {
        const val DEFAULT_LIMIT = 6
    }
}

/**
 * 对已经归一化的查询进行排序：精确名/基础名优先，其次前缀、包含、子序列（如“鸡胸肉”命中
 * “鸡胸脯肉”）、字符二元组相似度（容忍“西蓝花/西兰花”类错字）；完全不相关的查询返回空。
 */
internal fun searchFoodComposition(
    entries: List<FoodNutritionEntry>,
    normalizedQuery: String,
    limit: Int,
): List<FoodNutritionEntry> {
    if (normalizedQuery.isEmpty() || limit <= 0) return emptyList()
    return entries
        .mapNotNull { entry ->
            val score = foodMatchScore(entry, normalizedQuery)
            if (score > 0) entry to score else null
        }
        .sortedWith(
            compareByDescending<Pair<FoodNutritionEntry, Int>> { it.second }
                .thenBy { it.first.name.length }
                .thenBy { it.first.code },
        )
        .take(limit)
        .map { it.first }
}

internal fun normalizeFoodSearchQuery(raw: String): String = buildString {
    raw.trim().lowercase().forEach { ch ->
        if (ch.isLetterOrDigit()) append(ch)
    }
}

private fun foodMatchScore(entry: FoodNutritionEntry, query: String): Int {
    val chineseScore = chineseFoodNameScore(entry.name, query)
    val englishScore = englishFoodNameScore(normalizeFoodSearchQuery(entry.englishName), query)
    return maxOf(chineseScore, englishScore).coerceAtLeast(0)
}

private fun chineseFoodNameScore(name: String, query: String): Int {
    val full = normalizeFoodSearchQuery(name)
    if (full.isEmpty()) return 0
    val base = normalizeFoodSearchQuery(name.substringBefore('（').substringBefore('(').substringBefore('['))
        .ifEmpty { full }
    return when {
        full == query -> 10_000
        base == query -> 9_000
        base.startsWith(query) -> 8_000 - (base.length - query.length).coerceAtMost(500)
        base.contains(query) -> 7_000 - base.indexOf(query).coerceAtMost(500)
        full.startsWith(query) -> 6_600
        full.contains(query) -> 6_200 - full.indexOf(query).coerceAtMost(500)
        query.length >= 2 && base.length >= 2 && query.contains(base) -> 5_600 - (query.length - base.length).coerceAtMost(500)
        isSubsequence(query, base) -> 5_000 - (base.length - query.length) * 20
        isSubsequence(query, full) -> 4_800 - (full.length - query.length) * 20
        else -> fuzzyBigramScore(query, base) ?: fuzzyBigramScore(query, full) ?: 0
    }.coerceAtLeast(0)
}

private fun englishFoodNameScore(normalizedEnglishName: String, query: String): Int {
    if (normalizedEnglishName.isEmpty() || query.isEmpty()) return 0
    return when {
        normalizedEnglishName == query -> 9_500
        normalizedEnglishName.startsWith(query) -> 7_800 - (normalizedEnglishName.length - query.length).coerceAtMost(500)
        normalizedEnglishName.contains(query) -> 6_800 - normalizedEnglishName.indexOf(query).coerceAtMost(500)
        else -> 0
    }
}

private fun isSubsequence(needle: String, haystack: String): Boolean {
    if (needle.isEmpty() || needle.length > haystack.length) return false
    var index = 0
    for (ch in haystack) {
        if (ch == needle[index]) {
            index++
            if (index == needle.length) return true
        }
    }
    return false
}

/** 二元组 Dice 相似度，仅对足够长的查询启用，避免极短查询误召回大量不相关候选。 */
private fun fuzzyBigramScore(query: String, candidate: String): Int? {
    if (query.length < 3 || candidate.length < 2) return null
    val queryBigrams = bigrams(query)
    val candidateBigrams = bigrams(candidate)
    if (queryBigrams.isEmpty() || candidateBigrams.isEmpty()) return null
    val overlap = queryBigrams.intersect(candidateBigrams).size
    val similarity = 2.0 * overlap / (queryBigrams.size + candidateBigrams.size)
    if (similarity >= MIN_FUZZY_SIMILARITY) {
        return (3_500 * similarity).toInt()
    }
    // 三字及以上名称允许单字错写/同音近似（如 西蓝花 -> 西兰花），要求足够高的字符覆盖率。
    if (query.length >= 3) {
        val queryChars = query.toSet()
        val candidateChars = candidate.toSet()
        val charOverlap = queryChars.intersect(candidateChars).size.toDouble() / queryChars.size
        if (charOverlap >= MIN_CHAR_COVERAGE) return (2_500 * charOverlap).toInt()
    }
    return null
}

private fun bigrams(value: String): List<String> =
    if (value.length < 2) emptyList() else (0 until value.length - 1).map { value.substring(it, it + 2) }

private const val MIN_FUZZY_SIMILARITY = 0.3
private const val MIN_CHAR_COVERAGE = 0.6
