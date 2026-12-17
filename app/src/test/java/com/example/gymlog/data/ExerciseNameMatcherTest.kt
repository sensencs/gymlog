package com.example.gymlog.data

import com.example.gymlog.data.local.ExerciseAliasMappingEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.plan.ExerciseMatchSource
import com.example.gymlog.data.plan.ExerciseNameMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseNameMatcherTest {
    private val squat = ExerciseEntity(id = 1, name = "barbell full squat")
    private val bench = ExerciseEntity(id = 2, name = "barbell bench press")
    private val pulldown = ExerciseEntity(id = 3, name = "cable pulldown")
    private val pullUp = ExerciseEntity(id = 4, name = "pull-up")
    private val custom = ExerciseEntity(id = 5, name = "我的硬拉", isCustom = true)
    private val deadlift = ExerciseEntity(id = 6, name = "barbell deadlift")
    private val legacyCustomDeadlift = ExerciseEntity(id = 7, name = "硬拉", isCustom = true)
    private val exercises = listOf(squat, bench, pulldown, pullUp, custom, deadlift, legacyCustomDeadlift)

    @Test
    fun exactNameMatchesFirst() {
        val result = ExerciseNameMatcher.match("barbell bench press", exercises)
        assertEquals(bench.id, result?.exercise?.id)
        assertEquals(ExerciseMatchSource.EXACT, result?.source)
    }

    @Test
    fun ignoresCaseSpacesAndPunctuationForNormalizedMatch() {
        val result = ExerciseNameMatcher.match("  PULL UP ", exercises)
        assertEquals(pullUp.id, result?.exercise?.id)
        assertEquals(ExerciseMatchSource.NORMALIZED, result?.source)
    }

    @Test
    fun builtinChineseAliasesResolveToLibraryExercise() {
        val cases = mapOf(
            "杠铃深蹲" to squat,
            "正常卧推（容量）" to bench,
            "高位下拉" to pulldown,
            "引体向上" to pullUp,
            "深蹲" to squat,
        )
        cases.forEach { (name, expected) ->
            val result = ExerciseNameMatcher.match(name, exercises)
            assertEquals("alias $name", expected.id, result?.exercise?.id)
            assertEquals(ExerciseMatchSource.BUILTIN_ALIAS, result?.source)
        }
    }

    @Test
    fun persistedManualMappingWinsOverBuiltinAliasAndExactName() {
        val key = ExerciseNameMatcher.aliasKey("正常卧推（容量）")
        val aliases = listOf(
            ExerciseAliasMappingEntity(
                aliasKey = key,
                aliasName = "正常卧推（容量）",
                exerciseId = custom.id,
            ),
        )
        assertEquals(custom.id, ExerciseNameMatcher.match("正常卧推", exercises, aliases)?.exercise?.id)
        assertEquals(
            custom.id,
            ExerciseNameMatcher.match("正常卧推（容量）", exercises, aliases)?.exercise?.id,
        )
    }

    @Test
    fun unmatchedNameReturnsNullAndAliasKeyStripsParenthesesAndPunctuation() {
        assertNull(ExerciseNameMatcher.match("完全不存在的动作", exercises))
        assertNull(ExerciseNameMatcher.match("  ", exercises))
        assertEquals("正常卧推", ExerciseNameMatcher.aliasKey(" 正常 卧推（容量） "))
        assertEquals("barbellbenchpress", ExerciseNameMatcher.normalizeSimple("Barbell Bench-Press"))
    }

    @Test
    fun builtinAliasWinsOverLegacyCustomExerciseWithChineseName() {
        val result = ExerciseNameMatcher.match("硬拉", exercises)
        assertEquals(deadlift.id, result?.exercise?.id)
        assertEquals(ExerciseMatchSource.BUILTIN_ALIAS, result?.source)
        // 自动匹配只针对预置动作库；没有预置动作命中时返回未匹配，由用户手动更换。
        assertNull(ExerciseNameMatcher.match("我的硬拉", exercises))
    }
}
