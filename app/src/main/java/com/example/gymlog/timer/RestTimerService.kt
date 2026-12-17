package com.example.gymlog.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.example.gymlog.MainActivity
import com.example.gymlog.R
import kotlin.math.abs

/**
 * 组间休息的前台服务：负责计时、通知栏“休息中 mm:ss”、
 * 以及桌面可拖动悬浮胶囊（仅在倒计时中且 App 在后台/被最小化时显示）。
 */
class RestTimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null
    private var overlayX = -1
    private var overlayY = -1
    private var lastOverlayText: String? = null
    private var lastNotificationKey: String? = null
    private var completionRingtone: Ringtone? = null

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            tick()
            if (running) handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTimerAndSelf()
            return START_NOT_STICKY
        }
        val state = RestTimerController.state.value
        if (!state.active) {
            stopTimerAndSelf()
            return START_NOT_STICKY
        }
        startForegroundCompat(buildNotification(state))
        lastNotificationKey = notificationKey(state)
        if (!running) {
            running = true
            handler.removeCallbacks(ticker)
            handler.post(ticker)
        }
        return START_NOT_STICKY
    }

    private fun tick() {
        val state = RestTimerController.state.value
        if (!state.active) {
            stopTimerAndSelf()
            return
        }
        val now = SystemClock.elapsedRealtime()
        val remaining = ((state.endAtElapsedRealtime - now + 999L) / 1000L).toInt().coerceAtLeast(0)
        if (remaining <= 0) {
            RestTimerController.updateState(
                state.copy(active = false, remainingSeconds = 0, minimized = false),
            )
            vibrateIfEnabled(state.vibrationEnabled)
            playCompletionSoundIfEnabled(state.soundEnabled)
            stopTimerAndSelf()
            return
        }
        val current = if (remaining != state.remainingSeconds) {
            state.copy(remainingSeconds = remaining).also { RestTimerController.updateState(it) }
        } else {
            state
        }
        syncPresentation(current)
    }

    private fun syncPresentation(state: RestTimerState) {
        val key = notificationKey(state)
        if (key != lastNotificationKey) {
            lastNotificationKey = key
            updateNotification(buildNotification(state))
        }
        val remainingText = formatRemaining(state.remainingSeconds)
        if (state.showOverlay && Settings.canDrawOverlays(this)) {
            if (overlayView == null) addOverlay(remainingText) else updateOverlay(remainingText)
        } else {
            removeOverlay()
            lastOverlayText = null
        }
    }

    private fun notificationKey(state: RestTimerState): String =
        "${state.remainingSeconds}|${state.totalSeconds}"

    private fun buildNotification(state: RestTimerState): Notification {
        val remainingText = formatRemaining(state.remainingSeconds)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_COUNTDOWN
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(getString(R.string.rest_notification_title, remainingText))
            .setContentText(getString(R.string.rest_notification_text))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(
                state.totalSeconds.coerceAtLeast(1),
                state.remainingSeconds.coerceIn(0, state.totalSeconds.coerceAtLeast(1)),
                false,
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun updateNotification(notification: Notification) {
        try {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Android 13+ 用户可能拒绝通知权限；前台服务本身仍应继续计时。
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.rest_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.rest_channel_description)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun vibrateIfEnabled(enabled: Boolean) {
        if (!enabled) return
        try {
            val pattern = longArrayOf(0, 500, 200, 500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        } catch (_: Exception) {
            // 某些设备/权限设置下震动可能失败，不影响计时完成。
        }
    }

    private fun playCompletionSoundIfEnabled(enabled: Boolean) {
        if (!enabled) return
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: return
            val ringtone = RingtoneManager.getRingtone(applicationContext, uri) ?: return
            runCatching { completionRingtone?.stop() }
            completionRingtone = ringtone
            ringtone.play()
            // 提示音通常只有一两秒；给极少数循环铃声设置兜底停止，避免一直响。
            handler.postDelayed(
                Runnable {
                    runCatching {
                        if (completionRingtone === ringtone) {
                            ringtone.stop()
                            completionRingtone = null
                        }
                    }
                },
                5000L,
            )
        } catch (_: Exception) {
            // 系统铃声被静音/不可用时忽略，铃声和震动是独立可选项。
        }
    }

    private fun addOverlay(remainingText: String) {
        val manager = windowManager ?: return
        val density = resources.displayMetrics.density
        if (overlayX < 0) {
            overlayX = (16 * density).toInt()
            overlayY = (resources.displayMetrics.heightPixels * 0.16f).toInt()
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = overlayX
            y = overlayY
        }
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        val view = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            includeFontPadding = false
            setPadding(
                (16 * density).toInt(),
                (9 * density).toInt(),
                (16 * density).toInt(),
                (9 * density).toInt(),
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24 * density
                setColor(Color.argb(235, 20, 20, 20))
            }
            elevation = 6 * density
            text = getString(R.string.rest_overlay_text, remainingText)
            setOnTouchListener(object : View.OnTouchListener {
                private var initialX = 0
                private var initialY = 0
                private var downRawX = 0f
                private var downRawY = 0f
                private var moved = false

                override fun onTouch(v: View, event: MotionEvent): Boolean {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            initialX = params.x
                            initialY = params.y
                            downRawX = event.rawX
                            downRawY = event.rawY
                            moved = false
                            return true
                        }

                        MotionEvent.ACTION_MOVE -> {
                            val dx = event.rawX - downRawX
                            val dy = event.rawY - downRawY
                            if (!moved && (abs(dx) > touchSlop || abs(dy) > touchSlop)) moved = true
                            if (moved) {
                                params.x = initialX + dx.toInt()
                                params.y = initialY + dy.toInt()
                                overlayX = params.x
                                overlayY = params.y
                                try {
                                    manager.updateViewLayout(v, params)
                                } catch (_: Exception) {
                                    // 悬浮窗权限被撤销时忽略布局更新。
                                }
                            }
                            return true
                        }

                        MotionEvent.ACTION_UP -> {
                            if (!moved) openAppFromOverlay()
                            return true
                        }

                        MotionEvent.ACTION_CANCEL -> return true
                    }
                    return false
                }
            })
        }
        try {
            manager.addView(view, params)
            overlayView = view
            lastOverlayText = remainingText
        } catch (_: Exception) {
            // 权限不足或 WindowManager 拒绝时，退化为仅通知栏倒计时，不崩溃。
            overlayView = null
            lastOverlayText = null
        }
    }

    private fun updateOverlay(remainingText: String) {
        if (remainingText == lastOverlayText) return
        val view = overlayView ?: return
        lastOverlayText = remainingText
        view.text = getString(R.string.rest_overlay_text, remainingText)
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        overlayView = null
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
            // 已经移除时忽略。
        }
    }

    private fun openAppFromOverlay() {
        RestTimerController.restore()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_COUNTDOWN
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // 启动 Activity 失败时悬浮窗会继续保留。
        }
    }

    private fun stopTimerAndSelf() {
        running = false
        handler.removeCallbacks(ticker)
        removeOverlay()
        lastOverlayText = null
        lastNotificationKey = null
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // 服务尚未进入前台时忽略。
        }
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(ticker)
        removeOverlay()
        val state = RestTimerController.state.value
        if (state.active) {
            RestTimerController.updateState(
                state.copy(active = false, remainingSeconds = 0, minimized = false),
            )
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.gymlog.timer.action.START"
        const val ACTION_STOP = "com.example.gymlog.timer.action.STOP"
        private const val CHANNEL_ID = "rest_timer"
        private const val NOTIFICATION_ID = 4102
        private const val TICK_MS = 200L
    }
}
