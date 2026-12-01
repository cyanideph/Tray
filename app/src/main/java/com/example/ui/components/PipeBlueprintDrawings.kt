package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.dp
import com.example.domain.MeasurementFormatter
import com.example.model.ConduitType
import com.example.model.PipeBendResult
import com.example.model.PipeInputs
import com.example.model.UnitSystem
import com.example.ui.theme.BlueprintPalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

private fun buildFilletedConduitPath(
    points: List<Offset>,
    bendRadiusPx: Float
): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path

    for (i in 1 until points.size - 1) {
        val prev = points[i - 1]
        val curr = points[i]
        val next = points[i + 1]
        val vPrev = curr - prev
        val vNext = next - curr
        val lenPrev = hypot(vPrev.x, vPrev.y).coerceAtLeast(1f)
        val lenNext = hypot(vNext.x, vNext.y).coerceAtLeast(1f)
        val uPrev = Offset(vPrev.x / lenPrev, vPrev.y / lenPrev)
        val uNext = Offset(vNext.x / lenNext, vNext.y / lenNext)

        val dot = (uPrev.x * uNext.x + uPrev.y * uNext.y).coerceIn(-0.999f, 0.999f)
        val deflection = acos(dot)
        if (deflection < 0.04f || abs(PI.toFloat() - deflection) < 0.02f) {
            path.lineTo(curr.x, curr.y)
        } else {
            val t = min(bendRadiusPx * tan(deflection / 2f), min(lenPrev, lenNext) * 0.44f)
            val t1 = curr - uPrev * t
            val t2 = curr + uNext * t
            path.lineTo(t1.x, t1.y)
            path.quadraticTo(curr.x, curr.y, t2.x, t2.y)
        }
    }
    path.lineTo(points.last().x, points.last().y)
    return path
}

private fun DrawScope.drawConduitPolyline(
    points: List<Offset>,
    conduitType: ConduitType,
    palette: BlueprintPalette,
    bendRadiusDp: Float = 20f
) {
    if (points.size < 2) return
    val path = buildFilletedConduitPath(points, bendRadiusDp.dp.toPx())
    val outerWidth = when (conduitType) {
        ConduitType.EMT -> 11.5.dp.toPx()
        ConduitType.IMC -> 15.dp.toPx()
        ConduitType.RMC -> 17.dp.toPx()
        ConduitType.PVC -> 14.5.dp.toPx()
    }
    val midWidth = when (conduitType) {
        ConduitType.EMT -> 7.5.dp.toPx()
        ConduitType.IMC -> 9.5.dp.toPx()
        ConduitType.RMC -> 10.5.dp.toPx()
        ConduitType.PVC -> 10.5.dp.toPx()
    }
    val sheenWidth = 2.6.dp.toPx()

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
        color = palette.dimensionText.copy(alpha = 0.24f),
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
        val d = p1 - p0
        val len = hypot(d.x, d.y).coerceAtLeast(1f)
        val n = Offset(-d.y / len, d.x / len)
        for (step in listOf(4f, 8f, 12f)) {
            val c = p0 + Offset(d.x / len * step.dp.toPx(), d.y / len * step.dp.toPx())
            drawLine(palette.cutStroke.copy(alpha = 0.85f), c - n * 6.5.dp.toPx(), c + n * 6.5.dp.toPx(), 1.3.dp.toPx())
        }
    }
}

private fun DrawScope.drawBenderShoeOverlay(
    markCenter: Offset,
    tangent: Offset,
    symbol: String,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    flipUp: Boolean = true
) {
    val normal = if (flipUp) Offset(tangent.y, -tangent.x) else Offset(-tangent.y, tangent.x)
    val shoeHalf = 22.dp.toPx()
    val shoeDepth = 20.dp.toPx()

    val left = markCenter - tangent * shoeHalf + normal * 7.dp.toPx()
    val right = markCenter + tangent * shoeHalf + normal * 7.dp.toPx()
    val apex = markCenter + normal * (7.dp.toPx() + shoeDepth)

    val shoePath = Path().apply {
        moveTo(left.x, left.y)
        quadraticTo(apex.x, apex.y, right.x, right.y)
        close()
    }
    drawPath(shoePath, palette.foldLine.copy(alpha = 0.14f))
    drawPath(shoePath, palette.foldLine.copy(alpha = 0.65f), style = Stroke(1.3.dp.toPx()))
    // Handle stub
    drawLine(
        color = palette.foldLine.copy(alpha = 0.55f),
        start = apex,
        end = apex + normal * 14.dp.toPx() - tangent * 8.dp.toPx(),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLabelPill(
        textMeasurer = textMeasurer,
        text = symbol,
        center = markCenter + normal * 20.dp.toPx(),
        textColor = palette.foldLine,
        bgColor = palette.canvasBackground.copy(alpha = 0.90f),
        borderColor = palette.foldLine.copy(alpha = 0.65f),
        fontSizeSp = 8.2f
    )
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
    drawCircle(color = color, radius = 3.8.dp.toPx(), center = center)
}

private fun DrawScope.drawPipeTapeMarks(
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    layers: CadLayerOptions,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer
) {
    if (!layers.showRuler || bend >= 0.25f || result.marks.isEmpty()) return
    val rulerMarks = result.marks.mapIndexed { idx, m ->
        RulerMark(
            positionMm = m.positionMm,
            label = m.label.substringBefore(" "),
            isPrimary = idx % 2 == 0
        )
    }
    drawTapeMeasureRuler(rulerMarks, unit, palette, textMeasurer)
}

internal fun DrawScope.drawPipeStub90(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val start = Offset(size.width * 0.14f, size.height * 0.70f)
    val mark1X = size.width * 0.42f
    val rot1 = Math.toRadians((-90.0 * bend)).toFloat()
    val seg1End = Offset(mark1X, start.y)

    val stubLen = size.height * 0.44f
    val seg2Dir = Offset(cos(rot1), sin(rot1))
    val p2End = seg1End + seg2Dir * stubLen

    val pts = mutableListOf(start, seg1End)
    if (inputs.backToBackEnabled) {
        val mark2Dist = size.width * 0.24f
        val mark2Pos = seg1End + seg2Dir * mark2Dist
        val rot2 = Math.toRadians((-90.0 * bend * 2.0)).toFloat()
        val seg3Dir = Offset(cos(rot2), sin(rot2))
        val end3 = mark2Pos + seg3Dir * (size.width * 0.22f)
        pts.add(mark2Pos)
        pts.add(end3)

        drawConduitPolyline(pts, inputs.conduitType, palette)
        drawMarkTick(mark2Pos, Offset(-seg2Dir.y, seg2Dir.x), palette.foldLine, 12.dp.toPx())
        if (layers.showToolOverlay && bend > 0.6f) {
            drawBenderShoeOverlay(mark2Pos, seg2Dir, "★ STAR", palette, textMeasurer, flipUp = false)
        }
        if (layers.showDimensions) {
            drawLabelPill(
                textMeasurer = textMeasurer,
                text = "Star: ${MeasurementFormatter.format((inputs.backToBackDistMm - result.gainMm).coerceAtLeast(0.0), unit)}",
                center = mark2Pos + Offset(56.dp.toPx(), -14.dp.toPx()),
                textColor = palette.foldLine,
                bgColor = palette.canvasBackground.copy(alpha = 0.94f),
                borderColor = palette.foldLine
            )
        }
    } else {
        pts.add(p2End)
        drawConduitPolyline(pts, inputs.conduitType, palette)
        if (layers.showDimensions && bend > 0.75f) {
            drawCadExtensionDimension(
                p1 = Offset(seg1End.x, start.y),
                p2 = p2End,
                outNormal = Offset(1f, 0f),
                extensionPx = 28.dp.toPx(),
                label = "Stub ${MeasurementFormatter.format(inputs.stubHeightMm, unit)}",
                color = palette.dimensionText,
                palette = palette,
                textMeasurer = textMeasurer,
                labelOffsetPx = 16.dp.toPx()
            )
        }
    }

    if (layers.showToolOverlay) {
        drawBenderShoeOverlay(seg1End, Offset(1f, 0f), "▲ ARROW", palette, textMeasurer, flipUp = true)
    }

    if (bend > 0.15f && layers.showDimensions) {
        drawAngleArc(
            vertex = seg1End,
            dir1 = Offset(1f, 0f),
            dir2 = seg2Dir,
            radius = 22.dp.toPx(),
            color = palette.foldLine,
            label = MeasurementFormatter.formatAngle(90.0 * bend),
            textMeasurer = textMeasurer,
            palette = palette
        )
    }

    drawMarkTick(seg1End, Offset(0f, 1f), palette.cutStroke, 14.dp.toPx())
    if (layers.showDimensions) {
        val stubMarkVal = (inputs.stubHeightMm - result.deductMm).coerceAtLeast(0.0)
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Arrow: ${MeasurementFormatter.format(stubMarkVal, unit)}",
            center = seg1End + Offset(-22.dp.toPx(), 23.dp.toPx()),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Deduct: ${MeasurementFormatter.format(result.deductMm, unit)}",
            center = Offset(size.width * 0.78f, size.height * 0.86f),
            textColor = palette.dimensionText,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.gridMajor
        )
    }
    drawPipeTapeMarks(result, unit, bend, layers, palette, textMeasurer)
}

internal fun DrawScope.drawPipeOffset(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val angle = inputs.bendAngleDeg.coerceIn(5.0, 60.0)
    val rad = Math.toRadians(-angle * bend).toFloat()

    val floorY = size.height * 0.76f
    drawLine(palette.obstacleStroke, Offset(0f, floorY), Offset(size.width, floorY), strokeWidth = 1.5.dp.toPx())
    val obsW = size.width * 0.27f
    val obsH = size.height * 0.22f
    drawHatchedPolygon(
        path = Path().apply {
            addRect(Rect(size.width * 0.65f, floorY - obsH, size.width * 0.65f + obsW, floorY))
        },
        fillColor = palette.obstacleFill,
        stripeColor = palette.obstacleStroke.copy(alpha = 0.35f),
        strokeColor = palette.obstacleStroke
    )

    val start = Offset(size.width * 0.08f, floorY - 12.dp.toPx())
    val m1 = Offset(size.width * 0.33f, start.y)
    val diagLen = (obsH / sin(Math.toRadians(angle)).toFloat()).coerceIn(54.dp.toPx(), size.width * 0.35f)
    val d2 = Offset(cos(rad), sin(rad))
    val m2 = m1 + d2 * diagLen
    val end = m2 + Offset(size.width * 0.3f, 0f)

    drawConduitPolyline(listOf(start, m1, m2, end), inputs.conduitType, palette)
    if (layers.showToolOverlay) {
        drawBenderShoeOverlay(m1, Offset(1f, 0f), "▲ M1", palette, textMeasurer, flipUp = true)
    }
    if (bend > 0.15f && layers.showDimensions) {
        drawAngleArc(
            vertex = m1,
            dir1 = Offset(1f, 0f),
            dir2 = d2,
            radius = 22.dp.toPx(),
            color = palette.foldLine,
            label = MeasurementFormatter.formatAngle(angle * bend),
            textMeasurer = textMeasurer,
            palette = palette
        )
    }
    drawMarkTick(m1, Offset(0f, 1f), palette.cutStroke, 13.dp.toPx())
    drawMarkTick(m2, Offset(-d2.y, d2.x), palette.cutStroke, 13.dp.toPx())

    if (layers.showDimensions) {
        val travel = result.marks.getOrNull(1)?.positionMm?.minus(result.marks.getOrNull(0)?.positionMm ?: 0.0) ?: 0.0
        val outN = Offset(-d2.y, d2.x).let { if (it.y > 0f) Offset(-it.x, -it.y) else it }
        drawCadExtensionDimension(
            p1 = m1,
            p2 = m2,
            outNormal = outN,
            extensionPx = 28.dp.toPx(),
            label = "Travel: ${MeasurementFormatter.format(travel, unit)} (${String.format(Locale.US, "%.2f×", result.multiplier)})",
            color = palette.foldLine,
            palette = palette,
            textMeasurer = textMeasurer,
            labelOffsetPx = 11.dp.toPx()
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Shrink: ${MeasurementFormatter.format(result.shrinkageMm, unit)}",
            center = Offset(size.width * 0.25f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
    drawPipeTapeMarks(result, unit, bend, layers, palette, textMeasurer)
}

internal fun DrawScope.drawPipeSaddle3Pt(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val centerAngle = inputs.saddleCenterAngleDeg.coerceIn(20.0, 60.0)
    val outerRad = Math.toRadians((centerAngle / 2.0) * bend).toFloat()

    val baseY = size.height * 0.71f
    val cx = size.width * 0.5f
    val obsRadius = 22.dp.toPx()

    drawCircle(palette.obstacleFill, obsRadius, Offset(cx, baseY - obsRadius + 8.dp.toPx()))
    drawCircle(palette.obstacleStroke, obsRadius, Offset(cx, baseY - obsRadius + 8.dp.toPx()), style = Stroke(1.6.dp.toPx()))

    val legLen = size.width * 0.19f
    val peak = Offset(cx, baseY - sin(outerRad) * legLen)
    val markA = Offset(cx - cos(outerRad) * legLen, baseY)
    val markC = Offset(cx + cos(outerRad) * legLen, baseY)
    val start = Offset(size.width * 0.08f, baseY)
    val end = Offset(size.width * 0.92f, baseY)

    drawConduitPolyline(listOf(start, markA, peak, markC, end), inputs.conduitType, palette, bendRadiusDp = 16f)
    if (layers.showToolOverlay) {
        drawBenderShoeOverlay(peak, Offset(1f, 0f), "▼ RIM", palette, textMeasurer, flipUp = true)
    }
    drawMarkTick(markA, Offset(0f, 1f), palette.cutStroke, 12.dp.toPx())
    drawMarkTick(peak, Offset(0f, 1f), palette.foldLine, 14.dp.toPx())
    drawMarkTick(markC, Offset(0f, 1f), palette.cutStroke, 12.dp.toPx())

    if (layers.showDimensions) {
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
            center = Offset(cx, size.height * 0.87f),
            textColor = palette.dimensionText,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.gridMajor
        )
    }
    drawPipeTapeMarks(result, unit, bend, layers, palette, textMeasurer)
}

internal fun DrawScope.drawPipeSaddle4Pt(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val angle = inputs.bendAngleDeg.coerceIn(15.0, 45.0)
    val rad = Math.toRadians(angle * bend).toFloat()
    val baseY = size.height * 0.72f
    val cx = size.width * 0.5f

    val obsW = size.width * 0.24f
    val obsH = 42.dp.toPx()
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

    drawConduitPolyline(listOf(start, a, b, c, d, end), inputs.conduitType, palette, bendRadiusDp = 14f)
    for (pt in listOf(a, b, c, d)) {
        drawMarkTick(pt, Offset(0f, 1f), palette.cutStroke, 11.dp.toPx())
    }

    if (layers.showDimensions) {
        val topSpan = (result.marks.getOrNull(2)?.positionMm ?: 0.0) - (result.marks.getOrNull(1)?.positionMm ?: 0.0)
        drawCadExtensionDimension(
            p1 = b,
            p2 = c,
            outNormal = Offset(0f, -1f),
            extensionPx = 22.dp.toPx(),
            label = "Top B-C: ${MeasurementFormatter.format(topSpan, unit)} • ${MeasurementFormatter.formatAngle(angle)}",
            color = palette.foldLine,
            palette = palette,
            textMeasurer = textMeasurer,
            labelOffsetPx = -10.dp.toPx()
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "A • B • C • D Marks",
            center = Offset(cx, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
    drawPipeTapeMarks(result, unit, bend, layers, palette, textMeasurer)
}

internal fun DrawScope.drawPipeKick90(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val angle = inputs.bendAngleDeg.coerceIn(5.0, 45.0)
    val kickRad = Math.toRadians(-angle * bend).toFloat()
    val stubRot = Math.toRadians(-90.0 * bend).toFloat()

    val start = Offset(size.width * 0.12f, size.height * 0.72f)
    val kickPt = Offset(size.width * 0.36f, start.y)
    val legDir = Offset(cos(kickRad), sin(kickRad))
    val stubPt = kickPt + legDir * (size.width * 0.28f)
    val stubDir = Offset(cos(kickRad + stubRot), sin(kickRad + stubRot))
    val end = stubPt + stubDir * (size.height * 0.34f)

    drawConduitPolyline(listOf(start, kickPt, stubPt, end), inputs.conduitType, palette)
    if (layers.showToolOverlay) {
        drawBenderShoeOverlay(stubPt, legDir, "▲ 90°", palette, textMeasurer, flipUp = true)
    }
    if (bend > 0.15f && layers.showDimensions) {
        drawAngleArc(
            vertex = kickPt,
            dir1 = Offset(1f, 0f),
            dir2 = legDir,
            radius = 22.dp.toPx(),
            color = palette.foldLine,
            label = MeasurementFormatter.formatAngle(angle * bend),
            textMeasurer = textMeasurer,
            palette = palette
        )
    }
    drawMarkTick(kickPt, Offset(0f, 1f), palette.foldLine, 12.dp.toPx())
    drawMarkTick(stubPt, Offset(-legDir.y, legDir.x), palette.cutStroke, 12.dp.toPx())

    if (layers.showDimensions) {
        val kickDist = result.marks.getOrNull(1)?.positionMm ?: 0.0
        val stubMark = result.marks.getOrNull(0)?.positionMm ?: 0.0
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Kick from 90°: ${MeasurementFormatter.format(kickDist, unit)} @ ${MeasurementFormatter.formatAngle(angle)}",
            center = Offset(size.width * 0.54f, size.height * 0.22f),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "90° Arrow: ${MeasurementFormatter.format(stubMark, unit)}",
            center = Offset(size.width * 0.60f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
    drawPipeTapeMarks(result, unit, bend, layers, palette, textMeasurer)
}

internal fun DrawScope.drawPipeRollingOffset(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val start = Offset(size.width * 0.1f, size.height * 0.71f)
    val m1 = Offset(size.width * 0.34f, size.height * 0.71f)
    val rollShift = Offset(size.width * 0.12f, size.height * 0.13f) * bend
    val riseShift = Offset(0f, -size.height * 0.33f) * bend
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

    if (layers.showDimensions) {
        val trueOff = hypot(inputs.offsetHeightMm, inputs.rollHorizontalMm)
        val travel = (result.marks.getOrNull(1)?.positionMm ?: 0.0) - (result.marks.getOrNull(0)?.positionMm ?: 0.0)
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "True 3D: ${MeasurementFormatter.format(trueOff, unit)} • Travel: ${MeasurementFormatter.format(travel, unit)}",
            center = Offset(size.width * 0.54f, size.height * 0.22f),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Shrink: ${MeasurementFormatter.format(result.shrinkageMm, unit)}",
            center = Offset(size.width * 0.26f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
    drawPipeTapeMarks(result, unit, bend, layers, palette, textMeasurer)
}

internal fun DrawScope.drawPipeParallelRuns(
    inputs: PipeInputs,
    result: PipeBendResult,
    unit: UnitSystem,
    bend: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val count = inputs.parallelCount.coerceIn(2, 6)
    val od = inputs.tradeSize.outerDiameterMm(inputs.conduitType)
    val effectiveSpacing = inputs.parallelSpacingMm.coerceAtLeast(od + 6.0)
    val pitch = 17.dp.toPx()
    val startX = size.width * 0.1f
    val baseY = size.height * 0.77f

    if (inputs.parallelIsOffset) {
        val angle = inputs.bendAngleDeg.coerceIn(10.0, 60.0)
        val rad = Math.toRadians(-angle * bend).toFloat()
        val stagger = pitch * tan(Math.toRadians(angle / 2.0)).toFloat()
        val diagLen = size.width * 0.26f
        val d2 = Offset(cos(rad), sin(rad))

        for (i in 0 until count) {
            val y = baseY - i * (pitch * 0.72f)
            val m1 = Offset(size.width * 0.28f + i * stagger, y)
            val m2 = m1 + d2 * diagLen
            val end = m2 + Offset(size.width * 0.22f, 0f)
            drawConduitPolyline(listOf(Offset(startX, y), m1, m2, end), inputs.conduitType, palette, bendRadiusDp = 12f)
            drawMarkTick(m1, Offset(0f, 1f), palette.cutStroke, 7.dp.toPx())
            drawMarkTick(m2, Offset(-d2.y, d2.x), palette.cutStroke, 7.dp.toPx())
        }
        if (layers.showDimensions) {
            val staggerVal = effectiveSpacing * tan(Math.toRadians(angle / 2.0))
            drawLabelPill(
                textMeasurer = textMeasurer,
                text = "Parallel ${count}× Offset • Stagger +${MeasurementFormatter.format(staggerVal, unit)}",
                center = Offset(size.width * 0.54f, size.height * 0.20f),
                textColor = palette.foldLine,
                bgColor = palette.canvasBackground.copy(alpha = 0.94f),
                borderColor = palette.foldLine
            )
        }
    } else {
        val rot = Math.toRadians(-90.0 * bend).toFloat()
        val d2 = Offset(cos(rot), sin(rot))
        for (i in 0 until count) {
            val y = baseY - i * (pitch * 0.72f)
            val xTurn = size.width * 0.42f + i * (pitch * 0.72f)
            val turnPt = Offset(xTurn, y)
            val stubLen = size.height * 0.34f + i * (pitch * 0.72f)
            val endPt = turnPt + d2 * stubLen
            drawConduitPolyline(listOf(Offset(startX, y), turnPt, endPt), inputs.conduitType, palette, bendRadiusDp = (10f + i * 5f))
            drawMarkTick(turnPt, Offset(0f, 1f), palette.cutStroke, 7.dp.toPx())
        }
        if (layers.showDimensions) {
            drawLabelPill(
                textMeasurer = textMeasurer,
                text = "Concentric ${count}× 90° • Step +${MeasurementFormatter.format(effectiveSpacing, unit)}",
                center = Offset(size.width * 0.54f, size.height * 0.20f),
                textColor = palette.foldLine,
                bgColor = palette.canvasBackground.copy(alpha = 0.94f),
                borderColor = palette.foldLine
            )
        }
    }

    if (layers.showDimensions) {
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "C-C Pitch: ${MeasurementFormatter.format(effectiveSpacing, unit)}",
            center = Offset(size.width * 0.28f, size.height * 0.89f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
}
