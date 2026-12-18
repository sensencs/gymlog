package com.example.gymlog.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gymlog.R
import com.example.gymlog.domain.model.TrainingSessionState
import com.example.gymlog.ui.calendar.CalendarScreen
import com.example.gymlog.ui.calendar.CalendarViewModel
import com.example.gymlog.ui.training.TrainingSessionViewModel
import com.example.gymlog.ui.training.formatTrainingElapsed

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
    sessionViewModel: TrainingSessionViewModel = viewModel(key = "today-training-session"),
) {
    LaunchedEffect(Unit) {
        viewModel.selectToday()
    }
    BackHandler(onBack = onBack)
    val sessionState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        sessionViewModel.onTrainingPageEntered()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> sessionViewModel.onHostStarted()
                Lifecycle.Event.ON_STOP -> sessionViewModel.onHostStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sessionViewModel.onHostStopped()
        }
    }
    LaunchedEffect(sessionState.exitRequested) {
        if (sessionState.exitRequested) {
            sessionViewModel.consumeExitRequest()
            onBack()
        }
    }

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
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatTrainingElapsed(sessionState.displayElapsedSeconds),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            TextButton(
                onClick = sessionViewModel::requestFinish,
                enabled = sessionState.session.state == TrainingSessionState.RUNNING ||
                    sessionState.session.state == TrainingSessionState.PAUSED,
            ) {
                Text(stringResource(R.string.training_finish_button))
            }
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

    if (sessionState.finishDialogVisible) {
        AlertDialog(
            onDismissRequest = sessionViewModel::dismissFinishDialog,
            title = { Text(stringResource(R.string.training_finish_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            R.string.training_finish_dialog_message,
                            formatTrainingElapsed(sessionState.displayElapsedSeconds),
                        ),
                    )
                    Button(
                        onClick = sessionViewModel::completeAndSave,
                        enabled = !sessionState.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.training_finish_and_save))
                    }
                    OutlinedButton(
                        onClick = sessionViewModel::abandonTraining,
                        enabled = !sessionState.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.training_abandon))
                    }
                    TextButton(
                        onClick = sessionViewModel::dismissFinishDialog,
                        enabled = !sessionState.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
            confirmButton = {},
        )
    }

    sessionState.errorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = sessionViewModel::clearError,
            title = { Text(stringResource(R.string.training_error_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = sessionViewModel::clearError) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}
