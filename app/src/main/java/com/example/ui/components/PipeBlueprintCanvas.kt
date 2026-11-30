package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.domain.MeasurementFormatter
import com.example.model.ConduitType
import com.example.model.PipeBendResult
import com.example.model.PipeInputs
import com.example.model.PipeMode
import com.example.model.UnitSystem
import com.example.ui.theme.BlueprintPalette
import com.example.ui.theme.LocalBlueprintPalette
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PipeBlueprintCard(
    inputs: PipeInputs,
    result: PipeBendResult,
    unitSystem: UnitSystem,
    bendProgress: Float,
    onBendProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBlueprintPalette.current
    val textMeasurer = rememberTextMeasurer()
    val animatedBend by animateFloatAsState(
        targetValue = bendProgress,
        animationSpec = spring(stiffness = 360f, dampingRatio = 0.85f),
        label = "pipe_bend"
    )

    val dwgTitle = "DWG // ${inputs.tradeSize.label} ${inputs.conduitType.label} • ${inputs.mode.label.uppercase()}"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipe_blueprint_card"),
        shape = MaterialTheme.shapes.large,
        color = palette.canvasBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                    LegendDot(color = palette.cutStroke, label = "Arrow/Marks")
                    LegendDot(color = palette.foldLine, label = "Center")
                    LegendDot(color = palette.obstacleStroke, label = "Obstacle")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShadcnPill(
                        label = "Flat Marks",
                        selected = bendProgress < 0.5f,
                        onClick = { onBendProgressChange(0f) },
                        modifier = Modifier.testTag("btn_pipe_flat_view")
                    )
                    ShadcnPill(
                        label = "Bent",
                        selected = bendProgress >= 0.5f,
                        onClick = { onBendProgressChange(1f) },
                        modifier = Modifier.testTag("btn_pipe_bent_view")
                    )
                }
            }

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
                        PipeMode.STUB_90 -> drawPipeStub90(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                        PipeMode.OFFSET -> drawPipeOffset(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                        PipeMode.ROLLING_OFFSET -> drawPipeRollingOffset(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                        PipeMode.SADDLE_3PT -> drawPipeSaddle3Pt(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                        PipeMode.SADDLE_4PT -> drawPipeSaddle4Pt(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                        PipeMode.KICK_90 -> drawPipeKick90(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                        PipeMode.PARALLEL -> drawPipeParallelRuns(inputs, result, unitSystem, animatedBend, palette, textMeasurer)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PREVIEW BEND",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dimensionText.copy(alpha = 0.78f)
                )
                Spacer(Modifier.width(10.dp))
                Slider(
                    value = bendProgress,
                    onValueChange = onBendProgressChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pipe_bend_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${(bendProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun DrawScope.drawConduitPolyline(
    points: List<Offset>,
    conduitType: ConduitType,
    palette: BlueprintPalette
) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            lineTo(points[i].x, points[i].y)
        }
    }
    val outerWidth = when (conduitType) {
        ConduitType.EMT -> 11.dp.toPx()
        ConduitType.IMC -> 15.dp.toPx()
        ConduitType.RMC -> 17.dp.toPx()
        ConduitType.PVC -> 14.dp.toPx()
    }
    val midWidth = when (conduitType) {
        ConduitType.EMT -> 7.dp.toPx()
        ConduitType.IMC -> 9.dp.toPx()
        ConduitType.RMC -> 10.dp.toPx()
        ConduitType.PVC -> 10.dp.toPx()
    }
    val sheenWidth = 2.5.dp.toPx()

    val outerColor = when (conduitType) {
        ConduitType.PVC -> palette.obstacleStroke
        ConduitType.RMC -> palette.metalStroke.copy(alpha = 0.95f)
        else -> palette.metalStroke
    }
    val innerColor = when (conduitType) {
        ConduitType.PVC -> palette.obstacleFill
        else -> palette.metalFill
    }

    drawPath(
        path = path,
        color = outerColor,
        style = Stroke(width = outerWidth, cap = StrokeCap.Butt, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = innerColor,
        style = Stroke(width = midWidth, cap = StrokeCap.Butt, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = palette.dimensionText.copy(alpha = 0.22f),
        style = Stroke(width = sheenWidth, cap = StrokeCap.Butt, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = palette.foldLine.copy(alpha = 0.55f),
        style = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
        )
    )

    // Threaded end rings for IMC & RMC
    if (conduitType == ConduitType.IMC || conduitType == ConduitType.RMC) {
        val p0 = points.first()
        val p1 = points[1]
        val d = (p1 - p0)
        val len = kotlin.math.hypot(d.x, d.y).coerceAtLeast(1f)
        val n = Offset(-d.y / len, d.x / len)
        for (step in listOf(4f, 8f, 12f)) {
            val c = p0 + Offset(d.x / len * step.dp.toPx(), d.y / len * step.dp.toPx())
            drawLine(palette.cutStroke.copy(alpha = 0.8f), c - n * 6.5.dp.toPx(), c + n * 6.5.dp.toPx(), 1.3.dp.toPx())
        }
    }
}

private fun DrawScope.drawMarkTick(
    center: Offset,
    normal: Offset,
    color: Color,
    tickHalfLen: Float
) {
    drawLine(
        color = color,
        start = center - normal * tickHalfLen,
        end = center + normal * tickHalfLen,
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(color = color, radius = 4.dp.toPx(), center = center)
}

private fun DrawScope.drawPipeStub90(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val start = Offset(size.width * 0.14f, size.height * 0.72f)
    val mark1X = size.width * 0.42f
    val rot1 = Math.toRadians((-90.0 * bend)).toFloat()
    val seg1End = Offset(mark1X, start.y)

    val stubLen = size.height * 0.46f
    val seg2Dir = Offset(cos(rot1), sin(rot1))
    val p2End = seg1End + seg2Dir * stubLen

    val pts = mutableListOf(start, seg1End)
    if (inputs.backToBackEnabled) {
        val mark2Dist = size.width * 0.25f
        val mark2Pos = seg1End + seg2Dir * mark2Dist
        val rot2 = Math.toRadians((-90.0 * bend * 2.0)).toFloat()
        val seg3Dir = Offset(cos(rot2), sin(rot2))
        val end3 = mark2Pos + seg3Dir * (size.width * 0.22f)
        pts.add(mark2Pos)
        pts.add(end3)

        drawConduitPolyline(pts, inputs.conduitType, palette)
        drawMarkTick(mark2Pos, Offset(-seg2Dir.y, seg2Dir.x), palette.foldLine, 12.dp.toPx())
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Star: ${MeasurementFormatter.format((inputs.backToBackDistMm - result.gainMm).coerceAtLeast(0.0), unit)}",
            center = mark2Pos + Offset(58.dp.toPx(), -14.dp.toPx()),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
    } else {
        pts.add(p2End)
        drawConduitPolyline(pts, inputs.conduitType, palette)
    }

    if (bend > 0.15f) {
        drawAngleArc(seg1End, Offset(1f, 0f), seg2Dir, 22.dp.toPx(), palette.foldLine)
    }

    drawMarkTick(seg1End, Offset(0f, 1f), palette.cutStroke, 14.dp.toPx())
    val stubMarkVal = (inputs.stubHeightMm - result.deductMm).coerceAtLeast(0.0)
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Arrow: ${MeasurementFormatter.format(stubMarkVal, unit)}",
        center = seg1End + Offset(-22.dp.toPx(), 24.dp.toPx()),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Deduct: ${MeasurementFormatter.format(result.deductMm, unit)}",
        center = Offset(size.width * 0.78f, size.height * 0.86f),
        textColor = palette.dimensionText,
        bgColor = palette.canvasBackground.copy(alpha = 0.92f),
        borderColor = palette.gridMajor
    )
}

private fun DrawScope.drawPipeOffset(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val angle = inputs.bendAngleDeg.coerceIn(5.0, 60.0)
    val rad = Math.toRadians(-angle * bend).toFloat()

    val floorY = size.height * 0.78f
    drawLine(palette.obstacleStroke, Offset(0f, floorY), Offset(size.width, floorY), strokeWidth = 1.5.dp.toPx())
    val obsW = size.width * 0.28f
    val obsH = size.height * 0.22f
    drawHatchedPolygon(
        path = Path().apply {
            addRect(Rect(size.width * 0.64f, floorY - obsH, size.width * 0.64f + obsW, floorY))
        },
        fillColor = palette.obstacleFill,
        stripeColor = palette.obstacleStroke.copy(alpha = 0.35f),
        strokeColor = palette.obstacleStroke
    )

    val start = Offset(size.width * 0.08f, floorY - 12.dp.toPx())
    val m1 = Offset(size.width * 0.34f, start.y)
    val diagLen = (obsH / sin(Math.toRadians(angle)).toFloat()).coerceIn(54.dp.toPx(), size.width * 0.36f)
    val d2 = Offset(cos(rad), sin(rad))
    val m2 = m1 + d2 * diagLen
    val end = m2 + Offset(size.width * 0.3f, 0f)

    drawConduitPolyline(listOf(start, m1, m2, end), inputs.conduitType, palette)
    if (bend > 0.15f) {
        drawAngleArc(m1, Offset(1f, 0f), d2, 22.dp.toPx(), palette.foldLine)
    }
    drawMarkTick(m1, Offset(0f, 1f), palette.cutStroke, 13.dp.toPx())
    drawMarkTick(m2, Offset(-d2.y, d2.x), palette.cutStroke, 13.dp.toPx())

    val travel = result.marks.getOrNull(1)?.positionMm?.minus(result.marks.getOrNull(0)?.positionMm ?: 0.0) ?: 0.0
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Travel: ${MeasurementFormatter.format(travel, unit)} (${String.format(Locale.US, "%.2f×", result.multiplier)})",
        center = Offset(size.width * 0.52f, size.height * 0.22f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Shrink: ${MeasurementFormatter.format(result.shrinkageMm, unit)}",
        center = Offset(size.width * 0.25f, size.height * 0.89f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawPipeSaddle3Pt(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val centerAngle = inputs.saddleCenterAngleDeg.coerceIn(20.0, 60.0)
    val outerRad = Math.toRadians((centerAngle / 2.0) * bend).toFloat()

    val baseY = size.height * 0.72f
    val cx = size.width * 0.5f
    val obsRadius = 22.dp.toPx()

    drawCircle(
        color = palette.obstacleFill,
        radius = obsRadius,
        center = Offset(cx, baseY - obsRadius + 8.dp.toPx())
    )
    drawCircle(
        color = palette.obstacleStroke,
        radius = obsRadius,
        center = Offset(cx, baseY - obsRadius + 8.dp.toPx()),
        style = Stroke(1.6.dp.toPx())
    )

    val legLen = size.width * 0.19f
    val peak = Offset(cx, baseY - sin(outerRad) * legLen)
    val markA = Offset(cx - cos(outerRad) * legLen, baseY)
    val markC = Offset(cx + cos(outerRad) * legLen, baseY)
    val start = Offset(size.width * 0.08f, baseY)
    val end = Offset(size.width * 0.92f, baseY)

    drawConduitPolyline(listOf(start, markA, peak, markC, end), inputs.conduitType, palette)
    drawMarkTick(markA, Offset(0f, 1f), palette.cutStroke, 12.dp.toPx())
    drawMarkTick(peak, Offset(0f, 1f), palette.foldLine, 14.dp.toPx())
    drawMarkTick(markC, Offset(0f, 1f), palette.cutStroke, 12.dp.toPx())

    val spacing = (result.marks.getOrNull(2)?.positionMm ?: 0.0) - (result.marks.getOrNull(1)?.positionMm ?: 0.0)
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "A← ${MeasurementFormatter.format(spacing, unit)} →B← ${MeasurementFormatter.format(spacing, unit)} →C",
        center = Offset(cx, size.height * 0.22f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "B: ${MeasurementFormatter.formatAngle(centerAngle)} • A/C: ${MeasurementFormatter.formatAngle(centerAngle / 2.0)}",
        center = Offset(cx, size.height * 0.89f),
        textColor = palette.dimensionText,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.gridMajor
    )
}

private fun DrawScope.drawPipeSaddle4Pt(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val angle = inputs.bendAngleDeg.coerceIn(15.0, 45.0)
    val rad = Math.toRadians(angle * bend).toFloat()
    val baseY = size.height * 0.74f
    val cx = size.width * 0.5f

    val obsW = size.width * 0.24f
    val obsH = 44.dp.toPx()
    drawHatchedPolygon(
        path = Path().apply {
            addRect(Rect(cx - obsW / 2f, baseY - obsH + 8.dp.toPx(), cx + obsW / 2f, baseY + 8.dp.toPx()))
        },
        fillColor = palette.obstacleFill,
        stripeColor = palette.obstacleStroke.copy(alpha = 0.35f),
        strokeColor = palette.obstacleStroke
    )

    val topHalf = obsW * 0.62f
    val legLen = size.width * 0.14f
    val rise = sin(rad) * legLen
    val dx = cos(rad) * legLen

    val b = Offset(cx - topHalf, baseY - rise)
    val c = Offset(cx + topHalf, baseY - rise)
    val a = Offset(b.x - dx, baseY)
    val d = Offset(c.x + dx, baseY)
    val start = Offset(size.width * 0.06f, baseY)
    val end = Offset(size.width * 0.94f, baseY)

    drawConduitPolyline(listOf(start, a, b, c, d, end), inputs.conduitType, palette)
    for (pt in listOf(a, b, c, d)) {
        drawMarkTick(pt, Offset(0f, 1f), palette.cutStroke, 11.dp.toPx())
    }

    val topSpan = (result.marks.getOrNull(2)?.positionMm ?: 0.0) - (result.marks.getOrNull(1)?.positionMm ?: 0.0)
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Top B-C: ${MeasurementFormatter.format(topSpan, unit)} • ${MeasurementFormatter.formatAngle(angle)} bends",
        center = Offset(cx, size.height * 0.22f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "A • B • C • D Marks",
        center = Offset(cx, size.height * 0.89f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawPipeKick90(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val angle = inputs.bendAngleDeg.coerceIn(5.0, 45.0)
    val kickRad = Math.toRadians(-angle * bend).toFloat()
    val stubRot = Math.toRadians(-90.0 * bend).toFloat()

    val start = Offset(size.width * 0.12f, size.height * 0.74f)
    val kickPt = Offset(size.width * 0.36f, start.y)
    val legDir = Offset(cos(kickRad), sin(kickRad))
    val stubPt = kickPt + legDir * (size.width * 0.28f)
    val stubDir = Offset(cos(kickRad + stubRot), sin(kickRad + stubRot))
    val end = stubPt + stubDir * (size.height * 0.34f)

    drawConduitPolyline(listOf(start, kickPt, stubPt, end), inputs.conduitType, palette)
    if (bend > 0.15f) {
        drawAngleArc(kickPt, Offset(1f, 0f), legDir, 22.dp.toPx(), palette.foldLine)
    }
    drawMarkTick(kickPt, Offset(0f, 1f), palette.foldLine, 12.dp.toPx())
    drawMarkTick(stubPt, Offset(-legDir.y, legDir.x), palette.cutStroke, 12.dp.toPx())

    val kickDist = result.marks.getOrNull(1)?.positionMm ?: 0.0
    val stubMark = result.marks.getOrNull(0)?.positionMm ?: 0.0
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Kick from 90°: ${MeasurementFormatter.format(kickDist, unit)} @ ${MeasurementFormatter.formatAngle(angle)}",
        center = Offset(size.width * 0.52f, size.height * 0.22f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "90° Arrow: ${MeasurementFormatter.format(stubMark, unit)}",
        center = Offset(size.width * 0.58f, size.height * 0.89f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawPipeRollingOffset(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val start = Offset(size.width * 0.1f, size.height * 0.72f)
    val m1 = Offset(size.width * 0.34f, size.height * 0.72f)
    val rollShift = Offset(size.width * 0.12f, size.height * 0.14f) * bend
    val riseShift = Offset(0f, -size.height * 0.34f) * bend
    val advance = Offset(size.width * 0.18f, 0f)
    val corner = m1 + advance + rollShift
    val m2 = corner + riseShift
    val end = m2 + Offset(size.width * 0.22f, 0f)

    if (bend > 0.1f) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        drawLine(palette.obstacleStroke, m1 + advance, corner, 1.2.dp.toPx(), pathEffect = dash)
        drawLine(palette.obstacleStroke, corner, m2, 1.2.dp.toPx(), pathEffect = dash)
        drawLine(palette.foldLine.copy(alpha = 0.65f), m1, m2, 1.2.dp.toPx(), pathEffect = dash)
    }

    drawConduitPolyline(listOf(start, m1, m2, end), inputs.conduitType, palette)
    drawMarkTick(m1, Offset(0f, 1f), palette.cutStroke, 12.dp.toPx())
    drawMarkTick(m2, Offset(0f, 1f), palette.cutStroke, 12.dp.toPx())

    val trueOff = kotlin.math.hypot(inputs.offsetHeightMm, inputs.rollHorizontalMm)
    val travel = (result.marks.getOrNull(1)?.positionMm ?: 0.0) - (result.marks.getOrNull(0)?.positionMm ?: 0.0)
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "True 3D: ${MeasurementFormatter.format(trueOff, unit)} • Travel: ${MeasurementFormatter.format(travel, unit)}",
        center = Offset(size.width * 0.52f, size.height * 0.22f),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.foldLine
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "Shrink: ${MeasurementFormatter.format(result.shrinkageMm, unit)}",
        center = Offset(size.width * 0.26f, size.height * 0.89f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}

private fun DrawScope.drawPipeParallelRuns(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    val count = inputs.parallelCount.coerceIn(2, 6)
    val od = inputs.tradeSize.outerDiameterMm(inputs.conduitType)
    val effectiveSpacing = inputs.parallelSpacingMm.coerceAtLeast(od + 6.0)
    val pitch = 18.dp.toPx()
    val startX = size.width * 0.1f
    val baseY = size.height * 0.78f

    if (inputs.parallelIsOffset) {
        val angle = inputs.bendAngleDeg.coerceIn(10.0, 60.0)
        val rad = Math.toRadians(-angle * bend).toFloat()
        val stagger = pitch * kotlin.math.tan(Math.toRadians(angle / 2.0)).toFloat()
        val diagLen = size.width * 0.26f
        val d2 = Offset(cos(rad), sin(rad))

        for (i in 0 until count) {
            val y = baseY - i * (pitch * 0.72f)
            val m1 = Offset(size.width * 0.28f + i * stagger, y)
            val m2 = m1 + d2 * diagLen
            val end = m2 + Offset(size.width * 0.22f, 0f)
            drawConduitPolyline(listOf(Offset(startX, y), m1, m2, end), inputs.conduitType, palette)
            drawMarkTick(m1, Offset(0f, 1f), palette.cutStroke, 7.dp.toPx())
            drawMarkTick(m2, Offset(-d2.y, d2.x), palette.cutStroke, 7.dp.toPx())
        }
        val staggerVal = effectiveSpacing * kotlin.math.tan(Math.toRadians(angle / 2.0))
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Parallel ${count}× Offset • Stagger +${MeasurementFormatter.format(staggerVal, unit)}",
            center = Offset(size.width * 0.52f, size.height * 0.20f),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
    } else {
        // Concentric 90° Parallel Stubs
        val rot = Math.toRadians(-90.0 * bend).toFloat()
        val d2 = Offset(cos(rot), sin(rot))
        for (i in 0 until count) {
            val y = baseY - i * (pitch * 0.72f)
            val xTurn = size.width * 0.42f + i * (pitch * 0.72f)
            val turnPt = Offset(xTurn, y)
            val stubLen = size.height * 0.34f + i * (pitch * 0.72f)
            val endPt = turnPt + d2 * stubLen
            drawConduitPolyline(listOf(Offset(startX, y), turnPt, endPt), inputs.conduitType, palette)
            drawMarkTick(turnPt, Offset(0f, 1f), palette.cutStroke, 7.dp.toPx())
        }
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Concentric ${count}× 90° • Step +${MeasurementFormatter.format(effectiveSpacing, unit)}",
            center = Offset(size.width * 0.52f, size.height * 0.20f),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
    }
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = "C-C Pitch: ${MeasurementFormatter.format(effectiveSpacing, unit)}",
        center = Offset(size.width * 0.28f, size.height * 0.90f),
        textColor = palette.cutStroke,
        bgColor = palette.canvasBackground.copy(alpha = 0.94f),
        borderColor = palette.cutStroke
    )
}
