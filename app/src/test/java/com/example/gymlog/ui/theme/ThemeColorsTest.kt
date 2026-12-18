package com.example.gymlog.ui.theme

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorsTest {
    @Test
    fun darkThemeHasDeepBackgroundLighterSurfaceAndLightText() {
        val colors = gymLogColorScheme(darkTheme = true)
        assertTrue("夜间背景必须为深色", colors.background.luminance() < 0.03f)
        assertTrue("夜间卡片应比背景略亮", colors.surface.luminance() > colors.background.luminance())
        assertTrue("夜间卡片仍应为深色", colors.surface.luminance() < 0.15f)
        assertTrue("夜间正文应为浅色", colors.onBackground.luminance() > 0.6f)
        assertTrue("夜间卡片文字应为浅色", colors.onSurface.luminance() > 0.6f)
        assertTrue("夜间次要文字应为浅色", colors.onSurfaceVariant.luminance() > 0.4f)
        assertEquals(colors.onBackground, colors.onSurface)
    }

    @Test
    fun lightThemeKeepsLightBackgroundAndDarkText() {
        val colors = gymLogColorScheme(darkTheme = false)
        assertTrue("日间背景必须为浅色", colors.background.luminance() > 0.8f)
        assertTrue("日间卡片必须为浅色", colors.surface.luminance() > 0.8f)
        assertTrue("日间正文必须为深色", colors.onBackground.luminance() < 0.1f)
        assertTrue("日间卡片文字必须为深色", colors.onSurface.luminance() < 0.1f)
    }
}
