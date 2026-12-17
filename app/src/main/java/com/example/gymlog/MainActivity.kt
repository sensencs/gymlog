package com.example.gymlog

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.gymlog.ui.GymLogApp
import com.example.gymlog.ui.theme.GymLogTheme
import com.example.gymlog.ui.timer.RestTimerViewModel

class MainActivity : ComponentActivity() {
    private val timerViewModel: RestTimerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleCountdownIntent(intent)
        enableEdgeToEdge()
        setContent {
            GymLogTheme {
                GymLogApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        timerViewModel.setAppInForeground(true)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            timerViewModel.setAppInForeground(false)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCountdownIntent(intent)
    }

    private fun handleCountdownIntent(intent: Intent?) {
        if (intent?.action == ACTION_OPEN_COUNTDOWN) {
            timerViewModel.restore()
            intent.action = null
        }
    }

    companion object {
        const val ACTION_OPEN_COUNTDOWN = "com.example.gymlog.action.OPEN_COUNTDOWN"
    }
}
