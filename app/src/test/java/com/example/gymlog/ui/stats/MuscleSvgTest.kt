package com.example.gymlog.ui.stats

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.gymlog.data.MuscleGroupCount
import com.example.gymlog.data.StatsMuscleRegion
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleSvgTest {
    private fun asset(name: String): String {
        val text = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name"),
        ).first { it.isFile }.readText(Charsets.UTF_8)
        return text
    }

    @Test
    fun frontAndBackSvgsHaveIndependentMuscleGroupsWithPaths() {
        val front = parseMuscleSvg(asset("muscle_front.svg"))
        val back = parseMuscleSvg(asset("muscle_back.svg"))
        assertEquals(1024f, front.viewBoxWidth, 0.001f)
        assertEquals(1536f, front.viewBoxHeight, 0.001f)
        assertEquals("BODY_OUTLINE", front.groups.first().id)
        assertEquals("BODY_OUTLINE", back.groups.first().id)

        val frontIds = front.groups.map { it.id }.toSet()
        assertTrue(frontIds.containsAll(listOf("CHEST", "CORE", "QUADS", "SHOULDERS_FRONT", "TRICEPS", "CALVES")))
        val backIds = back.groups.map { it.id }.toSet()
        assertTrue(
            backIds.containsAll(
                listOf("LATS", "GLUTES", "HAMSTRINGS", "TRAPEZIUS", "BACK_LOWER", "SHOULDERS_REAR"),
            ),
        )
        assertTrue(front.groups.filter { it.id != BODY_OUTLINE_ID }.all { it.pathData.isNotEmpty() })
        assertTrue(back.groups.filter { it.id != BODY_OUTLINE_ID }.all { it.pathData.isNotEmpty() })
        assertTrue(front.groups.first { it.id == "CHEST" }.pathData.size >= 2)
        assertTrue(back.groups.first { it.id == "GLUTES" }.pathData.size >= 2)

        val license = asset("MuscleMap_LICENSE.txt")
        assertTrue(license.contains("MIT License"))
        assertTrue(license.contains("MuscleMap"))
    }

    @Test
    fun svgGroupsMapToExistingAggregatedRegions() {
        val front = parseMuscleSvg(asset("muscle_front.svg"))
        val back = parseMuscleSvg(asset("muscle_back.svg"))
        val ids = (front.groups + back.groups).map { it.id }.filterNot { it == BODY_OUTLINE_ID }.distinct()
        ids.forEach { id -> assertNotNull("missing region mapping for $id", muscleSvgGroupToRegion(id)) }
        assertEquals(StatsMuscleRegion.CHEST, muscleSvgGroupToRegion("CHEST"))
        assertEquals(StatsMuscleRegion.BACK, muscleSvgGroupToRegion("LATS"))
        assertEquals(StatsMuscleRegion.BACK, muscleSvgGroupToRegion("TRAPEZIUS"))
        assertEquals(StatsMuscleRegion.SHOULDERS, muscleSvgGroupToRegion("SHOULDERS_FRONT"))
        assertEquals(StatsMuscleRegion.ARMS, muscleSvgGroupToRegion("BICEPS"))
        assertEquals(StatsMuscleRegion.ABS, muscleSvgGroupToRegion("CORE"))
        assertEquals(StatsMuscleRegion.GLUTES, muscleSvgGroupToRegion("GLUTES"))
        assertEquals(StatsMuscleRegion.THIGHS, muscleSvgGroupToRegion("QUADS"))
        assertEquals(StatsMuscleRegion.CALVES, muscleSvgGroupToRegion("CALVES"))
        assertNull(muscleSvgGroupToRegion(BODY_OUTLINE_ID))
    }

    @Test
    fun regionTotalsAreDerivedDirectlyFromAggregatedMuscleGroups() {
        val groups = listOf(
            MuscleGroupCount("胸肌", 5),
            MuscleGroupCount("胸部", 2),
            MuscleGroupCount("背阔肌", 4),
            MuscleGroupCount("上背", 3),
            MuscleGroupCount("肱二头肌", 2),
            MuscleGroupCount("核心", 1),
            MuscleGroupCount("未分类", 9),
        )
        val totals = groupSetsByRegion(groups)
        assertEquals(7, totals[StatsMuscleRegion.CHEST])
        assertEquals(7, totals[StatsMuscleRegion.BACK])
        assertEquals(2, totals[StatsMuscleRegion.ARMS])
        assertEquals(1, totals[StatsMuscleRegion.ABS])
        assertEquals(null, totals[StatsMuscleRegion.GLUTES])
        assertEquals(17, totals.values.sum())
    }

    @Test
    fun heatColorIntensityIncreasesTowardAccentColor() {
        val grey = Color(0xFF808080)
        val accent = Color(0xFF006D3B)
        val low = muscleHeatColor(grey, accent, 0.1f)
        val high = muscleHeatColor(grey, accent, 1f)
        assertEquals(lerp(grey, accent, 0.18f), muscleHeatColor(grey, accent, 0f))
        assertEquals(accent, high)
        assertTrue(low != high)
    }
}
