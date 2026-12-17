package com.example.gymlog.data

import com.example.gymlog.data.plan.ExerciseNameMatcher
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XunjiMovementNamesTest {
    private val names: List<String> by lazy {
        listOf(
            File("src/main/assets/xunji_movements_zh.txt"),
            File("app/src/main/assets/xunji_movements_zh.txt"),
        ).first { it.isFile }
            .readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
    }

    @Test
    fun assetContainsExactly1213UniqueStandardNames() {
        assertEquals(1213, names.size)
        assertEquals(1213, names.distinct().size)
        assertEquals("杠铃卧推", names.first())
        assertTrue("引体向上" in names)
        assertTrue("椭圆机-Tabata" in names)
    }

    @Test
    fun standardNamesKeepQualifierVariantsDistinctInAliasTableNormalization() {
        val normalized = names.map { ExerciseNameMatcher.normalizeSimple(it) }
        assertEquals(1213, normalized.distinct().size)
        assertTrue(
            ExerciseNameMatcher.normalizeSimple("哑铃卧推") !=
                ExerciseNameMatcher.normalizeSimple("哑铃卧推（锤式）"),
        )
    }
}
