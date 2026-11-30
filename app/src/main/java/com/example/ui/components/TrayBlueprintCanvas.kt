package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MeasurementFormatter
import com.example.model.BendDirection
import com.example.model.JunctionType
import com.example.model.ReducerAlignment
import com.example.model.TrayCutResult
import com.example.model.TrayInputs
import com.example.model.TrayMode
import com.example.model.UnitSystem
import com.example.model.VerticalBendType
import com.example.ui.theme.BlueprintPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBlueprintPalette
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TrayBlueprintCard(
    inputs: TrayInputs,
    result: TrayCutResult,
    unitSystem: UnitSystem,
    foldProgress: Float,
    onFoldProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBlueprintPalette.current
    val textMeasurer = rememberTextMeasurer()
    val animatedFold by animateFloatAsState(
        targetValue = foldProgress,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
        label = "tray_fold"
    )

    val dwgTitle = when (inputs.mode) {
        TrayMode.TURN -> "DWG // TRAY-${inputs.mode.name} • ${MeasurementFormatter.formatAngle(inputs.angleDeg)} (${inputs.cutsCount}×)"
        TrayMode.OFFSET -> "DWG // TRAY-OFFSET • ${MeasurementFormatter.format(inputs.offsetMm, unitSystem)} @ ${MeasurementFormatter.formatAngle(inputs.angleDeg)}"
        TrayMode.ROLLING_OFFSET -> "DWG // TRAY-ROLL-3D • H=${MeasurementFormatter.format(inputs.offsetMm, unitSystem)} V=${MeasurementFormatter.format(inputs.rollVerticalMm, unitSystem)}"
        TrayMode.VERTICAL_BEND -> "DWG // RISER • ${MeasurementFormatter.formatAngle(inputs.angleDeg)} (${inputs.verticalBendType.label})"
        TrayMode.VERTICAL_OFFSET -> "DWG // VERT-OFFSET • ${MeasurementFormatter.format(inputs.offsetMm, unitSystem)}"
        TrayMode.PARALLEL_RUN -> "DWG // PARALLEL ${inputs.parallelCount}× • ${MeasurementFormatter.formatAngle(inputs.angleDeg)}"
        TrayMode.TEE_CROSS -> "DWG // ${inputs.junctionType.label.uppercase()} • ${MeasurementFormatter.format(inputs.branchWidthMm, unitSystem)}"
        TrayMode.REDUCER -> "DWG // REDUCER • ${MeasurementFormatter.format(inputs.widthMm, unitSystem)} → ${MeasurementFormatter.format(inputs.narrowWidthMm, unitSystem)}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tray_blueprint_card"),
        shape = MaterialTheme.shapes.large,
        color = palette.canvasBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Blueprint HUD bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegendDot(color = palette.cutStroke, label = "Cut")
                    LegendDot(color = palette.foldLine, label = "Fold")
                    LegendDot(color = palette.keepRail, label = "Keep")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShadcnPill(
                        label = "Flat Cut",
                        selected = foldProgress < 0.5f,
                        onClick = { onFoldProgressChange(0f) },
                        modifier = Modifier.testTag("btn_tray_flat_view")
                    )
                    ShadcnPill(
                        label = "Bent",
                        selected = foldProgress >= 0.5f,
                        onClick = { onFoldProgressChange(1f) },
                        modifier = Modifier.testTag("btn_tray_bent_view")
                    )
                }
            }

            // Blueprint Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp)
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, palette.gridMajor, RoundedCornerShape(10.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBlueprintGrid(palette)
                    drawDrawingTitleBadge(textMeasurer, dwgTitle, palette)
                    when (inputs.mode) {
                        TrayMode.TURN -> drawTrayTurn(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.OFFSET -> drawTrayOffset(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.ROLLING_OFFSET -> drawTrayRollingOffset(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.VERTICAL_BEND -> drawVerticalBend(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.VERTICAL_OFFSET -> drawVerticalOffset(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.PARALLEL_RUN -> drawTrayParallelRun(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.TEE_CROSS -> drawTeeCross(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                        TrayMode.REDUCER -> drawReducer(inputs, result, unitSystem, animatedFold, palette, textMeasurer)
                    }
                }
            }

            // Interactive fold scrub slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PREVIEW FOLD",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dimensionText.copy(alpha = 0.78f)
                )
                Spacer(Modifier.width(10.dp))
                Slider(
                    value = foldProgress,
                    onValueChange = onFoldProgressChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tray_fold_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${(foldProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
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
            color = LocalBlueprintPalette.current.dimensionText.copy(alpha = 0.8f)
        )
    }
}

internal fun DrawScope.drawBlueprintGrid(palette: BlueprintPalette) {
    // Subtle radial blueprint vignette
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.gridMinor.copy(alpha = 0.45f),
                palette.canvasBackground
            ),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = size.maxDimension * 0.75f
        )
    )

    val minor = 18.dp.toPx()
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

    // Corner CAD registration ticks
    val m = 8.dp.toPx()
    val t = 8.dp.toPx()
    val c = palette.foldLine.copy(alpha = 0.55f)
    drawLine(c, Offset(m, m), Offset(m + t, m), 1.2.dp.toPx())
    drawLine(c, Offset(m, m), Offset(m, m + t), 1.2.dp.toPx())
    drawLine(c, Offset(size.width - m, m), Offset(size.width - m - t, m), 1.2.dp.toPx())
    drawLine(c, Offset(size.width - m, m), Offset(size.width - m, m + t), 1.2.dp.toPx())
    drawLine(c, Offset(m, size.height - m), Offset(m + t, size.height - m), 1.2.dp.toPx())
    drawLine(c, Offset(m, size.height - m), Offset(m, size.height - m - t), 1.2.dp.toPx())
    drawLine(c, Offset(size.width - m, size.height - m), Offset(size.width - m - t, size.height - m), 1.2.dp.toPx())
    drawLine(c, Offset(size.width - m, size.height - m), Offset(size.width - m, size.height - m - t), 1.2.dp.toPx())
}

internal fun DrawScope.drawDrawingTitleBadge(
    textMeasurer: TextMeasurer,
    title: String,
    palette: BlueprintPalette
) {
    val measured = textMeasurer.measure(
        text = title,
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 9.5f.sp,
            color = palette.dimensionText.copy(alpha = 0.78f)
        )
    )
    val padX = 7.dp.toPx()
    val padY = 3.dp.toPx()
    val x = 10.dp.toPx()
    val y = 8.dp.toPx()
    drawRoundRect(
        color = palette.canvasBackground.copy(alpha = 0.85f),
        topLeft = Offset(x, y),
        size = Size(measured.size.width + padX * 2, measured.size.height + padY * 2),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = palette.gridMajor,
        topLeft = Offset(x, y),
        size = Size(measured.size.width + padX * 2, measured.size.height + padY * 2),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(0.8.dp.toPx())
    )
    drawText(measured, topLeft = Offset(x + padX, y + padY))
}

internal fun DrawScope.drawHatchedPolygon(
    path: Path,
    fillColor: Color,
    stripeColor: Color,
    strokeColor: Color
) {
    drawPath(path, fillColor)
    clipPath(path) {
        val step = 7.dp.toPx()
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
    // Start arrowhead
    drawLine(color, start, Offset(start.x + ux * head + px * head * 0.55f, start.y + uy * head + py * head * 0.55f), 1.2.dp.toPx())
    drawLine(color, start, Offset(start.x + ux * head - px * head * 0.55f, start.y + uy * head - py * head * 0.55f), 1.2.dp.toPx())
    // End arrowhead
    drawLine(color, end, Offset(end.x - ux * head + px * head * 0.55f, end.y - uy * head + py * head * 0.55f), 1.2.dp.toPx())
    drawLine(color, end, Offset(end.x - ux * head - px * head * 0.55f, end.y - uy * head - py * head * 0.55f), 1.2.dp.toPx())
}

internal fun DrawScope.drawAngleArc(
    vertex: Offset,
    dir1: Offset,
    dir2: Offset,
    radius: Float,
    color: Color
) {
    val a1 = Math.toDegrees(atan2(dir1.y.toDouble(), dir1.x.toDouble())).toFloat()
    val a2 = Math.toDegrees(atan2(dir2.y.toDouble(), dir2.x.toDouble())).toFloat()
    var sweep = a2 - a1
    if (sweep > 180f) sweep -= 360f
    if (sweep < -180f) sweep += 360f

    drawArc(
        color = color,
        startAngle = a1,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(vertex.x - radius, vertex.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round)
    )
}

internal fun DrawScope.drawLabelPill(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    textColor: Color,
    bgColor: Color,
    borderColor: Color = Color.Transparent,
    fontSizeSp: Float = 10f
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
    val padX = 6.dp.toPx()
    val padY = 2.5.dp.toPx()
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
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )
    if (borderColor != Color.Transparent) {
        drawRoundRect(
            color = borderColor,
            topLeft = topLeft,
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            style = Stroke(0.9.dp.toPx())
        )
    }
    drawText(
        textLayoutResult = result,
        topLeft = Offset(topLeft.x + padX, topLeft.y + padY)
    )
}

private fun DrawScope.drawPerforationRow(
    start: Offset,
    dir: Offset,
    perp: Offset,
    length: Float,
    trayWidth: Float,
    color: Color
) {
    val slotStep = 18.dp.toPx()
    val slotLen = 8.dp.toPx()
    val slotH = 3.2.dp.toPx()
    var s = slotStep * 0.7f
    while (s < length - slotStep * 0.7f) {
        val c1 = start + dir * s + perp * (trayWidth * 0.27f)
        val cMid = start + dir * s + perp * (trayWidth * 0.5f)
        val c2 = start + dir * s + perp * (trayWidth * 0.73f)
        for (c in listOf(c1, cMid, c2)) {
            val p = Path().apply {
                val hl = slotLen / 2f
                val hh = slotH / 2f
                moveTo(c.x - dir.x * hl - perp.x * hh, c.y - dir.y * hl - perp.y * hh)
                lineTo(c.x + dir.x * hl - perp.x * hh, c.y + dir.y * hl - perp.y * hh)
                lineTo(c.x + dir.x * hl + perp.x * hh, c.y + dir.y * hl + perp.y * hh)
                lineTo(c.x - dir.x * hl + perp.x * hh, c.y - dir.y * hl + perp.y * hh)
                close()
            }
            drawPath(p, color)
        }
        s += slotStep
    }
}

private fun DrawScope.drawTrayTurn(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val cuts = inputs.cutsCount.coerceIn(1, 3)
    val totalDeg = inputs.angleDeg.coerceIn(5.0, 135.0)
    val perCutDeg = totalDeg / cuts
    val sign = if (inputs.direction == BendDirection.RIGHT) 1f else -1f
    val currentPerCutRad = Math.toRadians(perCutDeg * fold).toFloat() * sign

    val trayW = min(size.height * 0.30f, 70.dp.toPx())
    val notchHalfPx = (trayW * kotlin.math.tan(Math.toRadians(perCutDeg / 2.0)).toFloat())
        .coerceIn(10.dp.toPx(), trayW * 0.9f)
    val segGapPx = if (cuts > 1) 24.dp.toPx() else 0f

    val startX = size.width * 0.10f
    val baseY = if (inputs.direction == BendDirection.RIGHT) size.height * 0.36f else size.height * 0.68f
    val leadLen = size.width * 0.25f

    var curHinge = Offset(startX, baseY)
    var curDir = Offset(1f, 0f)
    fun perpFor(d: Offset): Offset = if (sign > 0) Offset(-d.y, d.x) else Offset(d.y, -d.x)

    val firstPivot = curHinge + curDir * leadLen
    val p0 = perpFor(curDir)
    val cutEdge0 = firstPivot + p0 * trayW - curDir * (notchHalfPx * (1f - fold))

    val incomingPath = Path().apply {
        moveTo(curHinge.x, curHinge.y)
        lineTo(firstPivot.x, firstPivot.y)
        lineTo(cutEdge0.x, cutEdge0.y)
        lineTo(curHinge.x + p0.x * trayW, curHinge.y + p0.y * trayW)
        close()
    }
    drawPath(incomingPath, palette.metalFill)
    drawPath(incomingPath, palette.metalStroke, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
    drawPerforationRow(curHinge, curDir, p0, leadLen - notchHalfPx, trayW, palette.metalSlot)
    drawLine(palette.keepRail, curHinge, firstPivot, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)

    curHinge = firstPivot

    for (i in 0 until cuts) {
        val nextAngle = currentPerCutRad
        val nextDir = Offset(
            curDir.x * cos(nextAngle) - curDir.y * sin(nextAngle),
            curDir.x * sin(nextAngle) + curDir.y * cos(nextAngle)
        )
        val pCur = perpFor(curDir)
        val pNext = perpFor(nextDir)

        if (fold < 0.97f) {
            val wedgeTip = curHinge
            val wLeft = curHinge + pCur * trayW - curDir * (notchHalfPx * (1f - fold))
            val wRight = curHinge + pNext * trayW + nextDir * (notchHalfPx * (1f - fold))
            val wedgePath = Path().apply {
                moveTo(wedgeTip.x, wedgeTip.y)
                lineTo(wLeft.x, wLeft.y)
                lineTo(wRight.x, wRight.y)
                close()
            }
            drawHatchedPolygon(
                path = wedgePath,
                fillColor = palette.cutFill,
                stripeColor = palette.cutStroke.copy(alpha = 0.45f),
                strokeColor = palette.cutStroke
            )

            val midEnd = Offset((wLeft.x + wRight.x) / 2f, (wLeft.y + wRight.y) / 2f)
            drawLine(
                color = palette.foldLine,
                start = wedgeTip,
                end = midEnd,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
            )

            if (i == 0) {
                val dimOffset = pCur * 14.dp.toPx()
                drawDimensionArrow(wLeft + dimOffset, wRight + dimOffset, palette.cutStroke)
                val cText = "±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)} (${MeasurementFormatter.format(result.totalNotchMm, unit)})"
                drawLabelPill(
                    textMeasurer = textMeasurer,
                    text = cText,
                    center = midEnd + dimOffset * 2.1f,
                    textColor = palette.cutStroke,
                    bgColor = palette.canvasBackground.copy(alpha = 0.94f),
                    borderColor = palette.cutStroke
                )
            }
        } else if (i == 0) {
            drawAngleArc(curHinge, curDir, nextDir, 24.dp.toPx(), palette.foldLine)
        }

        val segLen = if (i < cuts - 1) segGapPx + 2f * notchHalfPx else size.width * 0.28f
        val endHinge = curHinge + nextDir * segLen
        val startInner = curHinge + pNext * trayW + nextDir * (notchHalfPx * (1f - fold))
        val endInner = if (i < cuts - 1) {
            endHinge + pNext * trayW - nextDir * (notchHalfPx * (1f - fold))
        } else {
            endHinge + pNext * trayW
        }

        val segPath = Path().apply {
            moveTo(curHinge.x, curHinge.y)
            lineTo(endHinge.x, endHinge.y)
            lineTo(endInner.x, endInner.y)
            lineTo(startInner.x, startInner.y)
            close()
        }
        drawPath(segPath, palette.metalFill)
        drawPath(segPath, palette.metalStroke, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
        drawPerforationRow(
            start = curHinge + nextDir * (notchHalfPx * (1f - fold)),
            dir = nextDir,
            perp = pNext,
            length = segLen - notchHalfPx,
            trayWidth = trayW,
            color = palette.metalSlot
        )
        drawLine(palette.keepRail, curHinge, endHinge, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)

        curHinge = endHinge
        curDir = nextDir
    }

    val keepPos = Offset(startX + leadLen * 0.45f, baseY - sign * 15.dp.toPx())
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "KEEP (HINGE)",
        center = keepPos,
        textColor = palette.keepRail,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.keepRail
    )
}

private fun DrawScope.drawTrayOffset(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
    val sign = if (inputs.direction == BendDirection.RIGHT) 1f else -1f
    val rad = Math.toRadians(angle * fold).toFloat() * sign

    val trayW = min(size.height * 0.25f, 54.dp.toPx())
    val notchHalf = (trayW * kotlin.math.tan(Math.toRadians(angle / 2.0)).toFloat())
        .coerceIn(8.dp.toPx(), trayW * 0.85f)
    val midSpan = size.width * 0.25f

    val start = Offset(size.width * 0.08f, size.height * (if (sign > 0) 0.36f else 0.66f))
    val d1 = Offset(1f, 0f)
    val p1 = if (sign > 0) Offset(0f, 1f) else Offset(0f, -1f)

    val pivot1 = start + d1 * (size.width * 0.21f)
    val cut1L = pivot1 + p1 * trayW - d1 * (notchHalf * (1f - fold))

    val s1Path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(pivot1.x, pivot1.y)
        lineTo(cut1L.x, cut1L.y)
        lineTo(start.x + p1.x * trayW, start.y + p1.y * trayW)
        close()
    }
    drawPath(s1Path, palette.metalFill)
    drawPath(s1Path, palette.metalStroke, style = Stroke(1.5.dp.toPx()))
    drawPerforationRow(start, d1, p1, (pivot1.x - start.x) - notchHalf, trayW, palette.metalSlot)
    drawLine(palette.keepRail, start, pivot1, strokeWidth = 3.dp.toPx())

    val d2 = Offset(cos(rad), sin(rad))
    val p2 = if (sign > 0) Offset(-d2.y, d2.x) else Offset(d2.y, -d2.x)
    val cut1R = pivot1 + p2 * trayW + d2 * (notchHalf * (1f - fold))

    if (fold < 0.97f) {
        drawHatchedPolygon(
            path = Path().apply {
                moveTo(pivot1.x, pivot1.y)
                lineTo(cut1L.x, cut1L.y)
                lineTo(cut1R.x, cut1R.y)
                close()
            },
            fillColor = palette.cutFill,
            stripeColor = palette.cutStroke.copy(alpha = 0.45f),
            strokeColor = palette.cutStroke
        )
    }

    val endSeg2Pivot1 = pivot1 + d2 * midSpan
    val pivot2 = endSeg2Pivot1 + p2 * trayW
    val cut2L = endSeg2Pivot1 - d2 * (notchHalf * (1f - fold))

    val s2Path = Path().apply {
        moveTo(pivot1.x, pivot1.y)
        lineTo(cut2L.x, cut2L.y)
        lineTo(pivot2.x, pivot2.y)
        lineTo(cut1R.x, cut1R.y)
        close()
    }
    drawPath(s2Path, palette.metalFill)
    drawPath(s2Path, palette.metalStroke, style = Stroke(1.5.dp.toPx()))
    drawLine(palette.keepRail, cut1R, pivot2, strokeWidth = 3.dp.toPx())

    val d3 = Offset(1f, 0f)
    val p3 = if (sign > 0) Offset(0f, -1f) else Offset(0f, 1f)
    val cut2R = pivot2 + p3 * trayW + d3 * (notchHalf * (1f - fold))
    val endOut = pivot2 + d3 * (size.width * 0.24f)

    if (fold < 0.97f) {
        drawHatchedPolygon(
            path = Path().apply {
                moveTo(pivot2.x, pivot2.y)
                lineTo(cut2L.x, cut2L.y)
                lineTo(cut2R.x, cut2R.y)
                close()
            },
            fillColor = palette.cutFill,
            stripeColor = palette.cutStroke.copy(alpha = 0.45f),
            strokeColor = palette.cutStroke
        )
    }

    val s3Path = Path().apply {
        moveTo(pivot2.x, pivot2.y)
        lineTo(endOut.x, endOut.y)
        lineTo(endOut.x + p3.x * trayW, endOut.y + p3.y * trayW)
        lineTo(cut2R.x, cut2R.y)
        close()
    }
    drawPath(s3Path, palette.metalFill)
    drawPath(s3Path, palette.metalStroke, style = Stroke(1.5.dp.toPx()))
    drawPerforationRow(pivot2 + d3 * notchHalf, d3, p3, (endOut.x - pivot2.x) - notchHalf, trayW, palette.metalSlot)
    drawLine(palette.keepRail, pivot2, endOut, strokeWidth = 3.dp.toPx())

    val c1 = pivot1 + p1 * (trayW * 0.5f)
    val c2 = endSeg2Pivot1 + p2 * (trayW * 0.5f)
    drawDimensionArrow(c1, c2, palette.foldLine)
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "C-C: ${MeasurementFormatter.format(result.centerToCenterMm, unit)}",
        center = Offset((c1.x + c2.x) / 2f, size.height * 0.22f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Notch: ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}",
        center = Offset(size.width * 0.28f, size.height * 0.88f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawVerticalBend(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val isInside = inputs.verticalBendType == VerticalBendType.INSIDE_RISE
    val angle = inputs.angleDeg.coerceIn(5.0, 90.0)
    val cuts = inputs.cutsCount.coerceIn(1, 3)
    val perCut = angle / cuts
    val sign = if (isInside) -1f else 1f

    val railH = min(size.height * 0.22f, 42.dp.toPx())
    val notchHalf = (railH * kotlin.math.tan(Math.toRadians(perCut / 2.0)).toFloat())
        .coerceIn(7.dp.toPx(), railH * 0.9f)

    var hinge = Offset(size.width * 0.12f, if (isInside) size.height * 0.76f else size.height * 0.36f)
    var dir = Offset(1f, 0f)
    val lead = size.width * 0.26f
    fun topNormal(d: Offset): Offset = Offset(d.y, -d.x)

    val p1 = hinge + dir * lead
    val n0 = topNormal(dir)
    val top0 = hinge + n0 * railH
    val cut0L = if (isInside) p1 + n0 * railH - dir * (notchHalf * (1f - fold)) else p1 + n0 * railH

    val firstPath = Path().apply {
        moveTo(hinge.x, hinge.y)
        lineTo(p1.x, p1.y)
        lineTo(cut0L.x, cut0L.y)
        lineTo(top0.x, top0.y)
        close()
    }
    drawPath(firstPath, palette.metalFill)
    drawPath(firstPath, palette.metalStroke, style = Stroke(1.6.dp.toPx()))
    drawLine(palette.keepRail, hinge, p1, strokeWidth = 3.2.dp.toPx())

    hinge = p1
    val segGap = if (cuts > 1) 24.dp.toPx() else 0f

    for (i in 0 until cuts) {
        val rot = Math.toRadians(perCut * fold).toFloat() * sign
        val nextDir = Offset(
            dir.x * cos(rot) - dir.y * sin(rot),
            dir.x * sin(rot) + dir.y * cos(rot)
        )
        val nCur = topNormal(dir)
        val nNext = topNormal(nextDir)

        if (isInside) {
            if (fold < 0.97f) {
                val wL = hinge + nCur * railH - dir * (notchHalf * (1f - fold))
                val wR = hinge + nNext * railH + nextDir * (notchHalf * (1f - fold))
                drawHatchedPolygon(
                    path = Path().apply {
                        moveTo(hinge.x, hinge.y)
                        lineTo(wL.x, wL.y)
                        lineTo(wR.x, wR.y)
                        close()
                    },
                    fillColor = palette.cutFill,
                    stripeColor = palette.cutStroke.copy(alpha = 0.45f),
                    strokeColor = palette.cutStroke
                )
            }
        } else {
            val wL = hinge + nCur * railH
            val wR = hinge + nNext * railH
            if (fold > 0.05f) {
                drawHatchedPolygon(
                    path = Path().apply {
                        moveTo(hinge.x, hinge.y)
                        lineTo(wL.x, wL.y)
                        lineTo(wR.x, wR.y)
                        close()
                    },
                    fillColor = palette.cutFill,
                    stripeColor = palette.cutStroke.copy(alpha = 0.45f),
                    strokeColor = palette.cutStroke
                )
            } else {
                drawLine(palette.cutStroke, hinge, wL, strokeWidth = 2.4.dp.toPx())
            }
        }

        val segLen = if (i < cuts - 1) segGap + 2f * notchHalf else size.width * 0.28f
        val endHinge = hinge + nextDir * segLen
        val startTop = if (isInside) hinge + nNext * railH + nextDir * (notchHalf * (1f - fold)) else hinge + nNext * railH
        val endTop = if (i < cuts - 1 && isInside) {
            endHinge + nNext * railH - nextDir * (notchHalf * (1f - fold))
        } else {
            endHinge + nNext * railH
        }
        drawPath(
            Path().apply {
                moveTo(hinge.x, hinge.y)
                lineTo(endHinge.x, endHinge.y)
                lineTo(endTop.x, endTop.y)
                lineTo(startTop.x, startTop.y)
                close()
            },
            palette.metalFill
        )
        drawLine(palette.keepRail, hinge, endHinge, strokeWidth = 3.2.dp.toPx())
        drawLine(palette.metalStroke, startTop, endTop, strokeWidth = 1.6.dp.toPx())

        hinge = endHinge
        dir = nextDir
    }

    drawLabelPill(
        textMeasurer = textMeasurer,
        text = if (isInside) "Rail V-Cut ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}" else "Opens Gap ${MeasurementFormatter.format(result.totalNotchMm, unit)}",
        center = Offset(size.width * 0.68f, size.height * 0.88f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.cutStroke
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "KEEP BASE HINGE",
        center = Offset(size.width * 0.24f, size.height * 0.88f),
        textColor = palette.keepRail,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.keepRail
    )
}

private fun DrawScope.drawVerticalOffset(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val isUp = inputs.verticalBendType == VerticalBendType.INSIDE_RISE
    val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
    val sign = if (isUp) -1f else 1f
    val rot = Math.toRadians(angle * fold).toFloat() * sign

    val railH = min(size.height * 0.17f, 34.dp.toPx())
    val start = Offset(size.width * 0.1f, if (isUp) size.height * 0.74f else size.height * 0.36f)
    val p1 = start + Offset(size.width * 0.22f, 0f)
    val d2 = Offset(cos(rot), sin(rot))
    val span = size.width * 0.28f
    val p2 = p1 + d2 * span
    val end = p2 + Offset(size.width * 0.24f, 0f)

    val segs = listOf(start to p1, p1 to p2, p2 to end)
    for ((a, b) in segs) {
        val dir = (b - a).let { v ->
            val len = hypot(v.x, v.y).coerceAtLeast(1f)
            Offset(v.x / len, v.y / len)
        }
        val n = Offset(dir.y, -dir.x)
        drawPath(
            Path().apply {
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                lineTo(b.x + n.x * railH, b.y + n.y * railH)
                lineTo(a.x + n.x * railH, a.y + n.y * railH)
                close()
            },
            palette.metalFill
        )
        drawLine(palette.keepRail, a, b, strokeWidth = 2.8.dp.toPx())
        drawLine(palette.metalStroke, a + n * railH, b + n * railH, strokeWidth = 1.6.dp.toPx())
    }

    drawCircle(palette.cutStroke, radius = 4.5.dp.toPx(), center = Offset(p1.x, p1.y - railH))
    drawCircle(palette.cutStroke, radius = 4.5.dp.toPx(), center = Offset(p2.x + d2.y * railH, p2.y - d2.x * railH))
    drawDimensionArrow(p1, p2, palette.foldLine)

    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "C-C: ${MeasurementFormatter.format(result.centerToCenterMm, unit)} • ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}",
        center = Offset(size.width * 0.5f, size.height * 0.22f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Elev. Offset: ${MeasurementFormatter.format(inputs.offsetMm, unit)}",
        center = Offset(size.width * 0.5f, size.height * 0.89f),
        textColor = palette.dimensionText,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.gridMajor
    )
}

private fun DrawScope.drawTeeCross(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val isCross = inputs.junctionType == JunctionType.CROSS
    val mainH = min(size.height * 0.25f, 56.dp.toPx())
    val ratio = (inputs.branchWidthMm / inputs.widthMm.coerceAtLeast(50.0)).toFloat().coerceIn(0.35f, 1.3f)
    val branchW = (mainH * ratio).coerceIn(32.dp.toPx(), size.width * 0.36f)
    val tabPx = 10.dp.toPx()

    val cx = size.width * 0.5f
    val cy = if (isCross) size.height * 0.54f else if (inputs.direction == BendDirection.RIGHT) size.height * 0.38f else size.height * 0.66f

    val mainLeft = size.width * 0.1f
    val mainRight = size.width * 0.9f
    drawRect(palette.metalFill, Offset(mainLeft, cy - mainH / 2f), Size(mainRight - mainLeft, mainH))
    drawRect(palette.metalStroke, Offset(mainLeft, cy - mainH / 2f), Size(mainRight - mainLeft, mainH), style = Stroke(1.6.dp.toPx()))
    drawPerforationRow(Offset(mainLeft, cy - mainH / 2f), Offset(1f, 0f), Offset(0f, 1f), mainRight - mainLeft, mainH, palette.metalSlot)

    val slideOffset = (1f - fold) * 24.dp.toPx()
    val drawBranchDown = isCross || inputs.direction == BendDirection.RIGHT
    val drawBranchUp = isCross || inputs.direction == BendDirection.LEFT

    if (drawBranchDown) {
        val railY = cy + mainH / 2f
        val cutPath = Path().apply {
            addRect(androidx.compose.ui.geometry.Rect(cx - branchW / 2f - tabPx, railY - 4.dp.toPx(), cx + branchW / 2f + tabPx, railY + 4.dp.toPx()))
        }
        drawHatchedPolygon(cutPath, palette.cutFill, palette.cutStroke.copy(alpha = 0.45f), palette.cutStroke)
        val branchTop = railY + slideOffset
        drawRect(palette.metalFill, Offset(cx - branchW / 2f, branchTop), Size(branchW, size.height - branchTop - 12.dp.toPx()))
        drawRect(palette.metalStroke, Offset(cx - branchW / 2f, branchTop), Size(branchW, size.height - branchTop - 12.dp.toPx()), style = Stroke(1.6.dp.toPx()))
    }

    if (drawBranchUp) {
        val railY = cy - mainH / 2f
        val cutPath = Path().apply {
            addRect(androidx.compose.ui.geometry.Rect(cx - branchW / 2f - tabPx, railY - 4.dp.toPx(), cx + branchW / 2f + tabPx, railY + 4.dp.toPx()))
        }
        drawHatchedPolygon(cutPath, palette.cutFill, palette.cutStroke.copy(alpha = 0.45f), palette.cutStroke)
        val branchBottom = railY - slideOffset
        val branchTop = 28.dp.toPx()
        drawRect(palette.metalFill, Offset(cx - branchW / 2f, branchTop), Size(branchW, (branchBottom - branchTop).coerceAtLeast(10f)))
        drawRect(palette.metalStroke, Offset(cx - branchW / 2f, branchTop), Size(branchW, (branchBottom - branchTop).coerceAtLeast(10f)), style = Stroke(1.6.dp.toPx()))
    }

    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Opening: ${MeasurementFormatter.format(result.totalNotchMm, unit)} (+${MeasurementFormatter.format(inputs.spliceTabMm, unit)} tabs)",
        center = Offset(cx, cy),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawReducer(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val wideH = min(size.height * 0.50f, 102.dp.toPx())
    val ratio = (inputs.narrowWidthMm / inputs.widthMm.coerceAtLeast(50.0)).toFloat().coerceIn(0.25f, 0.92f)
    val narrowH = wideH * ratio
    val cy = size.height * 0.54f

    val wideTop = cy - wideH / 2f
    val wideBot = cy + wideH / 2f
    val (narTop, narBot) = when (inputs.reducerAlignment) {
        ReducerAlignment.CENTER -> (cy - narrowH / 2f) to (cy + narrowH / 2f)
        ReducerAlignment.LEFT_FLUSH -> wideTop to (wideTop + narrowH)
        ReducerAlignment.RIGHT_FLUSH -> (wideBot - narrowH) to wideBot
    }

    val x0 = size.width * 0.1f
    val x1 = size.width * 0.34f
    val x2 = size.width * 0.66f
    val x3 = size.width * 0.9f

    if (fold < 0.95f) {
        drawHatchedPolygon(
            path = Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(x1, wideTop, x2, wideBot))
            },
            fillColor = palette.cutFill,
            stripeColor = palette.cutStroke.copy(alpha = 0.4f),
            strokeColor = palette.cutStroke.copy(alpha = 0.5f)
        )
    }

    val path = Path().apply {
        moveTo(x0, wideTop)
        lineTo(x1, wideTop)
        lineTo(x2, narTop)
        lineTo(x3, narTop)
        lineTo(x3, narBot)
        lineTo(x2, narBot)
        lineTo(x1, wideBot)
        lineTo(x0, wideBot)
        close()
    }
    drawPath(path, palette.metalFill)
    drawPath(path, palette.metalStroke, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
    drawPerforationRow(Offset(x0, wideTop), Offset(1f, 0f), Offset(0f, 1f), x1 - x0, wideH, palette.metalSlot)
    drawLine(palette.cutStroke, Offset(x1, wideTop), Offset(x2, narTop), strokeWidth = 2.6.dp.toPx())
    drawLine(palette.cutStroke, Offset(x1, wideBot), Offset(x2, narBot), strokeWidth = 2.6.dp.toPx())

    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "W1=${MeasurementFormatter.format(inputs.widthMm, unit)}",
        center = Offset(x0 + 34.dp.toPx(), size.height * 0.22f),
        textColor = palette.dimensionText,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.gridMajor
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Taper: ${MeasurementFormatter.format(result.diagonalCutLengthMm, unit)}",
        center = Offset((x1 + x2) / 2f, size.height * 0.89f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.cutStroke
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "W2=${MeasurementFormatter.format(inputs.narrowWidthMm, unit)}",
        center = Offset(x3 - 34.dp.toPx(), size.height * 0.22f),
        textColor = palette.keepRail,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.keepRail
    )
}

private fun DrawScope.drawTrayRollingOffset(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    // 3D Isometric projection of Horizontal Roll + Vertical Rise
    val pStart = Offset(size.width * 0.12f, size.height * 0.72f)
    val pBend1 = Offset(size.width * 0.34f, size.height * 0.72f)
    val dx = size.width * 0.28f
    val hShift = Offset(dx * 0.45f, size.height * 0.14f) * fold
    val vShift = Offset(0f, -size.height * 0.36f) * fold
    val pCornerH = pBend1 + Offset(dx * 0.65f, 0f) + hShift
    val pBend2 = pCornerH + vShift
    val pEnd = pBend2 + Offset(size.width * 0.22f, 0f)

    // 3D reference box dashed lines
    if (fold > 0.1f) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        drawLine(palette.obstacleStroke, pBend1 + Offset(dx * 0.65f, 0f), pCornerH, 1.2.dp.toPx(), pathEffect = dash)
        drawLine(palette.obstacleStroke, pCornerH, pBend2, 1.2.dp.toPx(), pathEffect = dash)
        drawLine(palette.foldLine.copy(alpha = 0.7f), pBend1, pBend2, 1.4.dp.toPx(), pathEffect = dash)
    }

    // Draw tray ribbon along polyline
    val halfW = 11.dp.toPx()
    val pts = listOf(pStart, pBend1, pBend2, pEnd)
    for (i in 0 until pts.size - 1) {
        val a = pts[i]
        val b = pts[i + 1]
        val d = b - a
        val len = hypot(d.x, d.y).coerceAtLeast(1f)
        val n = Offset(-d.y / len, d.x / len)
        val seg = Path().apply {
            moveTo(a.x - n.x * halfW, a.y - n.y * halfW)
            lineTo(b.x - n.x * halfW, b.y - n.y * halfW)
            lineTo(b.x + n.x * halfW, b.y + n.y * halfW)
            lineTo(a.x + n.x * halfW, a.y + n.y * halfW)
            close()
        }
        drawPath(seg, palette.metalFill)
        drawPath(seg, palette.metalStroke, style = Stroke(1.5.dp.toPx()))
    }
    drawCircle(palette.cutStroke, 4.5.dp.toPx(), pBend1)
    drawCircle(palette.cutStroke, 4.5.dp.toPx(), pBend2)

    val trueOffset = hypot(inputs.offsetMm, inputs.rollVerticalMm)
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "True 3D: ${MeasurementFormatter.format(trueOffset, unit)} • C-C: ${MeasurementFormatter.format(result.centerToCenterMm, unit)}",
        center = Offset(size.width * 0.52f, size.height * 0.20f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "V-Cut ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}",
        center = Offset(size.width * 0.25f, size.height * 0.89f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawTrayParallelRun(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val count = inputs.parallelCount.coerceIn(2, 5)
    val angle = inputs.angleDeg.coerceIn(10.0, if (inputs.parallelIsOffset) 60.0 else 90.0)
    val rad = Math.toRadians(angle * fold).toFloat()
    val trayW = min(size.height * 0.11f, 20.dp.toPx())
    val gap = 5.dp.toPx()
    val pitch = trayW + gap

    val startX = size.width * 0.08f
    val baseY = size.height * 0.80f
    val baseLead = size.width * 0.22f
    val staggerPx = (pitch * kotlin.math.tan(Math.toRadians(angle / 2.0)).toFloat())

    for (i in 0 until count) {
        val y = baseY - i * pitch
        val pivotX = startX + baseLead + i * staggerPx
        val p0 = Offset(startX, y)
        val p1 = Offset(pivotX, y)
        val d2 = Offset(cos(-rad), sin(-rad))
        val leg2 = if (inputs.parallelIsOffset) size.width * 0.22f else size.width * 0.28f
        val p2 = p1 + d2 * leg2

        val n1 = Offset(0f, -1f)
        val n2 = Offset(-d2.y, d2.x)
        // Incoming tray
        val r1 = Path().apply {
            moveTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
            lineTo(p1.x + n1.x * trayW, p1.y + n1.y * trayW)
            lineTo(p0.x + n1.x * trayW, p0.y + n1.y * trayW)
            close()
        }
        drawPath(r1, palette.metalFill)
        drawPath(r1, palette.metalStroke, style = Stroke(1.3.dp.toPx()))
        // Diagonal or turned leg
        val r2 = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p2.x - n2.x * trayW, p2.y - n2.y * trayW)
            lineTo(p1.x - n2.x * trayW, p1.y - n2.y * trayW)
            close()
        }
        drawPath(r2, palette.metalFill)
        drawPath(r2, palette.metalStroke, style = Stroke(1.3.dp.toPx()))

        if (inputs.parallelIsOffset) {
            val p3 = p2 + Offset(size.width * 0.20f, 0f)
            val r3 = Path().apply {
                moveTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p3.x + n1.x * trayW, p3.y + n1.y * trayW)
                lineTo(p2.x + n1.x * trayW, p2.y + n1.y * trayW)
                close()
            }
            drawPath(r3, palette.metalFill)
            drawPath(r3, palette.metalStroke, style = Stroke(1.3.dp.toPx()))
            drawCircle(palette.cutStroke, 2.8.dp.toPx(), p2)
        }

        drawCircle(palette.cutStroke, 3.dp.toPx(), p1)
    }

    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Stagger / Tray: +${MeasurementFormatter.format(result.centerToCenterMm, unit)} ($count×)",
        center = Offset(size.width * 0.55f, size.height * 0.20f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "V-Cut ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)} each",
        center = Offset(size.width * 0.28f, size.height * 0.90f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}
