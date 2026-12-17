package com.example.gymlog.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.DateRange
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.ui.calendar.CalendarScreen
import com.example.gymlog.ui.calendar.DayWorkoutDetailScreen
import com.example.gymlog.ui.ai.AiAnalysisScreen
import com.example.gymlog.ui.ai.AiChatScreen
import com.example.gymlog.ui.diet.DietScreen
import com.example.gymlog.ui.exercises.ExerciseLibraryScreen
import com.example.gymlog.ui.home.HomeScreen
import com.example.gymlog.ui.home.TodayWorkoutDetailScreen
import com.example.gymlog.ui.plan.PlanImportScreen
import com.example.gymlog.ui.profile.UserProfileScreen
import com.example.gymlog.ui.settings.SettingsScreen
import com.example.gymlog.ui.stats.StatsScreen
import com.example.gymlog.ui.timer.RestTimerScreen
import com.example.gymlog.ui.timer.RestTimerViewModel
import java.time.LocalDate

private enum class GymLogTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    Home(R.string.tab_home, Icons.Filled.Home),
    Calendar(R.string.tab_calendar, Icons.Outlined.DateRange),
    Stats(R.string.tab_stats, StatsIcon),
}

@Composable
fun GymLogApp() {
    val tabs = GymLogTab.entries
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentTabIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex)
    var todayDetailVisible by rememberSaveable { mutableStateOf(false) }
    var openPickerOnStart by rememberSaveable { mutableStateOf(false) }
    var planImportVisible by rememberSaveable { mutableStateOf(false) }
    var settingsVisible by rememberSaveable { mutableStateOf(false) }
    var exerciseLibraryVisible by rememberSaveable { mutableStateOf(false) }
    var dietVisible by rememberSaveable { mutableStateOf(false) }
    var userProfileVisible by rememberSaveable { mutableStateOf(false) }
    var aiAnalysisVisible by rememberSaveable { mutableStateOf(false) }
    var aiLegacyToolsVisible by rememberSaveable { mutableStateOf(false) }
    var calendarDetailEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    viewModel<AppStartupViewModel>()
    val timerViewModel: RestTimerViewModel = viewModel()
    val timerState by timerViewModel.uiState.collectAsStateWithLifecycle()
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
        } else if (exerciseLibraryVisible) {
            ExerciseLibraryScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onBack = { exerciseLibraryVisible = false },
            )
        } else if (dietVisible) {
            DietScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onBack = { dietVisible = false },
            )
        } else if (userProfileVisible) {
            UserProfileScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onBack = { userProfileVisible = false },
            )
        } else if (aiLegacyToolsVisible) {
            AiAnalysisScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onBack = { aiLegacyToolsVisible = false },
            )
        } else if (aiAnalysisVisible) {
            AiChatScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onBack = { aiAnalysisVisible = false },
                onOpenLegacyTools = { aiLegacyToolsVisible = true },
            )
        } else if (settingsVisible) {
            SettingsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onImportPlan = { planImportVisible = true },
                onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                onOpenUserProfile = { userProfileVisible = true },
                onOpenAiAnalysis = { aiAnalysisVisible = true },
                onBack = { settingsVisible = false },
            )
        } else if (todayDetailVisible) {
            TodayWorkoutDetailScreen(
                openPickerOnStart = openPickerOnStart,
                onImportPlan = { planImportVisible = true },
                onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                onBack = {
                    todayDetailVisible = false
                    openPickerOnStart = false
                },
            )
        } else if (calendarDetailEpochDay != null) {
            DayWorkoutDetailScreen(
                date = LocalDate.ofEpochDay(calendarDetailEpochDay!!),
                onImportPlan = { planImportVisible = true },
                onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                onBack = { calendarDetailEpochDay = null },
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    NavigationBar {
                        tabs.forEachIndexed { index, tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = currentTabIndex == index,
                                onClick = { selectedTabIndex = index },
                                icon = { Icon(imageVector = tab.icon, contentDescription = label) },
                                label = { Text(label) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                when (tabs[currentTabIndex]) {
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
                        onOpenSettings = { settingsVisible = true },
                        onOpenDiet = { dietVisible = true },
                    )
                    GymLogTab.Calendar -> CalendarScreen(
                        modifier = Modifier.padding(innerPadding),
                        onImportPlan = { planImportVisible = true },
                        onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                        onOpenDayDetail = { date ->
                            calendarDetailEpochDay = date.toEpochDay()
                        },
                        onOpenStats = {
                            selectedTabIndex = GymLogTab.Stats.ordinal
                        },
                        onOpenSettings = { settingsVisible = true },
                    )
                    GymLogTab.Stats -> StatsScreen(Modifier.padding(innerPadding))
                }
            }
        }

        if (timerState.showFullScreen) {
            RestTimerScreen(
                state = timerState,
                onAdjust = { delta -> timerViewModel.adjust(delta) },
                onFinish = { timerViewModel.finish() },
                onMinimize = { timerViewModel.minimize() },
                onVibrationChanged = { enabled ->
                    timerViewModel.setVibrationEnabled(enabled)
                },
                onSoundChanged = { enabled ->
                    timerViewModel.setSoundEnabled(enabled)
                },
                onDurationSelected = { seconds ->
                    timerViewModel.setDuration(seconds)
                },
            )
        }
    }
}
