package com.example.gymlog.ui.achievements

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gymlog.R

/**
 * 根级成就提示 Host：从共享 AchievementViewModel.uiState.notifications 取队首，
 * 展示完成一条后回调 ViewModel 出队；重复项由 ViewModel 合并，连续项自然排队。
 */
@Composable
fun AchievementNotificationHost(
    viewModel: AchievementViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hostState = remember { SnackbarHostState() }
    val head = uiState.notifications.firstOrNull()
    val message = if (head == null) "" else notificationText(head)

    LaunchedEffect(head?.id) {
        if (head == null) return@LaunchedEffect
        hostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
        )
        viewModel.onNotificationShown(head.id)
    }

    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    )
}

@Composable
private fun notificationText(notification: AchievementNotification): String = when (notification.kind) {
    AchievementNotificationKind.UNLOCKED -> stringResource(
        R.string.achievement_notification_unlocked,
        "${notification.emoji} ${notification.title}",
        notification.level,
    )

    AchievementNotificationKind.LEVELED_UP -> stringResource(
        R.string.achievement_notification_leveled_up,
        "${notification.emoji} ${notification.title}",
        notification.level,
    )

    AchievementNotificationKind.RECORD_UPDATED -> stringResource(
        R.string.achievement_notification_record_updated,
        "${notification.emoji} ${notification.title}",
        formatAchievementValue(notification.value, notification.unit),
    )

    AchievementNotificationKind.MONTHLY_CHALLENGE_COMPLETED -> stringResource(
        R.string.achievement_notification_challenge_completed,
        "${notification.emoji} ${notification.title}",
        notification.detail,
    )
}
