package com.example.gymlog.ui.calendar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.gymlog.R
import com.example.gymlog.ui.components.PlaceholderScreen

@Composable
fun CalendarScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.tab_calendar),
        message = stringResource(R.string.calendar_placeholder),
        icon = Icons.Outlined.DateRange,
        modifier = modifier,
    )
}
