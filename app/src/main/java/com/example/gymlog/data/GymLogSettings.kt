package com.example.gymlog.data

import android.content.Context

/** 轻量的本地设置：组间休息时长与倒计时结束震动开关。 */
object GymLogSettings {
    private const val PREFS_NAME = "gymlog_settings"
    private const val KEY_REST_SECONDS = "rest_seconds"
    private const val KEY_VIBRATION_ENABLED = "vibration_enabled"

    const val DEFAULT_REST_SECONDS = 180
    const val MIN_REST_SECONDS = 10
    const val MAX_REST_SECONDS = 1800

    fun restSeconds(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_REST_SECONDS, DEFAULT_REST_SECONDS)
            .coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)
    }

    fun setRestSeconds(context: Context, seconds: Int) {
        val clamped = seconds.coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_REST_SECONDS, clamped)
            .apply()
    }

    fun vibrationEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VIBRATION_ENABLED, true)

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VIBRATION_ENABLED, enabled)
            .apply()
    }
}
