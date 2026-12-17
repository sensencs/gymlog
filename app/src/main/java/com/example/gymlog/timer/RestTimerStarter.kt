package com.example.gymlog.timer

import android.content.Context
import com.example.gymlog.data.GymLogSettings

/** 启动休息倒计时：统一读取全局时长/铃声/震动设置，供 ViewModel 复用。 */
class RestTimerStarter(context: Context) {
    private val appContext = context.applicationContext

    fun start(secondsOverride: Int? = null) {
        RestTimerController.start(
            context = appContext,
            seconds = secondsOverride ?: GymLogSettings.restSeconds(appContext),
            vibrationEnabled = GymLogSettings.vibrationEnabled(appContext),
            soundEnabled = GymLogSettings.soundEnabled(appContext),
        )
    }
}
