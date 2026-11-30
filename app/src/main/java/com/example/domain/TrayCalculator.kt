package com.example.domain

import com.example.model.CutStep
import com.example.model.JunctionType
import com.example.model.MetricReadout
import com.example.model.ReducerAlignment
import com.example.model.TrayCutResult
import com.example.model.TrayInputs
import com.example.model.TrayMode
import com.example.model.UnitSystem
import com.example.model.VerticalBendType
import java.util.Locale
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object TrayCalculator {

    fun calculate(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        return when (inputs.mode) {
            TrayMode.TURN -> calcHorizontalTurn(inputs, unit)
            TrayMode.OFFSET -> calcHorizontalOffset(inputs, unit)
            TrayMode.ROLLING_OFFSET -> calcRollingOffset(inputs, unit)
            TrayMode.VERTICAL_BEND -> calcVerticalBend(inputs, unit)
            TrayMode.VERTICAL_OFFSET -> calcVerticalOffset(inputs, unit)
            TrayMode.PARALLEL_RUN -> calcParallelRun(inputs, unit)
            TrayMode.TEE_CROSS -> calcTeeCross(inputs, unit)
            TrayMode.REDUCER -> calcReducer(inputs, unit)
        }
    }

    private fun calcHorizontalTurn(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val w = inputs.widthMm.coerceAtLeast(25.0)
        val totalAngle = inputs.angleDeg.coerceIn(5.0, 135.0)
        val cuts = inputs.cutsCount.coerceIn(1, 3)
        val perCutAngle = totalAngle / cuts
        val halfAngleRad = Math.toRadians(perCutAngle / 2.0)

        val d = w * tan(halfAngleRad)
        val totalNotch = 2.0 * d
        val diagCut = w / cos(halfAngleRad)
        val railKeepSide = if (inputs.direction.name == "RIGHT") "Left Outer Rail" else "Right Outer Rail"
        val railCutSide = if (inputs.direction.name == "RIGHT") "Right Inner Rail" else "Left Inner Rail"

        val (dMain, dDual) = MeasurementFormatter.formatDual(d, unit)
        val (cMain, cDual) = MeasurementFormatter.formatDual(totalNotch, unit)
        val (diagMain, diagDual) = MeasurementFormatter.formatDual(diagCut, unit)
        val (hMain, _) = MeasurementFormatter.formatDual(inputs.heightMm, unit)

        val spacing = inputs.segmentSpacingMm.coerceAtLeast(20.0)
        val centerStep = spacing + totalNotch
        val sweepRadiusCl = if (cuts > 1) {
            val chord = centerStep
            val rInner = chord / (2.0 * sin(halfAngleRad).coerceAtLeast(0.01))
            rInner + w / 2.0
        } else 0.0

        val rungWarning = if (inputs.rungPitchMm > 10.0) {
            val pitch = inputs.rungPitchMm
            val hitInnerCut = isNearRung(d, pitch)
            val hitStep = cuts > 1 && isNearRung(centerStep - d, pitch)
            when {
                hitInnerCut -> "Cut edge (±$dMain) lands near a ${MeasurementFormatter.format(pitch, unit)} ladder rung. Shift centerline by ±${MeasurementFormatter.format(pitch * 0.25, unit)}."
                hitStep -> "Multi-cut segment lands near a ${MeasurementFormatter.format(pitch, unit)} ladder rung. Adjust segment spacing."
                else -> null
            }
        } else null

        val angleWarning = when {
            totalAngle > 90.0 && cuts == 1 -> "Single cut above 90° creates a sharp cable pinch. Switch to 2 or 3 cuts."
            perCutAngle > 60.0 -> "Consider using 2 cuts for smoother cable bend radius."
            else -> null
        }

        val secondary = mutableListOf(
            MetricReadout("Diagonal Cut", diagMain, diagDual),
            MetricReadout("Angle / Cut", MeasurementFormatter.formatAngle(perCutAngle), "$cuts cut(s) total"),
            MetricReadout("Pivot Rail (Keep)", railKeepSide, "Leave rail uncut as hinge")
        )
        if (cuts > 1) {
            val (stepMain, stepDual) = MeasurementFormatter.formatDual(centerStep, unit)
            val (radMain, radDual) = MeasurementFormatter.formatDual(sweepRadiusCl, unit)
            secondary.add(MetricReadout("Center-to-Center", stepMain, stepDual))
            secondary.add(MetricReadout("Sweep Radius (CL)", radMain, radDual))
        }
        if (inputs.rungPitchMm > 10.0) {
            val status = if (rungWarning == null) "Clear ✓" else "Conflict !"
            secondary.add(MetricReadout("Rung Check (${MeasurementFormatter.format(inputs.rungPitchMm, unit)})", status, "Ladder rung clearance"))
        }

        val spacingNote = if (cuts > 1) {
            "Space each V-cut centerline ${MeasurementFormatter.format(centerStep, unit)} apart (sweep radius ${MeasurementFormatter.format(sweepRadiusCl, unit)})."
        } else {
            "Single V-cut miter on base & $railCutSide."
        }

        val steps = listOf(
            CutStep(1, "Mark Bend Centerline", "Square a centerline across the tray base. Leave $railKeepSide completely intact as your bend hinge."),
            CutStep(2, "Lay Out V-Notch (±$dMain)", "On the $railCutSide, measure $dMain back and $dMain forward from the centerline (total opening $cMain)."),
            CutStep(3, "Cut Base & Inner Rail", "Cut the $railCutSide flange ($hMain tall) straight through at both outer marks, then cut the two $diagMain diagonal lines across the base to meet at the outer hinge edge."),
            CutStep(4, "Fold & Fasten", "$spacingNote Fold the tray ${MeasurementFormatter.formatAngle(totalAngle)} ${inputs.direction.label.lowercase()} until cut edges meet flush, then bolt splice plates.")
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("Cut Back (±)", dMain, dDual, highlight = true),
                MetricReadout("Total Opening", cMain, cDual, highlight = true)
            ),
            secondaryReadouts = secondary,
            cutHalfWidthMm = d,
            totalNotchMm = totalNotch,
            centerToCenterMm = if (cuts > 1) centerStep else 0.0,
            diagonalCutLengthMm = diagCut,
            warningMessage = rungWarning ?: angleWarning,
            steps = steps
        )
    }

    private fun isNearRung(offsetFromCenterMm: Double, pitchMm: Double): Boolean {
        val mod = offsetFromCenterMm % pitchMm
        val distToRung = minOf(mod, pitchMm - mod)
        return distToRung < 15.0
    }

    private fun calcHorizontalOffset(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val w = inputs.widthMm.coerceAtLeast(25.0)
        val offset = inputs.offsetMm.coerceAtLeast(10.0)
        val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
        val halfRad = Math.toRadians(angle / 2.0)
        val angleRad = Math.toRadians(angle)

        val d = w * tan(halfRad)
        val totalNotch = 2.0 * d
        val travelBetweenCuts = offset / sin(angleRad)
        val centerToCenter = travelBetweenCuts + d
        val runAdvance = (offset / tan(angleRad)) + d
        val diagCut = w / cos(halfRad)

        val (dMain, dDual) = MeasurementFormatter.formatDual(d, unit)
        val (cMain, cDual) = MeasurementFormatter.formatDual(totalNotch, unit)
        val (ccMain, ccDual) = MeasurementFormatter.formatDual(centerToCenter, unit)
        val (gapMain, gapDual) = MeasurementFormatter.formatDual(travelBetweenCuts, unit)
        val (advMain, advDual) = MeasurementFormatter.formatDual(runAdvance, unit)
        val (diagMain, _) = MeasurementFormatter.formatDual(diagCut, unit)

        val firstCutSide = if (inputs.direction.name == "RIGHT") "Right Rail" else "Left Rail"
        val secondCutSide = if (inputs.direction.name == "RIGHT") "Left Rail" else "Right Rail"

        val warning = if (angle > 60.0) {
            "Steep offset angle (${MeasurementFormatter.formatAngle(angle)}) increases cable pull tension."
        } else null

        val steps = listOf(
            CutStep(1, "Mark Bend 1 ($firstCutSide)", "Mark Bend 1 centerline. Measure ±$dMain ($cMain total opening) on the $firstCutSide. Leave opposite rail uncut."),
            CutStep(2, "Measure to Bend 2 ($ccMain)", "Measure $ccMain along centerline to Bend 2 centerline (equivalently $gapMain from Bend 1 pivot to Bend 2 cut start)."),
            CutStep(3, "Mark Bend 2 ($secondCutSide)", "On the OPPOSITE side ($secondCutSide), mark ±$dMain ($cMain opening) around Bend 2 centerline."),
            CutStep(4, "Cut & Fold Opposing Bends", "Cut both V-notches ($diagMain diagonal legs). Fold Bend 1 ${inputs.direction.label.lowercase()} ${MeasurementFormatter.formatAngle(angle)}, then Bend 2 back parallel.")
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("Cut Back (±)", dMain, dDual, highlight = true),
                MetricReadout("Center-to-Center", ccMain, ccDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Total Notch Width", cMain, cDual),
                MetricReadout("Uncut Span (O/sinθ)", gapMain, gapDual),
                MetricReadout("Run Advance", advMain, advDual),
                MetricReadout("Diagonal Cut", diagMain, "Per wedge edge")
            ),
            cutHalfWidthMm = d,
            totalNotchMm = totalNotch,
            centerToCenterMm = centerToCenter,
            diagonalCutLengthMm = diagCut,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcRollingOffset(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val w = inputs.widthMm.coerceAtLeast(25.0)
        val h = inputs.heightMm.coerceAtLeast(15.0)
        val horiz = inputs.offsetMm.coerceAtLeast(10.0)
        val vert = inputs.rollVerticalMm.coerceAtLeast(10.0)
        val angle = inputs.angleDeg.coerceIn(10.0, 60.0)

        val trueOffset = hypot(horiz, vert)
        val rollPlaneDeg = Math.toDegrees(atan2(vert, horiz))
        val angleRad = Math.toRadians(angle)
        val halfRad = Math.toRadians(angle / 2.0)

        // True travel along rolled trajectory
        val travelSpan = trueOffset / sin(angleRad)
        val horizNotchD = w * tan(halfRad)
        val vertNotchD = h * tan(halfRad)
        val centerToCenter = travelSpan + horizNotchD
        val runAdvance = (trueOffset / tan(angleRad)) + horizNotchD

        val (trueMain, trueDual) = MeasurementFormatter.formatDual(trueOffset, unit)
        val (ccMain, ccDual) = MeasurementFormatter.formatDual(centerToCenter, unit)
        val (hdMain, hdDual) = MeasurementFormatter.formatDual(horizNotchD, unit)
        val (vdMain, vdDual) = MeasurementFormatter.formatDual(vertNotchD, unit)
        val (advMain, advDual) = MeasurementFormatter.formatDual(runAdvance, unit)
        val (spanMain, spanDual) = MeasurementFormatter.formatDual(travelSpan, unit)

        val steps = listOf(
            CutStep(1, "Compute True 3D Offset ($trueMain)", "Combine horizontal (${MeasurementFormatter.format(horiz, unit)}) & vertical (${MeasurementFormatter.format(vert, unit)}): √(H²+V²) = $trueMain at ${MeasurementFormatter.formatAngle(rollPlaneDeg)} plane."),
            CutStep(2, "Horizontal Turn Pair (±$hdMain)", "Cut opposing horizontal V-notches (±$hdMain) or vertical riser V-notches (±$vdMain) spaced $ccMain center-to-center."),
            CutStep(3, "Compound Fabrication Option", "For field-rolled tray transition: fold horizontal angle first, twist/roll by ${MeasurementFormatter.formatAngle(rollPlaneDeg)} using adjustable hinged splice plates, or pair a ${MeasurementFormatter.format(horiz, unit)} horiz offset with a ${MeasurementFormatter.format(vert, unit)} riser."),
            CutStep(4, "Verify Run Advance ($advMain)", "Confirm total straight-line run consumed is $advMain and bolt all hinged connectors.")
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("True 3D Offset", trueMain, trueDual, highlight = true),
                MetricReadout("Center-to-Center", ccMain, ccDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Roll Plane Angle", MeasurementFormatter.formatAngle(rollPlaneDeg), "atan2(V, H)"),
                MetricReadout("Horiz. Cut (±)", hdMain, hdDual),
                MetricReadout("Rail Cut (±)", vdMain, vdDual),
                MetricReadout("Uncut Span / Advance", "$spanMain / $advMain", advDual)
            ),
            cutHalfWidthMm = horizNotchD,
            totalNotchMm = 2.0 * horizNotchD,
            centerToCenterMm = centerToCenter,
            diagonalCutLengthMm = w / cos(halfRad),
            warningMessage = "Combined 3D tray offsets require hinged vertical/horizontal splice plates if rolled in one pair of bends.",
            steps = steps
        )
    }

    private fun calcVerticalBend(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val h = inputs.heightMm.coerceAtLeast(15.0)
        val totalAngle = inputs.angleDeg.coerceIn(5.0, 90.0)
        val cuts = inputs.cutsCount.coerceIn(1, 3)
        val perCutAngle = totalAngle / cuts
        val halfRad = Math.toRadians(perCutAngle / 2.0)

        val d = h * tan(halfRad)
        val totalNotch = 2.0 * d
        val railCut = h / cos(halfRad)

        val (dMain, dDual) = MeasurementFormatter.formatDual(d, unit)
        val (cMain, cDual) = MeasurementFormatter.formatDual(totalNotch, unit)
        val (railMain, railDual) = MeasurementFormatter.formatDual(railCut, unit)

        val isInside = inputs.verticalBendType == VerticalBendType.INSIDE_RISE
        val centerStep = inputs.segmentSpacingMm.coerceAtLeast(20.0) + totalNotch
        val sweepRadius = if (cuts > 1) {
            centerStep / (2.0 * sin(halfRad).coerceAtLeast(0.01))
        } else 0.0

        val steps = if (isInside) {
            listOf(
                CutStep(1, "Mark Both Side Rails", "Square a vertical centerline on BOTH side rails down to the tray base corner. Keep the bottom base intact!"),
                CutStep(2, "Lay Out Rail V-Notch (±$dMain)", "At the top lip of each side rail, mark $dMain on each side of centerline ($cMain opening) tapering to a point at the base."),
                CutStep(3, "Cut Side Rail Wedges", "Snip out the triangular V-wedges ($railMain leg) from both side rails cleanly down to the base."),
                CutStep(4, "Fold Upward (${MeasurementFormatter.formatAngle(totalAngle)})", "Bend the tray upward until the side rail edges meet flush, then install vertical hinge/splice plates.")
            )
        } else {
            listOf(
                CutStep(1, "Mark Vertical Cut Line", "Mark a straight vertical line down BOTH side rails to the base. Do NOT cut through the tray base."),
                CutStep(2, "Cut Straight Down Rails", "Make a single perpendicular cut through both side rails down to the base floor."),
                CutStep(3, "Fold Downward (${MeasurementFormatter.formatAngle(totalAngle)})", "Bend the tray downward ${MeasurementFormatter.formatAngle(totalAngle)}. Both side rails will open into a $cMain V-gap at the top lip."),
                CutStep(4, "Bridge With Splice Plates", "Bolt adjustable vertical splice plates across the $cMain rail openings to lock rigidity.")
            )
        }

        val warning = if (!isInside && totalAngle > 45.0 && cuts == 1) {
            "Steep outside drop opens a wide $cMain rail gap. Consider 2 cuts or hinged splice plates."
        } else null

        val secondary = mutableListOf(
            MetricReadout("Rail Cut Length", railMain, railDual),
            MetricReadout("Angle / Cut", MeasurementFormatter.formatAngle(perCutAngle), "$cuts cut(s)"),
            MetricReadout("Base Plate", "DO NOT CUT", "Acts as fold hinge")
        )
        if (cuts > 1) {
            val (sMain, sDual) = MeasurementFormatter.formatDual(centerStep, unit)
            val (rMain, rDual) = MeasurementFormatter.formatDual(sweepRadius, unit)
            secondary.add(MetricReadout("Center-to-Center", sMain, sDual))
            secondary.add(MetricReadout("Vertical Sweep R", rMain, rDual))
        }

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout(if (isInside) "Rail Cut Back (±)" else "Top Lip Gap (±)", dMain, dDual, highlight = true),
                MetricReadout(if (isInside) "Total Rail Notch" else "Total Gap Opening", cMain, cDual, highlight = true)
            ),
            secondaryReadouts = secondary,
            cutHalfWidthMm = d,
            totalNotchMm = totalNotch,
            centerToCenterMm = if (cuts > 1) centerStep else 0.0,
            diagonalCutLengthMm = railCut,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcVerticalOffset(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val h = inputs.heightMm.coerceAtLeast(15.0)
        val offset = inputs.offsetMm.coerceAtLeast(10.0)
        val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
        val halfRad = Math.toRadians(angle / 2.0)
        val angleRad = Math.toRadians(angle)

        val d = h * tan(halfRad)
        val totalNotch = 2.0 * d
        val span = offset / sin(angleRad)
        val centerToCenter = span + d
        val runAdvance = (offset / tan(angleRad)) + d
        val railCut = h / cos(halfRad)

        val (dMain, dDual) = MeasurementFormatter.formatDual(d, unit)
        val (cMain, cDual) = MeasurementFormatter.formatDual(totalNotch, unit)
        val (ccMain, ccDual) = MeasurementFormatter.formatDual(centerToCenter, unit)
        val (spanMain, spanDual) = MeasurementFormatter.formatDual(span, unit)
        val (advMain, advDual) = MeasurementFormatter.formatDual(runAdvance, unit)

        val isUp = inputs.verticalBendType == VerticalBendType.INSIDE_RISE
        val bend1Type = if (isUp) "Inside V-Notch (±$dMain)" else "Outside Straight Cut"
        val bend2Type = if (isUp) "Outside Straight Cut" else "Inside V-Notch (±$dMain)"

        val steps = listOf(
            CutStep(1, "Mark Bend 1: $bend1Type", "Mark Bend 1 on both side rails. Leave tray base uncut."),
            CutStep(2, "Measure Center-to-Center ($ccMain)", "Measure $ccMain along the tray to Bend 2 centerline ($spanMain clear rail span between pivot & notch edge)."),
            CutStep(3, "Mark Bend 2: $bend2Type", "Mark Bend 2 on both side rails to bring the tray back horizontal."),
            CutStep(4, "Fold & Splice", "Fold ${if (isUp) "up" else "down"} ${MeasurementFormatter.formatAngle(angle)} at Bend 1, then return horizontal at Bend 2. Secure outside gap ($cMain) with splice plates.")
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("Rail Cut (±)", dMain, dDual, highlight = true),
                MetricReadout("Center-to-Center", ccMain, ccDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Rail Notch / Gap", cMain, cDual),
                MetricReadout("Slope Span", spanMain, spanDual),
                MetricReadout("Run Advance", advMain, advDual),
                MetricReadout("Rail Height Used", MeasurementFormatter.format(h, unit), "Side rail depth")
            ),
            cutHalfWidthMm = d,
            totalNotchMm = totalNotch,
            centerToCenterMm = centerToCenter,
            diagonalCutLengthMm = railCut,
            steps = steps
        )
    }

    private fun calcParallelRun(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val w = inputs.widthMm.coerceAtLeast(25.0)
        val gap = inputs.parallelGapMm.coerceAtLeast(0.0)
        val count = inputs.parallelCount.coerceIn(2, 5)
        val angle = inputs.angleDeg.coerceIn(10.0, 90.0)
        val halfRad = Math.toRadians(angle / 2.0)

        val pitchCc = w + gap
        // Stagger per outer tray so nested turns/offsets preserve exact air gap: S_cc * tan(theta / 2)
        val staggerPerTray = pitchCc * tan(halfRad)
        val d = w * tan(halfRad)
        val totalNotch = 2.0 * d

        val (stagMain, stagDual) = MeasurementFormatter.formatDual(staggerPerTray, unit)
        val (pitchMain, pitchDual) = MeasurementFormatter.formatDual(pitchCc, unit)
        val (dMain, dDual) = MeasurementFormatter.formatDual(d, unit)
        val totalStagger = staggerPerTray * (count - 1)
        val (totStagMain, totStagDual) = MeasurementFormatter.formatDual(totalStagger, unit)

        val trayLines = (0 until count).joinToString(" • ") { idx ->
            val markShift = idx * staggerPerTray
            "T${idx + 1}: +${MeasurementFormatter.format(markShift, unit)}"
        }

        val secondary = mutableListOf(
            MetricReadout("Tray Pitch (CL-CL)", pitchMain, pitchDual),
            MetricReadout("Outer Tray Shift", totStagMain, totStagDual),
            MetricReadout("Tray Marks ($count×)", trayLines, "From inner tray datum")
        )
        val offsetTravelNote = if (inputs.parallelIsOffset) {
            val offset = inputs.offsetMm.coerceAtLeast(10.0)
            val travelCc = offset / sin(Math.toRadians(angle)) + d
            val (ccMain, ccDual) = MeasurementFormatter.formatDual(travelCc, unit)
            secondary.add(MetricReadout("Bend-to-Bend C-C", ccMain, ccDual))
            "Keep identical $ccMain center-to-center travel on all trays while staggering Bend 1 & Bend 2 together by +$stagMain."
        } else {
            "Fold all $count trays ${MeasurementFormatter.formatAngle(angle)} and verify uniform ${MeasurementFormatter.format(gap, unit)} air gap around the bend."
        }

        val steps = listOf(
            CutStep(1, "Measure Rack Pitch ($pitchMain)", "Tray width (${MeasurementFormatter.format(w, unit)}) + air gap (${MeasurementFormatter.format(gap, unit)}) = $pitchMain center-to-center."),
            CutStep(2, "Stagger Each Outer Tray (+$stagMain)", "Advance the bend centerline by $stagMain for each successive outer tray: $trayLines."),
            CutStep(3, "Cut Identical V-Notches (±$dMain)", "All $count trays use the same ±$dMain (${MeasurementFormatter.format(totalNotch, unit)} total) V-cut on their inner rail."),
            CutStep(4, "Align & Bolt Parallel Rack", offsetTravelNote)
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("Stagger / Tray (+)", stagMain, stagDual, highlight = true),
                MetricReadout("V-Cut Back (±)", dMain, dDual, highlight = true)
            ),
            secondaryReadouts = secondary,
            cutHalfWidthMm = d,
            totalNotchMm = totalNotch,
            centerToCenterMm = staggerPerTray,
            diagonalCutLengthMm = w / cos(halfRad),
            steps = steps
        )
    }

    private fun calcTeeCross(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val branchW = inputs.branchWidthMm.coerceAtLeast(25.0)
        val tab = inputs.spliceTabMm.coerceIn(0.0, 60.0)
        val isCross = inputs.junctionType == JunctionType.CROSS
        val mainOpening = branchW
        val tabOuterSpan = branchW + 2.0 * tab

        val (openMain, openDual) = MeasurementFormatter.formatDual(mainOpening, unit)
        val (tabMain, tabDual) = MeasurementFormatter.formatDual(tab, unit)
        val (spanMain, spanDual) = MeasurementFormatter.formatDual(tabOuterSpan, unit)
        val (hMain, _) = MeasurementFormatter.formatDual(inputs.heightMm, unit)

        val sideLabel = if (isCross) "BOTH Side Rails" else "${inputs.direction.label} Side Rail"

        val steps = listOf(
            CutStep(1, "Locate Branch Centerline", "Mark the branch centerline on the main tray's $sideLabel."),
            CutStep(2, "Mark Clear Opening ($openMain)", "Measure ±${MeasurementFormatter.format(branchW / 2.0, unit)} from centerline for the exact $openMain branch width."),
            CutStep(3, "Cut Splice Tabs ($tabMain)", if (tab > 0.0) "Cut the rail vertically at the inner/outer marks ($spanMain total if forming fold-out tabs), or snip cleanly at $openMain and use L-brackets." else "Cut out the $openMain rail section cleanly flush with the tray base."),
            CutStep(4, "Join Branch Tray(s)", "Butt ${if (isCross) "both branch trays" else "the branch tray"} flush to the opening, fold splice tabs onto the branch rails, and bolt securely.")
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("Rail Opening", openMain, openDual, highlight = true),
                MetricReadout("Splice Tab", tabMain, tabDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Outer Cut Span", spanMain, spanDual),
                MetricReadout("Main Width", MeasurementFormatter.format(inputs.widthMm, unit), "Main run"),
                MetricReadout("Rail Height", hMain, if (isCross) "Cut both rails" else "Cut $sideLabel")
            ),
            cutHalfWidthMm = branchW / 2.0,
            totalNotchMm = mainOpening,
            centerToCenterMm = tabOuterSpan,
            diagonalCutLengthMm = inputs.heightMm,
            steps = steps
        )
    }

    private fun calcReducer(inputs: TrayInputs, unit: UnitSystem): TrayCutResult {
        val w1 = inputs.widthMm.coerceAtLeast(50.0)
        val w2 = inputs.narrowWidthMm.coerceIn(25.0, (w1 - 10.0).coerceAtLeast(25.0))
        val length = inputs.reducerLengthMm.coerceAtLeast(50.0)

        val deltaTotal = (w1 - w2).coerceAtLeast(0.0)
        val stepPerSide = when (inputs.reducerAlignment) {
            ReducerAlignment.CENTER -> deltaTotal / 2.0
            ReducerAlignment.LEFT_FLUSH, ReducerAlignment.RIGHT_FLUSH -> deltaTotal
        }
        val taperLen = hypot(length, stepPerSide)
        val taperAngleDeg = Math.toDegrees(atan(stepPerSide / length))

        val (stepMain, stepDual) = MeasurementFormatter.formatDual(stepPerSide, unit)
        val (taperMain, taperDual) = MeasurementFormatter.formatDual(taperLen, unit)
        val (w2Main, w2Dual) = MeasurementFormatter.formatDual(w2, unit)

        val warning = if (inputs.narrowWidthMm >= inputs.widthMm) {
            "Narrow width must be smaller than main tray width."
        } else null

        val railDesc = when (inputs.reducerAlignment) {
            ReducerAlignment.CENTER -> "Both sides taper inward by $stepMain"
            ReducerAlignment.LEFT_FLUSH -> "Left rail straight; Right rail steps inward $stepMain"
            ReducerAlignment.RIGHT_FLUSH -> "Right rail straight; Left rail steps inward $stepMain"
        }

        val steps = listOf(
            CutStep(1, "Mark Transition Zone", "Measure ${MeasurementFormatter.format(length, unit)} along the end of the ${MeasurementFormatter.format(w1, unit)} tray for the taper."),
            CutStep(2, "Mark Target Width ($w2Main)", "At the tray end, lay out the reduced width ($w2Main): $railDesc."),
            CutStep(3, "Cut Base Taper ($taperMain)", "Cut the diagonal edge(s) of length $taperMain across the base, keeping side rail attachment tabs if bending up."),
            CutStep(4, "Fold / Bolt Side Rails", "Form or re-bolt side rails along the ${MeasurementFormatter.formatAngle(taperAngleDeg)} taper and couple to the $w2Main run.")
        )

        return TrayCutResult(
            primaryReadouts = listOf(
                MetricReadout("Step / Taper Side", stepMain, stepDual, highlight = true),
                MetricReadout("Taper Cut Length", taperMain, taperDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Taper Angle", MeasurementFormatter.formatAngle(taperAngleDeg), "From run axis"),
                MetricReadout("Target Width", w2Main, w2Dual),
                MetricReadout("Alignment", inputs.reducerAlignment.label, railDesc)
            ),
            cutHalfWidthMm = stepPerSide,
            totalNotchMm = deltaTotal,
            centerToCenterMm = length,
            diagonalCutLengthMm = taperLen,
            warningMessage = warning,
            steps = steps
        )
    }
}
