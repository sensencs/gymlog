package com.example.gymlog

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.gymlog.timer.RestTimerController
import com.example.gymlog.ui.GymLogApp
import com.example.gymlog.ui.theme.GymLogTheme

class MainActivity : ComponentActivity() {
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
        RestTimerController.setAppInForeground(true)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            RestTimerController.setAppInForeground(false)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCountdownIntent(intent)
    }

    private fun handleCountdownIntent(intent: Intent?) {
        if (intent?.action == ACTION_OPEN_COUNTDOWN) {
            RestTimerController.restore()
            intent.action = null
        }
    }

    companion object {
        const val ACTION_OPEN_COUNTDOWN = "com.example.gymlog.action.OPEN_COUNTDOWN"
    }
}
