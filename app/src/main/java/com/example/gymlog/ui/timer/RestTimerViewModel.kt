package com.example.gymlog.ui.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.timer.RestTimerController
import com.example.gymlog.timer.RestTimerState
import kotlinx.coroutines.flow.StateFlow

/**
 * 倒计时模块对 UI 暴露的唯一入口：UI 只 collect uiState，不直接读写 Service 状态。
 * RestTimerService 仍负责真实计时、通知和悬浮窗；RestTimerController 是进程内状态桥。
 */
class RestTimerViewModel(application: Application) : AndroidViewModel(application) {
    val uiState: StateFlow<RestTimerState> = RestTimerController.state

    fun start(secondsOverride: Int? = null) {
        val context = getApplication<Application>()
        RestTimerController.start(
            context = context,
            seconds = secondsOverride ?: GymLogSettings.restSeconds(context),
            vibrationEnabled = GymLogSettings.vibrationEnabled(context),
            soundEnabled = GymLogSettings.soundEnabled(context),
        )
    }

    fun adjust(deltaSeconds: Int) = RestTimerController.adjust(deltaSeconds)

    fun finish() = RestTimerController.finish()

    fun minimize() = RestTimerController.minimize()

    fun restore() = RestTimerController.restore()

    fun setDuration(seconds: Int) = RestTimerController.setDuration(seconds)

    fun setVibrationEnabled(enabled: Boolean) {
        RestTimerController.setVibrationEnabled(getApplication(), enabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        RestTimerController.setSoundEnabled(getApplication(), enabled)
    }

    fun setAppInForeground(foreground: Boolean) =
        RestTimerController.setAppInForeground(foreground)
}
