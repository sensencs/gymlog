package com.example.gymlog

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.example.gymlog.ui.GymLogApp
import com.example.gymlog.ui.theme.GymLogTheme
import com.example.gymlog.ui.theme.ThemeViewModel
import com.example.gymlog.ui.timer.RestTimerViewModel

class MainActivity : ComponentActivity() {
    private val timerViewModel: RestTimerViewModel by viewModels()
    private val themeViewModel: ThemeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleCountdownIntent(intent)
        enableEdgeToEdge()
        setContent {
            val themeUiState by themeViewModel.uiState.collectAsStateWithLifecycle()
            GymLogTheme(themeMode = themeUiState.mode) {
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
