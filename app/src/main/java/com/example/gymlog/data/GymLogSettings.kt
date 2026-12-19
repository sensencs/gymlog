package com.example.gymlog.data

import android.content.Context
import com.example.gymlog.domain.model.DietGoals
import com.example.gymlog.domain.model.DietGoalRules
import com.example.gymlog.domain.model.WaterAdjustment
import java.io.File

/** 轻量的本地设置：组间休息时长与倒计时结束震动开关。 */
object GymLogSettings {
    internal const val PREFS_NAME = "gymlog_settings"
    private const val KEY_REST_SECONDS = "rest_seconds"
    private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HOME_IMAGE_PATH = "home_image_path"
    private const val KEY_CUSTOM_REST_REASONS = "custom_rest_reasons"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_STATS_FOCUS_INITIALIZED = "stats_focus_initialized"
    private const val KEY_WATER_GOAL_ML = "water_goal_ml"
    private const val KEY_PROTEIN_GOAL_G = "protein_goal_g"
    private const val KEY_CARBS_GOAL_G = "carbs_goal_g"
    private const val KEY_FAT_GOAL_G = "fat_goal_g"
    private const val PREFS_MEDIA = "gymlog_exercise_media"
    private const val KEY_LOCAL_EXERCISE_IMAGE_PREFIX = "exercise_image_"

    const val DEFAULT_REST_SECONDS = 180
    const val MIN_REST_SECONDS = 10
    const val MAX_REST_SECONDS = 1800

    const val DEFAULT_WATER_GOAL_ML = WaterAdjustment.DEFAULT_GOAL_ML
    const val MIN_WATER_GOAL_ML = WaterAdjustment.MIN_GOAL_ML
    const val MAX_WATER_GOAL_ML = WaterAdjustment.MAX_GOAL_ML

    /** 饮食目标相关键：供对应 Repository 监听变化。 */
    internal val DIET_GOAL_KEYS: Set<String> = setOf(
        KEY_PROTEIN_GOAL_G,
        KEY_CARBS_GOAL_G,
        KEY_FAT_GOAL_G,
        KEY_WATER_GOAL_ML,
    )

    /** 每日饮水目标（ml）：默认 1700，可在饮食页修改并持久化到 SharedPreferences。 */
    fun waterGoalMl(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_WATER_GOAL_ML, DEFAULT_WATER_GOAL_ML)
            .coerceIn(MIN_WATER_GOAL_ML, MAX_WATER_GOAL_ML)

    fun setWaterGoalMl(context: Context, value: Int) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WATER_GOAL_ML, value.coerceIn(MIN_WATER_GOAL_ML, MAX_WATER_GOAL_ML))
            .apply()
    }

    /** 每日饮食目标：宏量目标未设置时返回 null；饮水目标复用同一份偏好。 */
    fun dietGoals(context: Context): DietGoals {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DietGoals(
            proteinG = prefs.getInt(KEY_PROTEIN_GOAL_G, 0).toMacroGoalOrNull(),
            carbsG = prefs.getInt(KEY_CARBS_GOAL_G, 0).toMacroGoalOrNull(),
            fatG = prefs.getInt(KEY_FAT_GOAL_G, 0).toMacroGoalOrNull(),
            waterMl = prefs.getInt(KEY_WATER_GOAL_ML, DEFAULT_WATER_GOAL_ML)
                .coerceIn(MIN_WATER_GOAL_ML, MAX_WATER_GOAL_ML),
        )
    }

    fun setDietGoals(context: Context, goals: DietGoals) {
        val editor = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
        putMacroGoal(editor, KEY_PROTEIN_GOAL_G, goals.proteinG)
        putMacroGoal(editor, KEY_CARBS_GOAL_G, goals.carbsG)
        putMacroGoal(editor, KEY_FAT_GOAL_G, goals.fatG)
        editor.putInt(KEY_WATER_GOAL_ML, goals.waterMl.coerceIn(MIN_WATER_GOAL_ML, MAX_WATER_GOAL_ML))
        editor.apply()
    }

    private fun Int.toMacroGoalOrNull(): Int? =
        takeIf { it >= DietGoalRules.MIN_MACRO_GOAL_G }
            ?.coerceAtMost(DietGoalRules.MAX_MACRO_GOAL_G)

    private fun putMacroGoal(
        editor: android.content.SharedPreferences.Editor,
        key: String,
        value: Int?,
    ) {
        val valid = value?.takeIf { it >= DietGoalRules.MIN_MACRO_GOAL_G }
            ?.coerceAtMost(DietGoalRules.MAX_MACRO_GOAL_G)
        if (valid == null) editor.remove(key) else editor.putInt(key, valid)
    }

    /** 主题模式：light / dark / system（默认跟随系统）。 */
    fun themeMode(context: Context): String =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, "system") ?: "system"

    fun setThemeMode(context: Context, value: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, value)
            .apply()
    }

    fun statsFocusInitialized(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_STATS_FOCUS_INITIALIZED, false)

    fun setStatsFocusInitialized(context: Context, initialized: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_STATS_FOCUS_INITIALIZED, initialized)
            .apply()
    }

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

    /** 倒计时结束时是否播放提示铃声，默认开启。 */
    fun soundEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    /** 用户从图库选择并复制到 App 私有目录的主页图片路径。 */
    fun homeImagePath(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HOME_IMAGE_PATH, null)
            ?.takeIf { it.isNotBlank() }

    fun setHomeImagePath(context: Context, path: String?) {
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
        if (path.isNullOrBlank()) editor.remove(KEY_HOME_IMAGE_PATH) else editor.putString(KEY_HOME_IMAGE_PATH, path)
        editor.apply()
    }

    /** 用户自定义的休息理由，按换行分隔保存，最多 10 条。 */
    fun customRestReasons(context: Context): List<String> =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_REST_REASONS, "")
            .orEmpty()
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(10)

    fun setCustomRestReasons(context: Context, reasons: List<String>) {
        val cleaned = reasons.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_REST_REASONS, cleaned.joinToString("\n"))
            .apply()
    }

    /** 用户从相册绑定到某个动作的本地动图/静态图（保存在 filesDir/exercise_media）。 */
    fun localExerciseImagePath(context: Context, exerciseId: Long): String? {
        val path = context.applicationContext
            .getSharedPreferences(PREFS_MEDIA, Context.MODE_PRIVATE)
            .getString(KEY_LOCAL_EXERCISE_IMAGE_PREFIX + exerciseId, null)
            ?: return null
        return path.takeIf { File(path).isFile && File(path).length() > 0L }
    }

    fun setLocalExerciseImagePath(context: Context, exerciseId: Long, path: String?) {
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_MEDIA, Context.MODE_PRIVATE)
            .edit()
        val key = KEY_LOCAL_EXERCISE_IMAGE_PREFIX + exerciseId
        if (path.isNullOrBlank()) editor.remove(key) else editor.putString(key, path)
        editor.apply()
    }
}
