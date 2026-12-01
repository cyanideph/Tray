package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.MeasurementFormatter
import com.example.model.UnitSystem
import com.example.ui.theme.BlueprintPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBlueprintPalette
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class CadLayerOptions(
    val showDimensions: Boolean = true,
    val showRuler: Boolean = true,
    val showToolOverlay: Boolean = true
)

data class RulerMark(
    val positionMm: Double,
    val label: String,
    val isPrimary: Boolean = true
)

@Composable
fun CadViewportCard(
    cardTestTag: String,
    dwgTitle: String,
    scaleSpecText: String,
    legendItems: List<Pair<Color, String>>,
    flatLabel: String,
    bentLabel: String,
    flatButtonTestTag: String,
    bentButtonTestTag: String,
    sliderLabel: String,
    sliderTestTag: String,
    progress: Float,
    onProgressChange: (Float) -> Unit,
    overlayToggleLabel: String,
    modifier: Modifier = Modifier,
    onDrawCad: DrawScope.(animatedProgress: Float, palette: BlueprintPalette, textMeasurer: TextMeasurer, layers: CadLayerOptions) -> Unit
) {
    val palette = LocalBlueprintPalette.current
    val textMeasurer = rememberTextMeasurer()

    var isPlaying by remember { mutableStateOf(false) }
    var playDirection by remember { mutableFloatStateOf(1f) }
    var layers by remember { mutableStateOf(CadLayerOptions()) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var showFullscreen by remember { mutableStateOf(false) }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.86f),
        label = "cad_progress"
    )

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var animVal = progress
        playDirection = if (animVal >= 0.96f) -1f else 1f
        while (isPlaying) {
            delay(24L)
            val next = animVal + 0.022f * playDirection
            if (next >= 1f) {
                animVal = 1f
                onProgressChange(1f)
                delay(550L)
                playDirection = -1f
            } else if (next <= 0f) {
                animVal = 0f
                onProgressChange(0f)
                delay(550L)
                playDirection = 1f
            } else {
                animVal = next
                onProgressChange(next)
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(cardTestTag),
        shape = MaterialTheme.shapes.large,
        color = palette.canvasBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top HUD: Legend + Flat / Bent Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    legendItems.forEach { (color, label) ->
                        LegendDot(color = color, label = label)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShadcnPill(
                        label = flatLabel,
                        selected = progress < 0.5f,
                        onClick = {
                            isPlaying = false
                            onProgressChange(0f)
                        },
                        modifier = Modifier.testTag(flatButtonTestTag)
                    )
                    ShadcnPill(
                        label = bentLabel,
                        selected = progress >= 0.5f,
                        onClick = {
                            isPlaying = false
                            onProgressChange(1f)
                        },
                        modifier = Modifier.testTag(bentButtonTestTag)
                    )
                }
            }

            // Interactive CAD Drawing Canvas
            InteractiveCadSurface(
                dwgTitle = dwgTitle,
                scaleSpecText = scaleSpecText,
                zoom = zoom,
                pan = pan,
                isFullscreen = false,
                onTransform = { z, p ->
                    zoom = z
                    pan = p
                },
                onResetView = {
                    zoom = 1f
                    pan = Offset.Zero
                },
                onToggleFullscreen = { showFullscreen = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .padding(horizontal = 8.dp)
            ) {
                onDrawCad(animatedProgress, palette, textMeasurer, layers)
            }

            // Layer & Playback Controls Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 12.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_cad_play_anim")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause animation" else "Play bend animation",
                        tint = if (isPlaying) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = sliderLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dimensionText.copy(alpha = 0.78f)
                )
                Spacer(Modifier.width(8.dp))
                Slider(
                    value = progress,
                    onValueChange = {
                        isPlaying = false
                        onProgressChange(it)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(sliderTestTag),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // CAD Layer Filter Bar (Dimensions / Tape Ruler / Tool-Rungs Overlay)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CadLayerChip(
                    label = "Dims",
                    active = layers.showDimensions,
                    onClick = { layers = layers.copy(showDimensions = !layers.showDimensions) }
                )
                CadLayerChip(
                    label = "Tape Ruler",
                    active = layers.showRuler,
                    onClick = { layers = layers.copy(showRuler = !layers.showRuler) }
                )
                CadLayerChip(
                    label = overlayToggleLabel,
                    active = layers.showToolOverlay,
                    onClick = { layers = layers.copy(showToolOverlay = !layers.showToolOverlay) }
                )
                Text(
                    text = "Pinch to zoom • Double-tap reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dimensionText.copy(alpha = 0.55f),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }

    if (showFullscreen) {
        FullscreenCadDialog(
            dwgTitle = dwgTitle,
            scaleSpecText = scaleSpecText,
            legendItems = legendItems,
            flatLabel = flatLabel,
            bentLabel = bentLabel,
            progress = progress,
            animatedProgress = animatedProgress,
            isPlaying = isPlaying,
            layers = layers,
            overlayToggleLabel = overlayToggleLabel,
            onTogglePlay = { isPlaying = !isPlaying },
            onProgressChange = {
                isPlaying = false
                onProgressChange(it)
            },
            onUpdateLayers = { layers = it },
            onDismiss = { showFullscreen = false },
            onDrawCad = { p, pal, tm, ly -> onDrawCad(p, pal, tm, ly) }
        )
    }
}

@Composable
private fun CadLayerChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
            )
        ) {
            Text(
                text = if (active) "✓ $label" else label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun InteractiveCadSurface(
    dwgTitle: String,
    scaleSpecText: String,
    zoom: Float,
    pan: Offset,
    isFullscreen: Boolean,
    onTransform: (Float, Offset) -> Unit,
    onResetView: () -> Unit,
    onToggleFullscreen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    drawContent: DrawScope.() -> Unit
) {
    val palette = LocalBlueprintPalette.current
    val textMeasurer = rememberTextMeasurer()

    val currentZoom by rememberUpdatedState(zoom)
    val currentPan by rememberUpdatedState(pan)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, palette.gridMajor, RoundedCornerShape(10.dp))
            .background(palette.canvasBackground)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onResetView() })
            }
            .pointerInput(isFullscreen) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var curZoom = currentZoom
                    var curPan = currentPan
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val allowDrag = isFullscreen || pointerCount >= 2 || curZoom > 1.03f
                        if (allowDrag) {
                            val zChange = event.calculateZoom()
                            val pChange = event.calculatePan()
                            if (zChange != 1f || pChange != Offset.Zero) {
                                curZoom = (curZoom * zChange).coerceIn(0.85f, 4.0f)
                                val maxPanX = size.width * 0.45f * curZoom
                                val maxPanY = size.height * 0.45f * curZoom
                                curPan = if (curZoom <= 1.01f && !isFullscreen) {
                                    Offset.Zero
                                } else {
                                    Offset(
                                        x = (curPan.x + pChange.x).coerceIn(-maxPanX, maxPanX),
                                        y = (curPan.y + pChange.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                }
                                onTransform(curZoom, curPan)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBlueprintGrid(palette)
            withTransform({
                translate(left = pan.x, top = pan.y)
                scale(
                    scaleX = zoom,
                    scaleY = zoom,
                    pivot = Offset(size.width / 2f, size.height / 2f)
                )
            }) {
                drawContent()
            }
            drawDrawingTitleBadge(textMeasurer, dwgTitle, scaleSpecText, palette)
        }

        // Top-right Viewport HUD (Zoom %, Reset, Fullscreen)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (zoom > 1.04f || pan != Offset.Zero) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = palette.canvasBackground.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, palette.gridMajor)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f×", zoom),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.foldLine,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
                IconButton(
                    onClick = onResetView,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_cad_reset_view")
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Reset CAD zoom",
                        tint = palette.dimensionText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (onToggleFullscreen != null) {
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_cad_fullscreen")
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Expand CAD blueprint",
                        tint = palette.dimensionText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenCadDialog(
    dwgTitle: String,
    scaleSpecText: String,
    legendItems: List<Pair<Color, String>>,
    flatLabel: String,
    bentLabel: String,
    progress: Float,
    animatedProgress: Float,
    isPlaying: Boolean,
    layers: CadLayerOptions,
    overlayToggleLabel: String,
    onTogglePlay: () -> Unit,
    onProgressChange: (Float) -> Unit,
    onUpdateLayers: (CadLayerOptions) -> Unit,
    onDismiss: () -> Unit,
    onDrawCad: DrawScope.(Float, BlueprintPalette, TextMeasurer, CadLayerOptions) -> Unit
) {
    val palette = LocalBlueprintPalette.current
    val textMeasurer = rememberTextMeasurer()
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            shape = MaterialTheme.shapes.large,
            color = palette.canvasBackground,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        legendItems.forEach { (c, l) -> LegendDot(c, l) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ShadcnPill(flatLabel, progress < 0.5f, { onProgressChange(0f) })
                        ShadcnPill(bentLabel, progress >= 0.5f, { onProgressChange(1f) })
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close fullscreen CAD", tint = palette.dimensionText)
                        }
                    }
                }

                InteractiveCadSurface(
                    dwgTitle = dwgTitle,
                    scaleSpecText = scaleSpecText,
                    zoom = zoom,
                    pan = pan,
                    isFullscreen = true,
                    onTransform = { z, p -> zoom = z; pan = p },
                    onResetView = { zoom = 1f; pan = Offset.Zero },
                    onToggleFullscreen = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    onDrawCad(animatedProgress, palette, textMeasurer, layers)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = progress,
                        onValueChange = onProgressChange,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CadLayerChip("Dims", layers.showDimensions) {
                        onUpdateLayers(layers.copy(showDimensions = !layers.showDimensions))
                    }
                    CadLayerChip("Tape Ruler", layers.showRuler) {
                        onUpdateLayers(layers.copy(showRuler = !layers.showRuler))
                    }
                    CadLayerChip(overlayToggleLabel, layers.showToolOverlay) {
                        onUpdateLayers(layers.copy(showToolOverlay = !layers.showToolOverlay))
                    }
                }
            }
        }
    }
}

@Composable
internal fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalBlueprintPalette.current.dimensionText.copy(alpha = 0.84f)
        )
    }
}

internal fun DrawScope.drawBlueprintGrid(palette: BlueprintPalette) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.gridMinor.copy(alpha = 0.55f),
                palette.canvasBackground
            ),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = size.maxDimension * 0.78f
        )
    )

    val minor = 16.dp.toPx()
    var x = 0f
    while (x <= size.width) {
        val isMajor = ((x / minor).toInt() % 4 == 0)
        drawLine(
            color = if (isMajor) palette.gridMajor else palette.gridMinor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (isMajor) 1.dp.toPx() else 0.5.dp.toPx()
        )
        x += minor
    }
    var y = 0f
    while (y <= size.height) {
        val isMajor = ((y / minor).toInt() % 4 == 0)
        drawLine(
            color = if (isMajor) palette.gridMajor else palette.gridMinor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (isMajor) 1.dp.toPx() else 0.5.dp.toPx()
        )
        y += minor
    }

    // Precision CAD border + corner registration reticles
    val m = 7.dp.toPx()
    val t = 9.dp.toPx()
    val c = palette.foldLine.copy(alpha = 0.55f)
    drawLine(c, Offset(m, m), Offset(m + t, m), 1.3.dp.toPx())
    drawLine(c, Offset(m, m), Offset(m, m + t), 1.3.dp.toPx())
    drawLine(c, Offset(size.width - m, m), Offset(size.width - m - t, m), 1.3.dp.toPx())
    drawLine(c, Offset(size.width - m, m), Offset(size.width - m, m + t), 1.3.dp.toPx())
    drawLine(c, Offset(m, size.height - m), Offset(m + t, size.height - m), 1.3.dp.toPx())
    drawLine(c, Offset(m, size.height - m), Offset(m, size.height - m - t), 1.3.dp.toPx())
    drawLine(c, Offset(size.width - m, size.height - m), Offset(size.width - m - t, size.height - m), 1.3.dp.toPx())
    drawLine(c, Offset(size.width - m, size.height - m), Offset(size.width - m, size.height - m - t), 1.3.dp.toPx())
}

internal fun DrawScope.drawDrawingTitleBadge(
    textMeasurer: TextMeasurer,
    title: String,
    scaleSpecText: String,
    palette: BlueprintPalette
) {
    val measured = textMeasurer.measure(
        text = title,
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.2f.sp,
            color = palette.dimensionText.copy(alpha = 0.88f)
        )
    )
    val subMeasured = textMeasurer.measure(
        text = scaleSpecText,
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 8.2f.sp,
            color = palette.foldLine.copy(alpha = 0.85f)
        )
    )
    val padX = 7.dp.toPx()
    val padY = 3.5.dp.toPx()
    val boxW = maxOf(measured.size.width, subMeasured.size.width) + padX * 2
    val boxH = measured.size.height + subMeasured.size.height + padY * 2 + 1.dp.toPx()
    val x = 10.dp.toPx()
    val y = 8.dp.toPx()

    drawRoundRect(
        color = palette.canvasBackground.copy(alpha = 0.9f),
        topLeft = Offset(x, y),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(5.dp.toPx())
    )
    drawRoundRect(
        color = palette.gridMajor,
        topLeft = Offset(x, y),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(5.dp.toPx()),
        style = Stroke(0.9.dp.toPx())
    )
    drawText(measured, topLeft = Offset(x + padX, y + padY))
    drawText(subMeasured, topLeft = Offset(x + padX, y + padY + measured.size.height + 1.dp.toPx()))
}

internal fun DrawScope.drawHatchedPolygon(
    path: Path,
    fillColor: Color,
    stripeColor: Color,
    strokeColor: Color
) {
    drawPath(path, fillColor)
    clipPath(path) {
        val step = 6.5.dp.toPx()
        var offset = -size.height
        while (offset < size.width + size.height) {
            drawLine(
                color = stripeColor,
                start = Offset(offset, 0f),
                end = Offset(offset + size.height, size.height),
                strokeWidth = 1.dp.toPx()
            )
            offset += step
        }
    }
    drawPath(path, strokeColor, style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
}

internal fun DrawScope.drawDimensionArrow(
    start: Offset,
    end: Offset,
    color: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux
    val head = 5.dp.toPx()

    drawLine(color, start, end, strokeWidth = 1.2.dp.toPx())
    drawLine(color, start, Offset(start.x + ux * head + px * head * 0.55f, start.y + uy * head + py * head * 0.55f), 1.2.dp.toPx())
    drawLine(color, start, Offset(start.x + ux * head - px * head * 0.55f, start.y + uy * head - py * head * 0.55f), 1.2.dp.toPx())
    drawLine(color, end, Offset(end.x - ux * head + px * head * 0.55f, end.y - uy * head + py * head * 0.55f), 1.2.dp.toPx())
    drawLine(color, end, Offset(end.x - ux * head - px * head * 0.55f, end.y - uy * head - py * head * 0.55f), 1.2.dp.toPx())
}

/**
 * Draws full CAD extension (witness) lines from two part anchor points out along [outNormal]
 * by [extensionPx], connects them with a dimension arrow, and places a centered text pill.
 */
internal fun DrawScope.drawCadExtensionDimension(
    p1: Offset,
    p2: Offset,
    outNormal: Offset,
    extensionPx: Float,
    label: String,
    color: Color,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    labelOffsetPx: Float = 0f
) {
    val gap = 3.dp.toPx()
    val sign = if (extensionPx >= 0f) 1f else -1f
    val d1Start = p1 + outNormal * (gap * sign)
    val d2Start = p2 + outNormal * (gap * sign)
    val d1End = p1 + outNormal * extensionPx
    val d2End = p2 + outNormal * extensionPx
    val overshoot = outNormal * (3.5.dp.toPx() * sign)

    drawLine(color.copy(alpha = 0.65f), d1Start, d1End + overshoot, 0.9.dp.toPx())
    drawLine(color.copy(alpha = 0.65f), d2Start, d2End + overshoot, 0.9.dp.toPx())
    drawDimensionArrow(d1End, d2End, color)

    val mid = Offset((d1End.x + d2End.x) / 2f, (d1End.y + d2End.y) / 2f) + outNormal * labelOffsetPx
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = label,
        center = mid,
        textColor = color,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = color,
        fontSizeSp = 9.2f
    )
}

internal fun DrawScope.drawAngleArc(
    vertex: Offset,
    dir1: Offset,
    dir2: Offset,
    radius: Float,
    color: Color,
    label: String? = null,
    textMeasurer: TextMeasurer? = null,
    palette: BlueprintPalette? = null
) {
    val a1 = Math.toDegrees(atan2(dir1.y.toDouble(), dir1.x.toDouble())).toFloat()
    val a2 = Math.toDegrees(atan2(dir2.y.toDouble(), dir2.x.toDouble())).toFloat()
    var sweep = a2 - a1
    if (sweep > 180f) sweep -= 360f
    if (sweep < -180f) sweep += 360f
    if (kotlin.math.abs(sweep) < 1f) return

    drawArc(
        color = color,
        startAngle = a1,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(vertex.x - radius, vertex.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
    )

    if (label != null && textMeasurer != null && palette != null) {
        val midRad = Math.toRadians((a1 + sweep * 0.5f).toDouble()).toFloat()
        val labelPos = Offset(
            vertex.x + cos(midRad) * (radius + 14.dp.toPx()),
            vertex.y + sin(midRad) * (radius + 14.dp.toPx())
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = label,
            center = labelPos,
            textColor = color,
            bgColor = palette.canvasBackground.copy(alpha = 0.92f),
            borderColor = color.copy(alpha = 0.7f),
            fontSizeSp = 8.8f
        )
    }
}

internal fun DrawScope.drawTapeMeasureRuler(
    marks: List<RulerMark>,
    unit: UnitSystem,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    if (marks.isEmpty()) return
    val y = size.height - 20.dp.toPx()
    val left = size.width * 0.08f
    val right = size.width * 0.92f
    val span = (right - left).coerceAtLeast(40f)
    val maxPos = (marks.maxOf { it.positionMm } * 1.15).coerceAtLeast(100.0)

    // Tape ribbon bar
    drawRoundRect(
        color = palette.metalFill.copy(alpha = 0.85f),
        topLeft = Offset(left, y - 5.dp.toPx()),
        size = Size(span, 12.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx())
    )
    drawLine(palette.dimensionLine.copy(alpha = 0.65f), Offset(left, y - 5.dp.toPx()), Offset(right, y - 5.dp.toPx()), 1.dp.toPx())

    // Minor graduation ticks along tape
    for (i in 0..20) {
        val tx = left + span * (i / 20f)
        val th = if (i % 5 == 0) 6.dp.toPx() else 3.dp.toPx()
        drawLine(palette.dimensionLine.copy(alpha = 0.35f), Offset(tx, y - 5.dp.toPx()), Offset(tx, y - 5.dp.toPx() + th), 0.8.dp.toPx())
    }

    // Zero datum tick
    drawLine(palette.keepRail, Offset(left, y - 9.dp.toPx()), Offset(left, y + 7.dp.toPx()), 1.6.dp.toPx())

    // Mark pins
    marks.forEachIndexed { idx, mark ->
        val frac = (mark.positionMm / maxPos).toFloat().coerceIn(0.05f, 0.96f)
        val mx = left + span * frac
        val c = if (mark.isPrimary) palette.cutStroke else palette.foldLine
        drawLine(c, Offset(mx, y - 12.dp.toPx()), Offset(mx, y + 6.dp.toPx()), 1.8.dp.toPx())
        drawCircle(c, 3.2.dp.toPx(), Offset(mx, y - 12.dp.toPx()))
        val labelY = if (idx % 2 == 0) y - 24.dp.toPx() else y - 37.dp.toPx()
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "${mark.label}: ${MeasurementFormatter.format(mark.positionMm, unit)}",
            center = Offset(mx, labelY),
            textColor = c,
            bgColor = palette.canvasBackground.copy(alpha = 0.95f),
            borderColor = c,
            fontSizeSp = 8.4f
        )
    }
}

internal fun DrawScope.drawLabelPill(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    textColor: Color,
    bgColor: Color,
    borderColor: Color = Color.Transparent,
    fontSizeSp: Float = 9.5f
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            color = textColor
        )
    )
    val padX = 5.5.dp.toPx()
    val padY = 2.2.dp.toPx()
    val pillW = result.size.width + padX * 2
    val pillH = result.size.height + padY * 2
    val topLeft = Offset(
        (center.x - pillW / 2f).coerceIn(6f, (size.width - pillW - 6f).coerceAtLeast(6f)),
        (center.y - pillH / 2f).coerceIn(6f, (size.height - pillH - 6f).coerceAtLeast(6f))
    )
    drawRoundRect(
        color = bgColor,
        topLeft = topLeft,
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(4.5.dp.toPx())
    )
    if (borderColor != Color.Transparent) {
        drawRoundRect(
            color = borderColor,
            topLeft = topLeft,
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(4.5.dp.toPx()),
            style = Stroke(0.9.dp.toPx())
        )
    }
    drawText(
        textLayoutResult = result,
        topLeft = Offset(topLeft.x + padX, topLeft.y + padY)
    )
}
