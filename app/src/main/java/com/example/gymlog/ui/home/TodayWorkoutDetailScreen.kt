package com.example.gymlog.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.ui.calendar.CalendarScreen
import com.example.gymlog.ui.calendar.CalendarViewModel

/**
 * “今日训练项目”详情页：复用完整 CalendarScreen 的当天训练卡片、按组录入、
 * 齿轮/三点菜单与自动休息逻辑，只隐藏日历月份网格，并用独立 ViewModel 固定今天。
 */
@Composable
fun TodayWorkoutDetailScreen(
    openPickerOnStart: Boolean,
    onImportPlan: () -> Unit,
    onOpenExerciseLibrary: () -> Unit,
    onBack: () -> Unit,
    viewModel: CalendarViewModel = viewModel(key = "today-workout"),
) {
    LaunchedEffect(Unit) {
        viewModel.selectToday()
    }
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, top = 4.dp, end = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Text(
                text = stringResource(R.string.today_workout_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        CalendarScreen(
            modifier = Modifier.weight(1f),
            viewModel = viewModel,
            showCalendarGrid = false,
            openPickerOnStart = openPickerOnStart,
            onImportPlan = onImportPlan,
            onOpenExerciseLibrary = onOpenExerciseLibrary,
        )
    }
}
