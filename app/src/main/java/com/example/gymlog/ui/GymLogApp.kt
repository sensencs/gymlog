package com.example.gymlog.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.ui.ai.AiAnalysisScreen
import com.example.gymlog.ui.ai.AiChatScreen
import com.example.gymlog.ui.achievements.AchievementNotificationHost
import com.example.gymlog.ui.achievements.AchievementViewModel
import com.example.gymlog.ui.achievements.AchievementWallScreen
import com.example.gymlog.ui.calendar.CalendarScreen
import com.example.gymlog.ui.calendar.DayWorkoutDetailScreen
import com.example.gymlog.ui.components.SwipeBackContainer
import com.example.gymlog.ui.diet.DietScreen
import com.example.gymlog.ui.exercises.ExerciseLibraryScreen
import com.example.gymlog.ui.home.HomeScreen
import com.example.gymlog.ui.home.TodayWorkoutDetailScreen
import com.example.gymlog.ui.plan.PlanImportScreen
import com.example.gymlog.ui.profile.UserProfileScreen
import com.example.gymlog.ui.settings.SettingsScreen
import com.example.gymlog.ui.settings.StatsCategorySettingsScreen
import com.example.gymlog.ui.stats.StatsScreen
import com.example.gymlog.ui.timer.RestTimerScreen
import com.example.gymlog.ui.timer.RestTimerViewModel
import com.example.gymlog.ui.weight.WeightHistoryScreen
import com.example.gymlog.ui.weight.WeightViewModel
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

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
    val pagerState = rememberPagerState(
        initialPage = currentTabIndex,
        pageCount = { tabs.size },
    )
    val scope = rememberCoroutineScope()
    val selectTab: (Int) -> Unit = { index ->
        val target = index.coerceIn(0, tabs.lastIndex)
        selectedTabIndex = target
        scope.launch {
            pagerState.animateScrollToPage(target)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page -> selectedTabIndex = page.coerceIn(0, tabs.lastIndex) }
    }
    var todayDetailVisible by rememberSaveable { mutableStateOf(false) }
    var openPickerOnStart by rememberSaveable { mutableStateOf(false) }
    var planImportVisible by rememberSaveable { mutableStateOf(false) }
    var settingsVisible by rememberSaveable { mutableStateOf(false) }
    var exerciseLibraryVisible by rememberSaveable { mutableStateOf(false) }
    var dietVisible by rememberSaveable { mutableStateOf(false) }
    var dietInitialEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var dietInitialMealName by rememberSaveable { mutableStateOf<String?>(null) }
    var weightHistoryVisible by rememberSaveable { mutableStateOf(false) }
    var userProfileVisible by rememberSaveable { mutableStateOf(false) }
    var aiAnalysisVisible by rememberSaveable { mutableStateOf(false) }
    var aiLegacyToolsVisible by rememberSaveable { mutableStateOf(false) }
    var statsCategorySettingsVisible by rememberSaveable { mutableStateOf(false) }
    var calendarDetailEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var achievementsVisible by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    viewModel<AppStartupViewModel>()
    val timerViewModel: RestTimerViewModel = viewModel()
    val weightViewModel: WeightViewModel = viewModel()
    val achievementViewModel: AchievementViewModel = viewModel()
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (planImportVisible) {
            SwipeBackContainer(onBack = { planImportVisible = false }) {
                PlanImportScreen(onDismiss = { planImportVisible = false })
            }
        } else if (exerciseLibraryVisible) {
            SwipeBackContainer(onBack = { exerciseLibraryVisible = false }) {
                ExerciseLibraryScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = { exerciseLibraryVisible = false },
                )
            }
        } else if (dietVisible) {
            SwipeBackContainer(onBack = {
                dietVisible = false
                dietInitialMealName = null
            }) {
                DietScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = {
                        dietVisible = false
                        dietInitialMealName = null
                    },
                    initialDate = dietInitialEpochDay?.let(LocalDate::ofEpochDay),
                    initialMealType = dietInitialMealName?.let { name ->
                        MealType.entries.firstOrNull { it.name == name }
                    },
                )
            }
        } else if (weightHistoryVisible) {
            SwipeBackContainer(onBack = { weightHistoryVisible = false }) {
                WeightHistoryScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = { weightHistoryVisible = false },
                    viewModel = weightViewModel,
                )
            }
        } else if (userProfileVisible) {
            SwipeBackContainer(onBack = { userProfileVisible = false }) {
                UserProfileScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = { userProfileVisible = false },
                )
            }
        } else if (aiLegacyToolsVisible) {
            SwipeBackContainer(onBack = { aiLegacyToolsVisible = false }) {
                AiAnalysisScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = { aiLegacyToolsVisible = false },
                )
            }
        } else if (aiAnalysisVisible) {
            SwipeBackContainer(onBack = { aiAnalysisVisible = false }) {
                AiChatScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = { aiAnalysisVisible = false },
                )
            }
        } else if (achievementsVisible) {
            SwipeBackContainer(onBack = { achievementsVisible = false }) {
                AchievementWallScreen(
                    viewModel = achievementViewModel,
                    onBack = { achievementsVisible = false },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
            }
        } else if (statsCategorySettingsVisible) {
            SwipeBackContainer(onBack = { statsCategorySettingsVisible = false }) {
                StatsCategorySettingsScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onBack = { statsCategorySettingsVisible = false },
                )
            }
        } else if (settingsVisible) {
            SwipeBackContainer(onBack = { settingsVisible = false }) {
                SettingsScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    onImportPlan = { planImportVisible = true },
                    onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                    onOpenUserProfile = { userProfileVisible = true },
                    onOpenAiAnalysis = { aiAnalysisVisible = true },
                    onOpenStatsCategories = { statsCategorySettingsVisible = true },
                    onBack = { settingsVisible = false },
                )
            }
        } else if (todayDetailVisible) {
            SwipeBackContainer(
                onBack = {
                    todayDetailVisible = false
                    openPickerOnStart = false
                },
            ) {
                TodayWorkoutDetailScreen(
                    openPickerOnStart = openPickerOnStart,
                    onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                    onBack = {
                        todayDetailVisible = false
                        openPickerOnStart = false
                    },
                )
            }
        } else if (calendarDetailEpochDay != null) {
            val date = LocalDate.ofEpochDay(calendarDetailEpochDay!!)
            SwipeBackContainer(onBack = { calendarDetailEpochDay = null }) {
                DayWorkoutDetailScreen(
                    date = date,
                    onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                    onBack = { calendarDetailEpochDay = null },
                )
            }
        } else {
            // 根 Tab 页面不退出 App：非首页先回首页，首页则忽略；避免右滑/系统返回误 finish Activity。
            BackHandler {
                rootBackTargetPage(pagerState.currentPage)?.let(selectTab)
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = currentTabIndex == index,
                                onClick = { selectTab(index) },
                                icon = { Icon(imageVector = tab.icon, contentDescription = label) },
                                label = { Text(label) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) { page ->
                    when (tabs[page]) {
                        GymLogTab.Home -> HomeScreen(
                            modifier = Modifier.fillMaxSize(),
                            onOpenTodayWorkout = {
                                openPickerOnStart = false
                                todayDetailVisible = true
                            },
                            onStartTodayWorkout = {
                                openPickerOnStart = true
                                todayDetailVisible = true
                            },
                            onOpenSettings = { settingsVisible = true },
                            onOpenDiet = {
                                dietInitialEpochDay = null
                                dietInitialMealName = null
                                dietVisible = true
                            },
                            onOpenDietMeal = { meal ->
                                dietInitialEpochDay = null
                                dietInitialMealName = meal.name
                                dietVisible = true
                            },
                            onOpenDietSearch = {
                                dietInitialEpochDay = null
                                dietInitialMealName = MealType.defaultForHour(LocalTime.now().hour).name
                                dietVisible = true
                            },
                            onOpenWeightHistory = { weightHistoryVisible = true },
                            onOpenAchievements = { category ->
                                achievementViewModel.selectCategory(category)
                                achievementsVisible = true
                            },
                            achievementViewModel = achievementViewModel,
                            weightViewModel = weightViewModel,
                        )
                        GymLogTab.Calendar -> CalendarScreen(
                            modifier = Modifier.fillMaxSize(),
                            onOpenExerciseLibrary = { exerciseLibraryVisible = true },
                            onOpenDayDetail = { date ->
                                calendarDetailEpochDay = date.toEpochDay()
                            },
                            onOpenDiet = { date ->
                                dietInitialEpochDay = date.toEpochDay()
                                dietInitialMealName = null
                                dietVisible = true
                            },
                            onOpenStats = {
                                selectTab(GymLogTab.Stats.ordinal)
                            },
                            onOpenSettings = { settingsVisible = true },
                        )
                        GymLogTab.Stats -> StatsScreen(
                            modifier = Modifier.fillMaxSize(),
                            onOpenSettings = { settingsVisible = true },
                        )
                    }
                }
            }
        }

        AchievementNotificationHost(
            viewModel = achievementViewModel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 84.dp),
        )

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

/** 根页面返回策略：非首页返回首页，首页返回 null（消费但不退出 App）。 */
internal fun rootBackTargetPage(currentPage: Int): Int? =
    if (currentPage == 0) null else 0
