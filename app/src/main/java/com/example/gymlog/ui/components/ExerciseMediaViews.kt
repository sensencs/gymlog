package com.example.gymlog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.gymlog.R
import com.example.gymlog.data.ExerciseMediaRepository
import com.example.gymlog.data.local.ExerciseEntity

/** 搜索/选择列表里的小静态缩略图；点击可打开 GIF 预览。 */
@Composable
fun ExerciseThumbnail(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val media = remember(exercise.id, exercise.name, exercise.bodyPart, exercise.equipment, exercise.target) {
        ExerciseMediaRepository.find(context, exercise)
    }
    val baseModifier = modifier
        .size(size)
        .clip(RoundedCornerShape(10.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
    val clickableModifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier

    Box(modifier = clickableModifier, contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(size * 0.52f),
        )
        val imageUrl = media?.imageUrl
        if (!imageUrl.isNullOrBlank()) {
            val request = remember(imageUrl) {
                ImageRequest.Builder(context).data(imageUrl).crossfade(false).build()
            }
            AsyncImage(
                model = request,
                contentDescription = exercise.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
        }
    }
}

/** 只在从搜索/选择列表点开时播放 GIF；列表本身不自动播放。 */
@Composable
fun ExerciseGifPreviewDialog(
    exercise: ExerciseEntity,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val media = remember(exercise.id, exercise.name, exercise.bodyPart, exercise.equipment, exercise.target) {
        ExerciseMediaRepository.find(context, exercise)
    }
    val gifUrls = media?.gifUrls.orEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    if (gifUrls.isEmpty()) {
                        GifStaticFallback(
                            imageUrl = media?.imageUrl,
                            exerciseName = exercise.name,
                            showNoGifLabel = true,
                        )
                    } else {
                        GifWithFallback(
                            gifUrls = gifUrls,
                            imageUrl = media?.imageUrl,
                            exerciseName = exercise.name,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
private fun GifWithFallback(
    gifUrls: List<String>,
    imageUrl: String?,
    exerciseName: String,
) {
    val context = LocalContext.current
    var attempt by remember(gifUrls) { mutableIntStateOf(0) }
    var failed by remember(gifUrls) { mutableStateOf(false) }

    if (failed) {
        GifStaticFallback(
            imageUrl = imageUrl,
            exerciseName = exerciseName,
            showNoGifLabel = true,
        )
        return
    }

    val url = gifUrls[attempt.coerceIn(0, gifUrls.lastIndex)]
    val request = remember(url) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(false)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = stringResource(R.string.gif_preview_description, exerciseName),
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        loading = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        },
        error = {
            LaunchedEffect(attempt, url) {
                if (attempt < gifUrls.lastIndex) {
                    attempt += 1
                } else {
                    failed = true
                }
            }
        },
    )
}

@Composable
private fun GifStaticFallback(
    imageUrl: String?,
    exerciseName: String,
    showNoGifLabel: Boolean,
) {
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(96.dp),
        )
        if (!imageUrl.isNullOrBlank()) {
            val request = remember(imageUrl) {
                ImageRequest.Builder(context).data(imageUrl).crossfade(false).build()
            }
            AsyncImage(
                model = request,
                contentDescription = exerciseName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (showNoGifLabel) {
            Text(
                text = stringResource(R.string.no_gif_available),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
