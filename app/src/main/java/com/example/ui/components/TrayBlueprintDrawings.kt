package com.example.ui.components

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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.dp
import com.example.domain.MeasurementFormatter
import com.example.model.BendDirection
import com.example.model.JunctionType
import com.example.model.ReducerAlignment
import com.example.model.TrayCutResult
import com.example.model.TrayInputs
import com.example.model.UnitSystem
import com.example.model.VerticalBendType
import com.example.ui.theme.BlueprintPalette
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

private fun DrawScope.drawPerforationRow(
    start: Offset,
    dir: Offset,
    perp: Offset,
    length: Float,
    trayWidth: Float,
    color: Color
) {
    if (length <= 8f) return
    val slotStep = 17.dp.toPx()
    val slotLen = 7.5.dp.toPx()
    val slotH = 3.dp.toPx()
    var s = slotStep * 0.65f
    while (s < length - slotStep * 0.55f) {
        val c1 = start + dir * s + perp * (trayWidth * 0.26f)
        val cMid = start + dir * s + perp * (trayWidth * 0.50f)
        val c2 = start + dir * s + perp * (trayWidth * 0.74f)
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

private fun DrawScope.drawLadderRungOverlay(
    start: Offset,
    dir: Offset,
    perp: Offset,
    length: Float,
    trayWidth: Float,
    rungPitchPx: Float,
    palette: BlueprintPalette
) {
    if (length <= 10f || rungPitchPx <= 6f) return
    var s = rungPitchPx * 0.5f
    while (s < length - 4f) {
        val a = start + dir * s + perp * 2.dp.toPx()
        val b = start + dir * s + perp * (trayWidth - 2.dp.toPx())
        drawLine(
            color = palette.foldLine.copy(alpha = 0.38f),
            start = a,
            end = b,
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        s += rungPitchPx
    }
}

private fun DrawScope.drawSpliceBolts(
    point: Offset,
    dir: Offset,
    perp: Offset,
    trayWidth: Float,
    palette: BlueprintPalette
) {
    val outer = point + perp * 4.dp.toPx()
    val inner = point + perp * (trayWidth - 4.dp.toPx())
    for (p in listOf(outer - dir * 5.dp.toPx(), outer + dir * 5.dp.toPx(), inner - dir * 5.dp.toPx(), inner + dir * 5.dp.toPx())) {
        drawCircle(palette.canvasBackground, 2.5.dp.toPx(), p)
        drawCircle(palette.metalStroke, 2.5.dp.toPx(), p, style = Stroke(1.dp.toPx()))
    }
}

internal fun DrawScope.drawTrayTurn(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val cuts = inputs.cutsCount.coerceIn(1, 3)
    val totalDeg = inputs.angleDeg.coerceIn(5.0, 135.0)
    val perCutDeg = totalDeg / cuts
    val sign = if (inputs.direction == BendDirection.RIGHT) 1f else -1f
    val currentPerCutRad = Math.toRadians(perCutDeg * fold).toFloat() * sign

    val trayW = min(size.height * 0.28f, 68.dp.toPx())
    val notchHalfPx = (trayW * tan(Math.toRadians(perCutDeg / 2.0)).toFloat())
        .coerceIn(10.dp.toPx(), trayW * 0.9f)
    val segGapPx = if (cuts > 1) 24.dp.toPx() else 0f

    val startX = size.width * 0.09f
    val baseY = if (inputs.direction == BendDirection.RIGHT) size.height * 0.34f else size.height * 0.67f
    val leadLen = size.width * 0.24f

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
    // Side rail flange lip thickness
    drawLine(palette.metalStroke.copy(alpha = 0.65f), curHinge + p0 * 4.dp.toPx(), firstPivot + p0 * 4.dp.toPx(), 1.dp.toPx())
    drawLine(palette.metalStroke.copy(alpha = 0.65f), curHinge + p0 * (trayW - 4.dp.toPx()), cutEdge0 - p0 * 4.dp.toPx(), 1.dp.toPx())
    drawPerforationRow(curHinge, curDir, p0, leadLen - notchHalfPx, trayW, palette.metalSlot)
    if (layers.showToolOverlay && inputs.rungPitchMm > 10.0) {
        val rungPx = ((inputs.rungPitchMm / inputs.widthMm.coerceAtLeast(50.0)).toFloat() * trayW).coerceIn(14.dp.toPx(), 48.dp.toPx())
        drawLadderRungOverlay(curHinge, curDir, p0, leadLen - notchHalfPx, trayW, rungPx, palette)
    }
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
            drawHatchedPolygon(wedgePath, palette.cutFill, palette.cutStroke.copy(alpha = 0.45f), palette.cutStroke)

            val midEnd = Offset((wLeft.x + wRight.x) / 2f, (wLeft.y + wRight.y) / 2f)
            drawLine(
                color = palette.foldLine,
                start = wedgeTip,
                end = midEnd,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
            )

            if (i == 0 && layers.showDimensions) {
                drawCadExtensionDimension(
                    p1 = wLeft,
                    p2 = wRight,
                    outNormal = pCur,
                    extensionPx = 22.dp.toPx(),
                    label = "±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)} (${MeasurementFormatter.format(result.totalNotchMm, unit)})",
                    color = palette.cutStroke,
                    palette = palette,
                    textMeasurer = textMeasurer,
                    labelOffsetPx = 12.dp.toPx()
                )
            }
        } else {
            drawSpliceBolts(curHinge, nextDir, pNext, trayW, palette)
            if (i == 0 && layers.showDimensions) {
                drawAngleArc(
                    vertex = curHinge,
                    dir1 = curDir,
                    dir2 = nextDir,
                    radius = 24.dp.toPx(),
                    color = palette.foldLine,
                    label = MeasurementFormatter.formatAngle(perCutDeg * fold),
                    textMeasurer = textMeasurer,
                    palette = palette
                )
            }
        }

        if (fold in 0.15f..0.96f && i == 0 && layers.showDimensions) {
            drawAngleArc(
                vertex = curHinge,
                dir1 = curDir,
                dir2 = nextDir,
                radius = 22.dp.toPx(),
                color = palette.foldLine,
                label = MeasurementFormatter.formatAngle(perCutDeg * fold),
                textMeasurer = textMeasurer,
                palette = palette
            )
        }

        val segLen = if (i < cuts - 1) segGapPx + 2f * notchHalfPx else size.width * 0.27f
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

    if (layers.showDimensions) {
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "KEEP HINGE • Diag ${MeasurementFormatter.format(result.diagonalCutLengthMm, unit)}",
            center = Offset(startX + leadLen * 0.55f, baseY - sign * 17.dp.toPx()),
            textColor = palette.keepRail,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.keepRail,
            fontSizeSp = 8.8f
        )
    }

    if (layers.showRuler && fold < 0.25f) {
        val cPos = 300.0
        val marks = buildList {
            add(RulerMark(cPos - result.cutHalfWidthMm, "Cut-", isPrimary = true))
            add(RulerMark(cPos, "CL", isPrimary = false))
            add(RulerMark(cPos + result.cutHalfWidthMm, "Cut+", isPrimary = true))
        }
        drawTapeMeasureRuler(marks, unit, palette, textMeasurer)
    }
}

internal fun DrawScope.drawTrayOffset(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
    val sign = if (inputs.direction == BendDirection.RIGHT) 1f else -1f
    val rad = Math.toRadians(angle * fold).toFloat() * sign

    val trayW = min(size.height * 0.23f, 52.dp.toPx())
    val notchHalf = (trayW * tan(Math.toRadians(angle / 2.0)).toFloat())
        .coerceIn(8.dp.toPx(), trayW * 0.85f)
    val midSpan = size.width * 0.24f

    val start = Offset(size.width * 0.08f, size.height * (if (sign > 0) 0.36f else 0.64f))
    val d1 = Offset(1f, 0f)
    val p1 = if (sign > 0) Offset(0f, 1f) else Offset(0f, -1f)

    val pivot1 = start + d1 * (size.width * 0.20f)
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

    if (layers.showDimensions) {
        val c1 = pivot1 + p1 * (trayW * 0.5f)
        val c2 = endSeg2Pivot1 + p2 * (trayW * 0.5f)
        val outDir = Offset(-d2.y, d2.x).let { if (it.y > 0f) Offset(-it.x, -it.y) else it }
        drawCadExtensionDimension(
            p1 = c1,
            p2 = c2,
            outNormal = outDir,
            extensionPx = 28.dp.toPx(),
            label = "C-C: ${MeasurementFormatter.format(result.centerToCenterMm, unit)}",
            color = palette.foldLine,
            palette = palette,
            textMeasurer = textMeasurer,
            labelOffsetPx = 11.dp.toPx()
        )
        if (fold > 0.2f) {
            drawAngleArc(
                vertex = pivot1,
                dir1 = d1,
                dir2 = d2,
                radius = 20.dp.toPx(),
                color = palette.foldLine,
                label = MeasurementFormatter.formatAngle(angle * fold),
                textMeasurer = textMeasurer,
                palette = palette
            )
        }
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Notch: ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)} (opposite rails)",
            center = Offset(size.width * 0.34f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke,
            fontSizeSp = 8.8f
        )
    }

    if (layers.showRuler && fold < 0.25f) {
        val cl1 = 250.0
        val cl2 = cl1 + result.centerToCenterMm
        drawTapeMeasureRuler(
            marks = listOf(
                RulerMark(cl1, "CL1", isPrimary = true),
                RulerMark(cl2, "CL2", isPrimary = false)
            ),
            unit = unit,
            palette = palette,
            textMeasurer = textMeasurer
        )
    }
}

internal fun DrawScope.drawVerticalBend(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val isInside = inputs.verticalBendType == VerticalBendType.INSIDE_RISE
    val angle = inputs.angleDeg.coerceIn(5.0, 90.0)
    val cuts = inputs.cutsCount.coerceIn(1, 3)
    val perCut = angle / cuts
    val sign = if (isInside) -1f else 1f

    val railH = min(size.height * 0.21f, 40.dp.toPx())
    val notchHalf = (railH * tan(Math.toRadians(perCut / 2.0)).toFloat())
        .coerceIn(7.dp.toPx(), railH * 0.9f)

    var hinge = Offset(size.width * 0.12f, if (isInside) size.height * 0.75f else size.height * 0.38f)
    var dir = Offset(1f, 0f)
    val lead = size.width * 0.25f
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
                drawLine(palette.cutStroke, hinge, wL, strokeWidth = 2.6.dp.toPx())
            }
        }

        if (fold > 0.15f && i == 0 && layers.showDimensions) {
            drawAngleArc(
                vertex = hinge,
                dir1 = dir,
                dir2 = nextDir,
                radius = 22.dp.toPx(),
                color = palette.foldLine,
                label = MeasurementFormatter.formatAngle(perCut * fold),
                textMeasurer = textMeasurer,
                palette = palette
            )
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

    if (layers.showDimensions) {
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = if (isInside) "Rail V-Cut ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}" else "Opens Gap ${MeasurementFormatter.format(result.totalNotchMm, unit)}",
            center = Offset(size.width * 0.68f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke,
            fontSizeSp = 8.8f
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "KEEP BASE HINGE",
            center = Offset(size.width * 0.24f, size.height * 0.87f),
            textColor = palette.keepRail,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.keepRail,
            fontSizeSp = 8.8f
        )
    }
}

internal fun DrawScope.drawVerticalOffset(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val isUp = inputs.verticalBendType == VerticalBendType.INSIDE_RISE
    val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
    val sign = if (isUp) -1f else 1f
    val rot = Math.toRadians(angle * fold).toFloat() * sign

    val railH = min(size.height * 0.16f, 32.dp.toPx())
    val start = Offset(size.width * 0.10f, if (isUp) size.height * 0.72f else size.height * 0.38f)
    val p1 = start + Offset(size.width * 0.21f, 0f)
    val d2 = Offset(cos(rot), sin(rot))
    val span = size.width * 0.28f
    val p2 = p1 + d2 * span
    val end = p2 + Offset(size.width * 0.23f, 0f)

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

    if (layers.showDimensions) {
        val outN = if (isUp) Offset(-d2.y, d2.x) else Offset(d2.y, -d2.x)
        drawCadExtensionDimension(
            p1 = p1,
            p2 = p2,
            outNormal = Offset(outN.x, outN.y),
            extensionPx = -24.dp.toPx(),
            label = "C-C: ${MeasurementFormatter.format(result.centerToCenterMm, unit)} • ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}",
            color = palette.foldLine,
            palette = palette,
            textMeasurer = textMeasurer,
            labelOffsetPx = -10.dp.toPx()
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Elev. Offset: ${MeasurementFormatter.format(inputs.offsetMm, unit)}",
            center = Offset(size.width * 0.50f, size.height * 0.87f),
            textColor = palette.dimensionText,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.gridMajor
        )
    }
}

internal fun DrawScope.drawTeeCross(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val isCross = inputs.junctionType == JunctionType.CROSS
    val mainH = min(size.height * 0.24f, 54.dp.toPx())
    val ratio = (inputs.branchWidthMm / inputs.widthMm.coerceAtLeast(50.0)).toFloat().coerceIn(0.35f, 1.3f)
    val branchW = (mainH * ratio).coerceIn(32.dp.toPx(), size.width * 0.34f)
    val tabPx = 10.dp.toPx()

    val cx = size.width * 0.5f
    val cy = if (isCross) size.height * 0.54f else if (inputs.direction == BendDirection.RIGHT) size.height * 0.40f else size.height * 0.65f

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
            addRect(Rect(cx - branchW / 2f - tabPx, railY - 4.dp.toPx(), cx + branchW / 2f + tabPx, railY + 4.dp.toPx()))
        }
        drawHatchedPolygon(cutPath, palette.cutFill, palette.cutStroke.copy(alpha = 0.45f), palette.cutStroke)
        val branchTop = railY + slideOffset
        val bHeight = (size.height - branchTop - 16.dp.toPx()).coerceAtLeast(12f)
        drawRect(palette.metalFill, Offset(cx - branchW / 2f, branchTop), Size(branchW, bHeight))
        drawRect(palette.metalStroke, Offset(cx - branchW / 2f, branchTop), Size(branchW, bHeight), style = Stroke(1.6.dp.toPx()))
    }

    if (drawBranchUp) {
        val railY = cy - mainH / 2f
        val cutPath = Path().apply {
            addRect(Rect(cx - branchW / 2f - tabPx, railY - 4.dp.toPx(), cx + branchW / 2f + tabPx, railY + 4.dp.toPx()))
        }
        drawHatchedPolygon(cutPath, palette.cutFill, palette.cutStroke.copy(alpha = 0.45f), palette.cutStroke)
        val branchBottom = railY - slideOffset
        val branchTop = 34.dp.toPx()
        drawRect(palette.metalFill, Offset(cx - branchW / 2f, branchTop), Size(branchW, (branchBottom - branchTop).coerceAtLeast(10f)))
        drawRect(palette.metalStroke, Offset(cx - branchW / 2f, branchTop), Size(branchW, (branchBottom - branchTop).coerceAtLeast(10f)), style = Stroke(1.6.dp.toPx()))
    }

    if (layers.showDimensions) {
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Opening: ${MeasurementFormatter.format(result.totalNotchMm, unit)} (+${MeasurementFormatter.format(inputs.spliceTabMm, unit)} tabs)",
            center = Offset(cx, cy),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke,
            fontSizeSp = 8.8f
        )
    }
}

internal fun DrawScope.drawReducer(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val wideH = min(size.height * 0.46f, 96.dp.toPx())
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
                addRect(Rect(x1, wideTop, x2, wideBot))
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

    if (layers.showDimensions) {
        drawCadExtensionDimension(
            p1 = Offset(x0, wideTop),
            p2 = Offset(x0, wideBot),
            outNormal = Offset(-1f, 0f),
            extensionPx = 18.dp.toPx(),
            label = "W1 ${MeasurementFormatter.format(inputs.widthMm, unit)}",
            color = palette.dimensionText,
            palette = palette,
            textMeasurer = textMeasurer
        )
        drawCadExtensionDimension(
            p1 = Offset(x3, narTop),
            p2 = Offset(x3, narBot),
            outNormal = Offset(1f, 0f),
            extensionPx = 18.dp.toPx(),
            label = "W2 ${MeasurementFormatter.format(inputs.narrowWidthMm, unit)}",
            color = palette.keepRail,
            palette = palette,
            textMeasurer = textMeasurer
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Taper Cut: ${MeasurementFormatter.format(result.diagonalCutLengthMm, unit)}",
            center = Offset((x1 + x2) / 2f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
}

internal fun DrawScope.drawTrayRollingOffset(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val pStart = Offset(size.width * 0.12f, size.height * 0.72f)
    val pBend1 = Offset(size.width * 0.34f, size.height * 0.72f)
    val dx = size.width * 0.28f
    val hShift = Offset(dx * 0.45f, size.height * 0.13f) * fold
    val vShift = Offset(0f, -size.height * 0.34f) * fold
    val pCornerH = pBend1 + Offset(dx * 0.65f, 0f) + hShift
    val pBend2 = pCornerH + vShift
    val pEnd = pBend2 + Offset(size.width * 0.22f, 0f)

    if (fold > 0.1f) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        drawLine(palette.obstacleStroke, pBend1 + Offset(dx * 0.65f, 0f), pCornerH, 1.2.dp.toPx(), pathEffect = dash)
        drawLine(palette.obstacleStroke, pCornerH, pBend2, 1.2.dp.toPx(), pathEffect = dash)
        drawLine(palette.foldLine.copy(alpha = 0.75f), pBend1, pBend2, 1.4.dp.toPx(), pathEffect = dash)
    }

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

    if (layers.showDimensions) {
        val trueOffset = hypot(inputs.offsetMm, inputs.rollVerticalMm)
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "True 3D: ${MeasurementFormatter.format(trueOffset, unit)} • C-C: ${MeasurementFormatter.format(result.centerToCenterMm, unit)}",
            center = Offset(size.width * 0.55f, size.height * 0.22f),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "V-Cut ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)}",
            center = Offset(size.width * 0.25f, size.height * 0.87f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
}

internal fun DrawScope.drawTrayParallelRun(
    inputs: TrayInputs,
    result: TrayCutResult,
    unit: UnitSystem,
    fold: Float,
    palette: BlueprintPalette,
    textMeasurer: TextMeasurer,
    layers: CadLayerOptions
) {
    val count = inputs.parallelCount.coerceIn(2, 5)
    val angle = inputs.angleDeg.coerceIn(10.0, if (inputs.parallelIsOffset) 60.0 else 90.0)
    val rad = Math.toRadians(angle * fold).toFloat()
    val trayW = min(size.height * 0.11f, 19.dp.toPx())
    val gap = 5.dp.toPx()
    val pitch = trayW + gap

    val startX = size.width * 0.08f
    val baseY = size.height * 0.80f
    val baseLead = size.width * 0.22f
    val staggerPx = (pitch * tan(Math.toRadians(angle / 2.0)).toFloat())

    for (i in 0 until count) {
        val y = baseY - i * pitch
        val pivotX = startX + baseLead + i * staggerPx
        val p0 = Offset(startX, y)
        val p1 = Offset(pivotX, y)
        val d2 = Offset(cos(-rad), sin(-rad))
        val leg2 = if (inputs.parallelIsOffset) size.width * 0.22f else size.width * 0.26f
        val p2 = p1 + d2 * leg2

        val n1 = Offset(0f, -1f)
        val n2 = Offset(-d2.y, d2.x)
        val r1 = Path().apply {
            moveTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
            lineTo(p1.x + n1.x * trayW, p1.y + n1.y * trayW)
            lineTo(p0.x + n1.x * trayW, p0.y + n1.y * trayW)
            close()
        }
        drawPath(r1, palette.metalFill)
        drawPath(r1, palette.metalStroke, style = Stroke(1.3.dp.toPx()))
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
            val p3 = p2 + Offset(size.width * 0.19f, 0f)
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

    if (layers.showDimensions) {
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "Stagger / Tray: +${MeasurementFormatter.format(result.centerToCenterMm, unit)} ($count×)",
            center = Offset(size.width * 0.56f, size.height * 0.20f),
            textColor = palette.foldLine,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.foldLine
        )
        drawLabelPill(
            textMeasurer = textMeasurer,
            text = "V-Cut ±${MeasurementFormatter.format(result.cutHalfWidthMm, unit)} each",
            center = Offset(size.width * 0.28f, size.height * 0.89f),
            textColor = palette.cutStroke,
            bgColor = palette.canvasBackground.copy(alpha = 0.94f),
            borderColor = palette.cutStroke
        )
    }
}
