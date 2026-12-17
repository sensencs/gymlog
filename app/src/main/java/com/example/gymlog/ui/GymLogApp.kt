package com.example.gymlog.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gymlog.R
import com.example.gymlog.timer.RestTimerController
import com.example.gymlog.ui.calendar.CalendarScreen
import com.example.gymlog.ui.exercises.ExerciseLibraryScreen
import com.example.gymlog.ui.home.HomeScreen
import com.example.gymlog.ui.home.TodayWorkoutDetailScreen
import com.example.gymlog.ui.plan.PlanImportScreen
import com.example.gymlog.ui.settings.SettingsScreen
import com.example.gymlog.ui.stats.StatsScreen
import com.example.gymlog.ui.timer.RestTimerScreen

private enum class GymLogTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    Home(R.string.tab_home, Icons.Filled.Home),
    Calendar(R.string.tab_calendar, Icons.Outlined.DateRange),
    ExerciseLibrary(R.string.tab_exercises, Icons.AutoMirrored.Outlined.List),
    Stats(R.string.tab_stats, StatsIcon),
    Settings(R.string.tab_settings, Icons.Outlined.Settings),
}

@Composable
fun GymLogApp() {
    val tabs = GymLogTab.entries
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var todayDetailVisible by rememberSaveable { mutableStateOf(false) }
    var openPickerOnStart by rememberSaveable { mutableStateOf(false) }
    var planImportVisible by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val timerState by RestTimerController.state.collectAsStateWithLifecycle()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // 拒绝通知权限也不影响倒计时和（已授权的）悬浮窗。
    }

    LaunchedEffect(timerState.active) {
        if (
            timerState.active &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (planImportVisible) {
            PlanImportScreen(onDismiss = { planImportVisible = false })
        } else if (todayDetailVisible) {
            TodayWorkoutDetailScreen(
                openPickerOnStart = openPickerOnStart,
                onImportPlan = { planImportVisible = true },
                onBack = {
                    todayDetailVisible = false
                    openPickerOnStart = false
                },
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    NavigationBar {
                        tabs.forEachIndexed { index, tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selectedTabIndex == index,
                                onClick = { selectedTabIndex = index },
                                icon = { Icon(imageVector = tab.icon, contentDescription = label) },
                                label = { Text(label) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                when (tabs[selectedTabIndex]) {
                    GymLogTab.Home -> HomeScreen(
                        modifier = Modifier.padding(innerPadding),
                        onOpenTodayWorkout = {
                            openPickerOnStart = false
                            todayDetailVisible = true
                        },
                        onStartTodayWorkout = {
                            openPickerOnStart = true
                            todayDetailVisible = true
                        },
                        onImportPlan = { planImportVisible = true },
                    )
                    GymLogTab.Calendar -> CalendarScreen(
                        modifier = Modifier.padding(innerPadding),
                        onImportPlan = { planImportVisible = true },
                    )
                    GymLogTab.ExerciseLibrary -> ExerciseLibraryScreen(Modifier.padding(innerPadding))
                    GymLogTab.Stats -> StatsScreen(Modifier.padding(innerPadding))
                    GymLogTab.Settings -> SettingsScreen(
                        modifier = Modifier.padding(innerPadding),
                        onImportPlan = { planImportVisible = true },
                    )
                }
            }
        }

        if (timerState.showFullScreen) {
            RestTimerScreen(
                state = timerState,
                onAdjust = { delta -> RestTimerController.adjust(delta) },
                onFinish = { RestTimerController.finish() },
                onMinimize = { RestTimerController.minimize() },
                onVibrationChanged = { enabled ->
                    RestTimerController.setVibrationEnabled(context, enabled)
                },
                onSoundChanged = { enabled ->
                    RestTimerController.setSoundEnabled(context, enabled)
                },
                onDurationSelected = { seconds ->
                    RestTimerController.setDuration(seconds)
                },
            )
        }
    }
}
