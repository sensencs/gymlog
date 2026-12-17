package com.example.gymlog.data

import android.content.Context
import com.example.gymlog.domain.model.ThemeMode
import com.example.gymlog.domain.repository.ThemeRepository

class SharedPreferencesThemeRepository(context: Context) : ThemeRepository {
    private val appContext = context.applicationContext

    override fun getThemeMode(): ThemeMode =
        ThemeMode.fromStorage(GymLogSettings.themeMode(appContext))

    override fun setThemeMode(mode: ThemeMode) {
        GymLogSettings.setThemeMode(appContext, mode.storageValue)
    }
}
