package com.example.gymlog.ui.stats

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathHitTester
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import com.example.gymlog.data.MuscleGroupCount
import com.example.gymlog.data.StatsMuscleClassifier
import com.example.gymlog.data.StatsMuscleRegion
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import org.xml.sax.InputSource
import kotlin.math.min

internal data class RawMuscleGroup(
    val id: String,
    val pathData: List<String>,
)

internal data class RawMuscleSvg(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val groups: List<RawMuscleGroup>,
)

/** 解析 assets 中按 `<g id="...">` 分组的开源人体肌肉 SVG（MIT: MuscleMap）。 */
internal fun parseMuscleSvg(xml: String): RawMuscleSvg {
    val document = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(InputSource(StringReader(xml)))
    val root = document.documentElement
    val viewBoxParts = root.getAttribute("viewBox")
        .trim()
        .split(Regex("\\s+"))
        .mapNotNull { it.toFloatOrNull() }
    val viewBoxWidth = viewBoxParts.getOrNull(2)?.takeIf { it > 0f } ?: 1024f
    val viewBoxHeight = viewBoxParts.getOrNull(3)?.takeIf { it > 0f } ?: 1536f
    val groupNodes = root.getElementsByTagName("g")
    val groups = ArrayList<RawMuscleGroup>(groupNodes.length)
    for (index in 0 until groupNodes.length) {
        val group = groupNodes.item(index) as? Element ?: continue
        val id = group.getAttribute("id").trim()
        if (id.isEmpty()) continue
        val paths = ArrayList<String>()
        val children = group.childNodes
        for (childIndex in 0 until children.length) {
            val child = children.item(childIndex) as? Element ?: continue
            if (!child.tagName.equals("path", ignoreCase = true)) continue
            val d = child.getAttribute("d").trim()
            if (d.isNotEmpty()) paths += d
        }
        if (paths.isNotEmpty()) groups += RawMuscleGroup(id = id, pathData = paths)
    }
    return RawMuscleSvg(
        viewBoxWidth = viewBoxWidth,
        viewBoxHeight = viewBoxHeight,
        groups = groups,
    )
}

private data class DrawableMuscleGroup(
    val id: String,
    val paths: List<Path>,
)

private data class DrawableMuscleSvg(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val outline: List<Path>,
    val groups: List<DrawableMuscleGroup>,
)

private fun RawMuscleSvg.toDrawable(): DrawableMuscleSvg {
    val drawableGroups = groups.map { group ->
        DrawableMuscleGroup(
            id = group.id,
            paths = group.pathData.map { data -> PathParser().parsePathString(data).toPath() },
        )
    }
    return DrawableMuscleSvg(
        viewBoxWidth = viewBoxWidth,
        viewBoxHeight = viewBoxHeight,
        outline = drawableGroups.firstOrNull { it.id == BODY_OUTLINE_ID }?.paths.orEmpty(),
        groups = drawableGroups.filterNot { it.id == BODY_OUTLINE_ID },
    )
}

private fun loadMuscleSvg(context: Context, assetName: String): DrawableMuscleSvg =
    context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { reader ->
        parseMuscleSvg(reader.readText()).toDrawable()
    }

internal const val BODY_OUTLINE_ID = "BODY_OUTLINE"

/** 将 SVG 中语义肌肉组 id 映射到统计页现有聚合区域，避免重复维护训练量。 */
internal fun muscleSvgGroupToRegion(groupId: String): StatsMuscleRegion? = when (groupId) {
    "CHEST" -> StatsMuscleRegion.CHEST
    "LATS", "TRAPEZIUS", "RHOMBOIDS", "BACK_LOWER" -> StatsMuscleRegion.BACK
    "SHOULDERS_FRONT", "SHOULDERS_SIDE", "SHOULDERS_REAR" -> StatsMuscleRegion.SHOULDERS
    "BICEPS", "TRICEPS", "FOREARMS" -> StatsMuscleRegion.ARMS
    "CORE", "OBLIQUES" -> StatsMuscleRegion.ABS
    "GLUTES" -> StatsMuscleRegion.GLUTES
    "QUADS", "HAMSTRINGS", "ADDUCTORS", "ABDUCTORS" -> StatsMuscleRegion.THIGHS
    "CALVES" -> StatsMuscleRegion.CALVES
    else -> null
}

/** 直接复用统计页已聚合的 MuscleGroupCount 列表，不查询仓储、不重新统计组数。 */
internal fun groupSetsByRegion(groups: List<MuscleGroupCount>): Map<StatsMuscleRegion, Int> =
    groups.mapNotNull { group ->
        StatsMuscleClassifier.regionFor(group.label)?.let { region -> region to group.sets }
    }.groupBy({ it.first }, { it.second }).mapValues { (_, values) -> values.sum() }

internal fun muscleHeatColor(
    untrainedColor: Color,
    trainedColor: Color,
    fraction: Float,
): Color = lerp(
    untrainedColor,
    trainedColor,
    (0.18f + 0.82f * fraction.coerceIn(0f, 1f)),
)

/** Canvas 点击坐标 → SVG viewBox 坐标；点击空白/边界外返回 null。 */
internal fun mapTapToViewBox(
    tapX: Float,
    tapY: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    viewBoxWidth: Float,
    viewBoxHeight: Float,
): Offset? {
    if (canvasWidth <= 0f || canvasHeight <= 0f || viewBoxWidth <= 0f || viewBoxHeight <= 0f) {
        return null
    }
    val scaleFactor = min(canvasWidth / viewBoxWidth, canvasHeight / viewBoxHeight)
    val offsetX = (canvasWidth - viewBoxWidth * scaleFactor) / 2f
    val offsetY = (canvasHeight - viewBoxHeight * scaleFactor) / 2f
    val x = (tapX - offsetX) / scaleFactor
    val y = (tapY - offsetY) / scaleFactor
    if (x < 0f || y < 0f || x > viewBoxWidth || y > viewBoxHeight) return null
    return Offset(x, y)
}

@OptIn(ExperimentalComposeUiApi::class)
private fun hitTestMuscleRegion(body: DrawableMuscleSvg, svgPoint: Offset): StatsMuscleRegion? {
    for (group in body.groups.asReversed()) {
        val hit = group.paths.any { path ->
            runCatching {
                val tester = PathHitTester()
                tester.updatePath(path)
                tester.contains(svgPoint)
            }.getOrDefault(false)
        }
        if (hit) {
            muscleSvgGroupToRegion(group.id)?.let { return it }
        }
    }
    return null
}

/**
 * 正面、背面同时显示的 SVG 肌肉热力图。
 * 点击任一具体肌群区域命中后回调对应 StatsMuscleRegion；点击轮廓外空白回调 null。
 */
@Composable
fun MuscleSvgHeatmap(
    primaryGroups: List<MuscleGroupCount>,
    assistanceGroups: List<MuscleGroupCount>,
    selectedRegion: StatsMuscleRegion?,
    onRegionClick: (StatsMuscleRegion?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val frontResult by produceState<Result<DrawableMuscleSvg>?>(null, key1 = "muscle_front.svg") {
        value = withContext(Dispatchers.IO) {
            runCatching { loadMuscleSvg(context, "muscle_front.svg") }
        }
    }
    val backResult by produceState<Result<DrawableMuscleSvg>?>(null, key1 = "muscle_back.svg") {
        value = withContext(Dispatchers.IO) {
            runCatching { loadMuscleSvg(context, "muscle_back.svg") }
        }
    }
    val primarySets = remember(primaryGroups) { groupSetsByRegion(primaryGroups) }
    val assistanceSets = remember(assistanceGroups) { groupSetsByRegion(assistanceGroups) }
    val maxPrimary = primarySets.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val maxAssistance = assistanceSets.values.maxOrNull()?.coerceAtLeast(1) ?: 1

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        MuscleSideColumn(
            label = stringResource(R.string.stats_body_front),
            result = frontResult,
            primarySets = primarySets,
            assistanceSets = assistanceSets,
            maxPrimary = maxPrimary,
            maxAssistance = maxAssistance,
            selectedRegion = selectedRegion,
            onRegionClick = onRegionClick,
            modifier = Modifier.weight(1f),
        )
        MuscleSideColumn(
            label = stringResource(R.string.stats_body_back),
            result = backResult,
            primarySets = primarySets,
            assistanceSets = assistanceSets,
            maxPrimary = maxPrimary,
            maxAssistance = maxAssistance,
            selectedRegion = selectedRegion,
            onRegionClick = onRegionClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MuscleSideColumn(
    label: String,
    result: Result<DrawableMuscleSvg>?,
    primarySets: Map<StatsMuscleRegion, Int>,
    assistanceSets: Map<StatsMuscleRegion, Int>,
    maxPrimary: Int,
    maxAssistance: Int,
    selectedRegion: StatsMuscleRegion?,
    onRegionClick: (StatsMuscleRegion?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1024f / 1536f),
            contentAlignment = Alignment.Center,
        ) {
            when {
                result == null -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                )
                result.isFailure -> Text(
                    text = stringResource(R.string.stats_muscle_svg_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    val body = result.getOrNull() ?: return@Box
                    MuscleBodyCanvas(
                        body = body,
                        primarySets = primarySets,
                        assistanceSets = assistanceSets,
                        maxPrimary = maxPrimary,
                        maxAssistance = maxAssistance,
                        selectedRegion = selectedRegion,
                        onRegionClick = onRegionClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.size(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MuscleBodyCanvas(
    body: DrawableMuscleSvg,
    primarySets: Map<StatsMuscleRegion, Int>,
    assistanceSets: Map<StatsMuscleRegion, Int>,
    maxPrimary: Int,
    maxAssistance: Int,
    selectedRegion: StatsMuscleRegion?,
    onRegionClick: (StatsMuscleRegion?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val untrainedColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val secondaryColor = colorScheme.tertiary
    val bodyBaseColor = colorScheme.surfaceVariant
    val strokeColor = colorScheme.outline.copy(alpha = 0.45f)
    val selectedStrokeColor = colorScheme.onSurface
    val currentOnRegionClick by rememberUpdatedState(onRegionClick)

    Canvas(
        modifier = modifier.pointerInput(body, selectedRegion) {
            detectTapGestures { tap ->
                val svgPoint = mapTapToViewBox(
                    tapX = tap.x,
                    tapY = tap.y,
                    canvasWidth = size.width.toFloat(),
                    canvasHeight = size.height.toFloat(),
                    viewBoxWidth = body.viewBoxWidth,
                    viewBoxHeight = body.viewBoxHeight,
                )
                currentOnRegionClick(svgPoint?.let { hitTestMuscleRegion(body, it) })
            }
        },
    ) {
        val scaleFactor = min(
            size.width / body.viewBoxWidth,
            size.height / body.viewBoxHeight,
        ).coerceAtLeast(0.0001f)
        val offsetX = (size.width - body.viewBoxWidth * scaleFactor) / 2f
        val offsetY = (size.height - body.viewBoxHeight * scaleFactor) / 2f
        val outlineStroke = 1.dp.toPx() / scaleFactor
        val highlightStroke = 2.4.dp.toPx() / scaleFactor
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
            translate(left = offsetX / scaleFactor, top = offsetY / scaleFactor) {
                body.outline.forEach { path ->
                    drawPath(path = path, color = bodyBaseColor)
                }
                body.groups.forEach { group ->
                    val region = muscleSvgGroupToRegion(group.id)
                    val fill = when {
                        region == null -> untrainedColor
                        (primarySets[region] ?: 0) > 0 -> {
                            val count = primarySets.getValue(region)
                            muscleHeatColor(
                                untrainedColor = untrainedColor,
                                trainedColor = primaryColor,
                                fraction = count.toFloat() / maxPrimary,
                            )
                        }
                        (assistanceSets[region] ?: 0) > 0 -> {
                            val count = assistanceSets.getValue(region)
                            muscleHeatColor(
                                untrainedColor = untrainedColor,
                                trainedColor = secondaryColor,
                                fraction = count.toFloat() / maxAssistance,
                            )
                        }
                        else -> untrainedColor
                    }
                    group.paths.forEach { path ->
                        drawPath(path = path, color = fill)
                    }
                }
                body.groups.forEach { group ->
                    val region = muscleSvgGroupToRegion(group.id)
                    group.paths.forEach { path ->
                        drawPath(
                            path = path,
                            color = strokeColor,
                            style = Stroke(width = outlineStroke),
                        )
                    }
                    if (region != null && region == selectedRegion) {
                        group.paths.forEach { path ->
                            drawPath(
                                path = path,
                                color = selectedStrokeColor,
                                style = Stroke(width = highlightStroke),
                            )
                        }
                    }
                }
            }
        }
    }
}
