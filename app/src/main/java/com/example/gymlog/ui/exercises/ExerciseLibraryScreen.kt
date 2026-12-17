package com.example.gymlog.ui.exercises

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.gymlog.R
import com.example.gymlog.ui.components.PlaceholderScreen

@Composable
fun ExerciseLibraryScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.tab_exercises),
        message = stringResource(R.string.exercises_placeholder),
        icon = Icons.AutoMirrored.Outlined.List,
        modifier = modifier,
    )
}
