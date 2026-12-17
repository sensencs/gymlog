package com.example.gymlog.timer

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.gymlog.data.GymLogSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 进程内的休息倒计时状态。真正的计时、通知和悬浮窗由前台服务 RestTimerService 持有，
 * 所以 Activity 被关闭/进入后台后倒计时仍然继续。
 */
object RestTimerController : RestTimerStateSource {
    private const val MIN_SECONDS = 1
    private const val MAX_SECONDS = 3600

    private val _state = MutableStateFlow(RestTimerState())
    override val state: StateFlow<RestTimerState> = _state.asStateFlow()

    fun start(
        context: Context,
        seconds: Int,
        vibrationEnabled: Boolean,
        soundEnabled: Boolean = GymLogSettings.soundEnabled(context),
    ) {
        val duration = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        val appContext = context.applicationContext
        _state.value = _state.value.copy(
            active = true,
            remainingSeconds = duration,
            totalSeconds = duration,
            endAtElapsedRealtime = SystemClock.elapsedRealtime() + duration * 1000L,
            vibrationEnabled = vibrationEnabled,
            soundEnabled = soundEnabled,
            minimized = false,
        )
        val intent = Intent(appContext, RestTimerService::class.java)
            .setAction(RestTimerService.ACTION_START)
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun adjust(deltaSeconds: Int) {
        val current = _state.value
        if (!current.active) return
        val newRemaining = (current.remainingSeconds + deltaSeconds).coerceAtLeast(0)
        val newTotal = (current.totalSeconds + deltaSeconds).coerceAtLeast(1)
        if (newRemaining <= 0) {
            finish()
        } else {
            _state.value = current.copy(
                remainingSeconds = newRemaining,
                totalSeconds = newTotal,
                endAtElapsedRealtime = SystemClock.elapsedRealtime() + newRemaining * 1000L,
            )
        }
    }

    fun finish() {
        val current = _state.value
        if (!current.active) return
        _state.value = current.copy(
            active = false,
            remainingSeconds = 0,
            minimized = false,
        )
    }

    /** 最小化到悬浮窗/通知栏；服务在下一个 tick 根据状态显示悬浮窗。 */
    fun minimize() {
        val current = _state.value
        if (!current.active) return
        _state.value = current.copy(minimized = true)
    }

    /** 从悬浮窗或通知返回 App 的倒计时界面。 */
    fun restore() {
        val current = _state.value
        if (!current.active || !current.minimized) return
        _state.value = current.copy(minimized = false)
    }

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        GymLogSettings.setVibrationEnabled(context, enabled)
        val current = _state.value
        if (current.vibrationEnabled != enabled) {
            _state.value = current.copy(vibrationEnabled = enabled)
        }
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        GymLogSettings.setSoundEnabled(context, enabled)
        val current = _state.value
        if (current.soundEnabled != enabled) {
            _state.value = current.copy(soundEnabled = enabled)
        }
    }

    /** 在倒计时卡片中手动设置分秒：重置剩余时间和结束时刻，保持当前倒计时/最小化状态。 */
    fun setDuration(seconds: Int) {
        val current = _state.value
        if (!current.active) return
        val duration = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        _state.value = current.copy(
            remainingSeconds = duration,
            totalSeconds = duration,
            endAtElapsedRealtime = SystemClock.elapsedRealtime() + duration * 1000L,
        )
    }

    fun setAppInForeground(foreground: Boolean) {
        val current = _state.value
        if (current.appInForeground == foreground) return
        _state.value = current.copy(appInForeground = foreground)
    }

    internal fun updateState(state: RestTimerState) {
        _state.value = state
    }
}
