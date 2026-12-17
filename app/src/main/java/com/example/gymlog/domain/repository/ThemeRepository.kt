package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.ThemeMode

interface ThemeRepository {
    fun getThemeMode(): ThemeMode

    fun setThemeMode(mode: ThemeMode)
}
