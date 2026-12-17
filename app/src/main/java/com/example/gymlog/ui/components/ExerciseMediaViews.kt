package com.example.gymlog.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.gymlog.data.ExerciseImageOverrideStore
import com.example.gymlog.data.ExerciseMediaRepository
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.shownName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 搜索/选择列表里的小静态缩略图；点击可打开 GIF 预览。 */
@Composable
fun ExerciseThumbnail(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val overrideVersion by ExerciseMediaRepository.overrideVersion.collectAsState()
    val media = remember(
        exercise.id,
        exercise.name,
        exercise.bodyPart,
        exercise.equipment,
        exercise.target,
        overrideVersion,
    ) {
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
        val imageUrls = media?.imageUrls.orEmpty()
        if (imageUrls.isNotEmpty()) {
            FallbackAsyncImage(
                urls = imageUrls,
                contentDescription = exercise.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
        }
    }
}

/** 列表里点开的 GIF 预览弹窗；只播放当前一个动作，列表本身不自动播放。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseGifPreviewDialog(
    exercise: ExerciseEntity,
    onDismiss: () -> Unit,
    onReplaceExercise: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val overrideVersion by ExerciseMediaRepository.overrideVersion.collectAsState()
    val media = remember(
        exercise.id,
        exercise.name,
        exercise.bodyPart,
        exercise.equipment,
        exercise.target,
        overrideVersion,
    ) {
        ExerciseMediaRepository.find(context, exercise)
    }
    val gifUrls = media?.gifUrls.orEmpty()
    var bindingImage by remember { mutableStateOf(false) }
    val localImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && !bindingImage) {
            scope.launch {
                bindingImage = true
                val result = withContext(Dispatchers.IO) {
                    ExerciseImageOverrideStore.importFromUri(context, exercise.id, uri)
                }
                bindingImage = false
                Toast.makeText(
                    context,
                    if (result.isSuccess) R.string.media_change_image_success else R.string.media_change_image_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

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
                    text = exercise.shownName,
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
                            imageUrls = media?.imageUrls.orEmpty(),
                            exerciseName = exercise.name,
                            showNoGifLabel = media?.isLocalOverride != true,
                        )
                    } else {
                        GifWithFallback(
                            gifUrls = gifUrls,
                            imageUrls = media?.imageUrls.orEmpty(),
                            exerciseName = exercise.name,
                        )
                    }
                }
                if (media?.isLocalOverride == true) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.media_using_local_image),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(
                        onClick = {
                            localImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        enabled = !bindingImage,
                    ) {
                        Text(stringResource(R.string.media_change_image))
                    }
                    if (media?.isLocalOverride == true) {
                        TextButton(
                            onClick = {
                                ExerciseImageOverrideStore.restoreDefault(context, exercise.id)
                            },
                        ) {
                            Text(stringResource(R.string.media_restore_default))
                        }
                    }
                    if (onReplaceExercise != null) {
                        TextButton(onClick = onReplaceExercise) {
                            Text(stringResource(R.string.media_replace_action))
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }
    }
}

/** 详情页直接自动播放一个动作的 GIF；失败回退静态图。 */
@Composable
fun ExerciseAnimatedMedia(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val overrideVersion by ExerciseMediaRepository.overrideVersion.collectAsState()
    val media = remember(
        exercise.id,
        exercise.name,
        exercise.bodyPart,
        exercise.equipment,
        exercise.target,
        overrideVersion,
    ) {
        ExerciseMediaRepository.find(context, exercise)
    }
    val gifUrls = media?.gifUrls.orEmpty()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (gifUrls.isEmpty()) {
            GifStaticFallback(
                imageUrls = media?.imageUrls.orEmpty(),
                exerciseName = exercise.name,
                showNoGifLabel = media?.isLocalOverride != true,
            )
        } else {
            GifWithFallback(
                gifUrls = gifUrls,
                imageUrls = media?.imageUrls.orEmpty(),
                exerciseName = exercise.name,
            )
        }
    }
}

/** 静态图按候选 URL 依次尝试；全部失败时不抛异常，露出下层占位图标。 */
@Composable
private fun FallbackAsyncImage(
    urls: List<String>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (urls.isEmpty()) return
    val context = LocalContext.current
    var attempt by remember(urls) { mutableIntStateOf(0) }
    var failed by remember(urls) { mutableStateOf(false) }
    if (failed) return
    val index = attempt.coerceIn(0, urls.lastIndex)
    val url = urls[index]
    val request = remember(url) {
        ImageRequest.Builder(context).data(url).crossfade(false).build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        loading = {},
        error = {
            LaunchedEffect(attempt, url) {
                if (attempt < urls.lastIndex) {
                    attempt += 1
                } else {
                    failed = true
                }
            }
        },
    )
}

@Composable
private fun GifWithFallback(
    gifUrls: List<String>,
    imageUrls: List<String>,
    exerciseName: String,
) {
    val context = LocalContext.current
    var attempt by remember(gifUrls) { mutableIntStateOf(0) }
    var failed by remember(gifUrls) { mutableStateOf(false) }

    if (failed) {
        GifStaticFallback(
            imageUrls = imageUrls,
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
    imageUrls: List<String>,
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
        if (imageUrls.isNotEmpty()) {
            FallbackAsyncImage(
                urls = imageUrls,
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
