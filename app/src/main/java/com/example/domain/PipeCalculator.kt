package com.example.domain

import com.example.model.ConduitType
import com.example.model.CutStep
import com.example.model.MetricReadout
import com.example.model.PipeBendResult
import com.example.model.PipeInputs
import com.example.model.PipeMark
import com.example.model.PipeMode
import com.example.model.UnitSystem
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

object PipeCalculator {

    fun calculate(inputs: PipeInputs, unit: UnitSystem): PipeBendResult {
        val deductMm = inputs.customDeductMm ?: inputs.tradeSize.defaultDeductMm(inputs.conduitType)
        val gainMm = inputs.customGainMm ?: inputs.tradeSize.defaultGainMm(inputs.conduitType)

        return when (inputs.mode) {
            PipeMode.STUB_90 -> calcStub90(inputs, unit, deductMm, gainMm)
            PipeMode.OFFSET -> calcOffset(inputs, unit, deductMm, gainMm)
            PipeMode.ROLLING_OFFSET -> calcRollingOffset(inputs, unit, deductMm, gainMm)
            PipeMode.SADDLE_3PT -> calcSaddle3Pt(inputs, unit, deductMm, gainMm)
            PipeMode.SADDLE_4PT -> calcSaddle4Pt(inputs, unit, deductMm, gainMm)
            PipeMode.KICK_90 -> calcKick90(inputs, unit, deductMm, gainMm)
            PipeMode.PARALLEL -> calcParallelRuns(inputs, unit, deductMm, gainMm)
        }
    }

    private fun conduitTypeWarning(inputs: PipeInputs): String? = when {
        (inputs.conduitType == ConduitType.IMC || inputs.conduitType == ConduitType.RMC) &&
            inputs.tradeSize.inchesNominal >= 1.25 ->
            "1-1/4\"+ ${inputs.conduitType.label} requires mechanical, ratchet, or hydraulic bender (do not hand bend)."
        inputs.conduitType == ConduitType.PVC && inputs.tradeSize.inchesNominal >= 1.25 ->
            "Heat ${inputs.tradeSize.label} PVC evenly in hot box and insert bending plugs to prevent kinking."
        else -> null
    }

    private fun calcStub90(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val stub = inputs.stubHeightMm.coerceAtLeast(25.0)
        val mark1 = stub - deductMm
        val backToBack = inputs.backToBackEnabled
        val totalSpan = inputs.backToBackDistMm.coerceAtLeast(100.0)
        val mark2 = totalSpan - gainMm

        val (m1Main, m1Dual) = MeasurementFormatter.formatDual(mark1, unit)
        val (dedMain, dedDual) = MeasurementFormatter.formatDual(deductMm, unit)
        val (gainMain, gainDual) = MeasurementFormatter.formatDual(gainMm, unit)
        val (m2Main, m2Dual) = MeasurementFormatter.formatDual(mark2, unit)
        val minRadiusMm = inputs.tradeSize.necMinRadiusIn * MeasurementFormatter.MM_PER_INCH

        val warning = buildList {
            if (mark1 <= 0.0) {
                add("Stub height is shorter than bender deduct ($dedMain). Bend a longer stub first, then cut tail to length.")
            }
            conduitTypeWarning(inputs)?.let { add(it) }
        }.firstOrNull()

        val marks = mutableListOf(
            PipeMark("Arrow Mark", mark1.coerceAtLeast(0.0), 90.0, "Arrow")
        )
        val primary = mutableListOf(
            MetricReadout("Bender Arrow Mark", if (mark1 > 0) m1Main else "Cut Tail", if (mark1 > 0) m1Dual else "Stub < Deduct", highlight = true),
            MetricReadout("Bender Deduct", dedMain, dedDual, highlight = !backToBack)
        )
        if (backToBack) {
            marks.add(PipeMark("Star Mark (2nd 90°)", mark2.coerceAtLeast(0.0), 90.0, "Star"))
            primary[1] = MetricReadout("Back-to-Back Mark", m2Main, m2Dual, highlight = true)
        }

        val secondary = listOf(
            MetricReadout("90° Gain", gainMain, gainDual),
            MetricReadout("Recommended Tool", inputs.tradeSize.recommendedShoe(inputs.conduitType), inputs.conduitType.label),
            MetricReadout("NEC Min Radius", MeasurementFormatter.format(minRadiusMm, unit), "Ch. 9 Table 2")
        )

        val steps = mutableListOf(
            CutStep(1, "Select Bender / Tool", "Use ${inputs.tradeSize.recommendedShoe(inputs.conduitType)} for ${inputs.tradeSize.label} ${inputs.conduitType.label}."),
            CutStep(2, "Mark Stub at $m1Main", if (mark1 > 0) "Measure ${MeasurementFormatter.format(stub, unit)} minus $dedMain deduct = $m1Main from conduit end. Align on bender ARROW." else "Stub is shorter than $dedMain deduct; bend 90° anywhere past deduct, then trim stub to ${MeasurementFormatter.format(stub, unit)}."),
            CutStep(3, "Bend 90° Level", "Apply steady pressure${if (inputs.conduitType == ConduitType.IMC || inputs.conduitType == ConduitType.RMC) " (allow ~1-2° springback)" else if (inputs.conduitType == ConduitType.PVC) " and cool with wet sponge" else ""} until plumb at 90°.")
        )
        if (backToBack) {
            steps.add(CutStep(4, "Back-to-Back 2nd 90° ($m2Main)", "Hook tape on back of 1st 90°, mark $m2Main (total ${MeasurementFormatter.format(totalSpan, unit)} minus $gainMain gain), and align on bender STAR point."))
        }

        return PipeBendResult(
            primaryReadouts = primary,
            secondaryReadouts = secondary,
            marks = marks,
            multiplier = 1.0,
            shrinkageMm = gainMm,
            deductMm = deductMm,
            gainMm = gainMm,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcOffset(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val offset = inputs.offsetHeightMm.coerceAtLeast(5.0)
        val angle = inputs.bendAngleDeg.coerceIn(5.0, 60.0)
        val rad = Math.toRadians(angle)
        val halfRad = Math.toRadians(angle / 2.0)

        val multiplier = 1.0 / sin(rad)
        val travel = offset * multiplier
        val shrink = offset * tan(halfRad)
        val obstacleDist = inputs.obstacleDistMm.coerceAtLeast(travel)
        val mark2 = obstacleDist + shrink
        val mark1 = (mark2 - travel).coerceAtLeast(0.0)

        val (travMain, travDual) = MeasurementFormatter.formatDual(travel, unit)
        val (shrMain, shrDual) = MeasurementFormatter.formatDual(shrink, unit)
        val (m1Main, m1Dual) = MeasurementFormatter.formatDual(mark1, unit)
        val (m2Main, m2Dual) = MeasurementFormatter.formatDual(mark2, unit)
        val multStr = String.format(Locale.US, "%.2f×", multiplier)

        val warning = buildList {
            if (mark2 - travel < 0.0) {
                add("Obstacle distance is shorter than offset travel ($travMain). Increase obstacle distance or use steeper angle.")
            }
            if (angle > 45.0) {
                add("Offsets steeper than 45° are hard to pull wire through. Keep total bends ≤ 360° per NEC.")
            }
            conduitTypeWarning(inputs)?.let { add(it) }
        }.firstOrNull()

        val steps = listOf(
            CutStep(1, "Calculate Travel & Shrink", "Offset × $multStr = $travMain between marks. Total conduit shrinkage = $shrMain."),
            CutStep(2, "Mark Conduit ($m1Main & $m2Main)", "Mark 2 at $m2Main (obstacle + $shrMain shrink), then measure back $travMain to Mark 1 ($m1Main)."),
            CutStep(3, "Bend Mark 1 (${MeasurementFormatter.formatAngle(angle)})", "Align Mark 1 on bender ARROW and bend ${MeasurementFormatter.formatAngle(angle)}."),
            CutStep(4, "Rotate 180° & Bend Mark 2", "Slide bender to Mark 2, rotate conduit 180° in-plane (check no dog-leg), and bend ${MeasurementFormatter.formatAngle(angle)}.")
        )

        return PipeBendResult(
            primaryReadouts = listOf(
                MetricReadout("Distance Between Marks", travMain, travDual, highlight = true),
                MetricReadout("Multiplier", multStr, "1 / sin(${MeasurementFormatter.formatAngle(angle)})", highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Shrinkage", shrMain, shrDual),
                MetricReadout("Mark 1 (Arrow)", m1Main, m1Dual),
                MetricReadout("Mark 2 (Arrow)", m2Main, m2Dual),
                MetricReadout("Tool / Shoe", inputs.tradeSize.recommendedShoe(inputs.conduitType), inputs.conduitType.label)
            ),
            marks = listOf(
                PipeMark("Mark 1", mark1, angle, "Arrow"),
                PipeMark("Mark 2", mark2, -angle, "Arrow")
            ),
            multiplier = multiplier,
            shrinkageMm = shrink,
            deductMm = deductMm,
            gainMm = gainMm,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcRollingOffset(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val rise = inputs.offsetHeightMm.coerceAtLeast(5.0)
        val roll = inputs.rollHorizontalMm.coerceAtLeast(5.0)
        val angle = inputs.bendAngleDeg.coerceIn(10.0, 60.0)
        val rad = Math.toRadians(angle)
        val halfRad = Math.toRadians(angle / 2.0)

        val trueOffset = hypot(rise, roll)
        val rollAngleDeg = Math.toDegrees(atan2(rise, roll))
        val multiplier = 1.0 / sin(rad)
        val travel = trueOffset * multiplier
        val shrink = trueOffset * tan(halfRad)
        val mark2 = inputs.obstacleDistMm + shrink
        val mark1 = (mark2 - travel).coerceAtLeast(0.0)

        val (trueMain, trueDual) = MeasurementFormatter.formatDual(trueOffset, unit)
        val (travMain, travDual) = MeasurementFormatter.formatDual(travel, unit)
        val (shrMain, shrDual) = MeasurementFormatter.formatDual(shrink, unit)
        val (m1Main, m1Dual) = MeasurementFormatter.formatDual(mark1, unit)
        val (m2Main, m2Dual) = MeasurementFormatter.formatDual(mark2, unit)
        val multStr = String.format(Locale.US, "%.2f×", multiplier)

        val warning = buildList {
            if (mark2 - travel < 0.0) {
                add("Obstacle distance is shorter than rolling travel ($travMain).")
            }
            conduitTypeWarning(inputs)?.let { add(it) }
        }.firstOrNull()

        val steps = listOf(
            CutStep(1, "Find True Offset ($trueMain)", "√(Rise² + Roll²) = √(${MeasurementFormatter.format(rise, unit)}² + ${MeasurementFormatter.format(roll, unit)}²) = $trueMain."),
            CutStep(2, "Compute Mark Spacing ($travMain)", "$trueMain × $multStr = $travMain between bends (Shrink = $shrMain)."),
            CutStep(3, "Mark Conduit ($m1Main & $m2Main)", "Mark 2 at $m2Main (obstacle + $shrMain), Mark 1 back by $travMain at $m1Main."),
            CutStep(4, "Bend & Roll ${MeasurementFormatter.formatAngle(rollAngleDeg)}", "Bend Mark 1 (${MeasurementFormatter.formatAngle(angle)}), flip 180°, bend Mark 2 (${MeasurementFormatter.formatAngle(angle)}), then roll assembly ${MeasurementFormatter.formatAngle(rollAngleDeg)} around the axis so both rise & roll align.")
        )

        return PipeBendResult(
            primaryReadouts = listOf(
                MetricReadout("True 3D Offset", trueMain, trueDual, highlight = true),
                MetricReadout("Travel Between Marks", travMain, "$travDual ($multStr)", highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Shrinkage", shrMain, shrDual),
                MetricReadout("Roll Plane Angle", MeasurementFormatter.formatAngle(rollAngleDeg), "atan2(Rise, Roll)"),
                MetricReadout("Mark 1 / Mark 2", "$m1Main • $m2Main", m1Dual),
                MetricReadout("Tool / Shoe", inputs.tradeSize.recommendedShoe(inputs.conduitType), inputs.conduitType.label)
            ),
            marks = listOf(
                PipeMark("Mark 1", mark1, angle, "Arrow"),
                PipeMark("Mark 2", mark2, -angle, "Arrow")
            ),
            multiplier = multiplier,
            shrinkageMm = shrink,
            deductMm = deductMm,
            gainMm = gainMm,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcSaddle3Pt(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val height = inputs.saddleHeightMm.coerceAtLeast(10.0)
        val centerAngle = inputs.saddleCenterAngleDeg.coerceIn(20.0, 60.0)
        val outerAngle = centerAngle / 2.0
        val outerRad = Math.toRadians(outerAngle)
        val quarterRad = Math.toRadians(centerAngle / 4.0)

        val outerMult = 1.0 / sin(outerRad)
        val outerSpacing = height * outerMult
        val centerShift = height * tan(quarterRad)
        val totalShrink = 2.0 * centerShift

        val centerMark = inputs.obstacleDistMm + centerShift
        val markA = (centerMark - outerSpacing).coerceAtLeast(0.0)
        val markC = centerMark + outerSpacing

        val (spMain, spDual) = MeasurementFormatter.formatDual(outerSpacing, unit)
        val (csMain, csDual) = MeasurementFormatter.formatDual(centerShift, unit)
        val (shMain, shDual) = MeasurementFormatter.formatDual(totalShrink, unit)
        val (aMain, _) = MeasurementFormatter.formatDual(markA, unit)
        val (bMain, _) = MeasurementFormatter.formatDual(centerMark, unit)
        val (cMain, _) = MeasurementFormatter.formatDual(markC, unit)

        val warning = buildList {
            if (centerMark - outerSpacing < 0.0) {
                add("Obstacle center is too close to conduit end for the outer bend mark.")
            }
            conduitTypeWarning(inputs)?.let { add(it) }
        }.firstOrNull()

        val steps = listOf(
            CutStep(1, "Shift Center Mark (+$csMain)", "Add $csMain forward shrinkage to obstacle distance: Center Mark B = $bMain."),
            CutStep(2, "Mark Outer Bends (±$spMain)", "Measure $spMain each way from Center Mark B: Mark A = $aMain, Mark C = $cMain."),
            CutStep(3, "Bend Center (${MeasurementFormatter.formatAngle(centerAngle)})", "Align Center Mark B on bender RIM/NOTCH (center of bend) and bend ${MeasurementFormatter.formatAngle(centerAngle)}."),
            CutStep(4, "Flip 180° & Bend Outer (${MeasurementFormatter.formatAngle(outerAngle)})", "Rotate conduit 180°, align Marks A and C on bender ARROW/RIM, and bend ${MeasurementFormatter.formatAngle(outerAngle)} each until legs lie flat.")
        )

        return PipeBendResult(
            primaryReadouts = listOf(
                MetricReadout("Outer Spacing (±)", spMain, spDual, highlight = true),
                MetricReadout("Center Shift (+)", csMain, csDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Angles", "${MeasurementFormatter.formatAngle(outerAngle)} / ${MeasurementFormatter.formatAngle(centerAngle)} / ${MeasurementFormatter.formatAngle(outerAngle)}", "Outer / Center / Outer"),
                MetricReadout("Total Shrinkage", shMain, shDual),
                MetricReadout("Marks A / B / C", "$aMain • $bMain • $cMain", "From conduit end")
            ),
            marks = listOf(
                PipeMark("A", markA, outerAngle, "Arrow"),
                PipeMark("B (Center)", centerMark, -centerAngle, "Center Rim"),
                PipeMark("C", markC, outerAngle, "Arrow")
            ),
            multiplier = outerMult,
            shrinkageMm = totalShrink,
            deductMm = deductMm,
            gainMm = gainMm,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcSaddle4Pt(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val height = inputs.saddleHeightMm.coerceAtLeast(10.0)
        val obsWidth = inputs.obstacleWidthMm.coerceAtLeast(25.0)
        val margin = inputs.clearanceMarginMm.coerceAtLeast(0.0)
        val angle = inputs.bendAngleDeg.coerceIn(15.0, 45.0)

        val rad = Math.toRadians(angle)
        val halfRad = Math.toRadians(angle / 2.0)
        val multiplier = 1.0 / sin(rad)
        val travel = height * multiplier
        val shrinkPerSide = height * tan(halfRad)
        val totalShrink = 2.0 * shrinkPerSide
        val topSpan = obsWidth + 2.0 * margin

        val markB = inputs.obstacleDistMm - margin + shrinkPerSide
        val markA = (markB - travel).coerceAtLeast(0.0)
        val markC = markB + topSpan
        val markD = markC + travel

        val (travMain, travDual) = MeasurementFormatter.formatDual(travel, unit)
        val (topMain, topDual) = MeasurementFormatter.formatDual(topSpan, unit)
        val (shrMain, shrDual) = MeasurementFormatter.formatDual(shrinkPerSide, unit)
        val (aMain, _) = MeasurementFormatter.formatDual(markA, unit)
        val (bMain, _) = MeasurementFormatter.formatDual(markB, unit)
        val (cMain, _) = MeasurementFormatter.formatDual(markC, unit)
        val (dMain, _) = MeasurementFormatter.formatDual(markD, unit)

        val warning = buildList {
            if (markB - travel < 0.0) {
                add("Obstacle start is too close to conduit end for Mark A.")
            }
            conduitTypeWarning(inputs)?.let { add(it) }
        }.firstOrNull()

        val steps = listOf(
            CutStep(1, "Offset 1 Up (A=$aMain, B=$bMain)", "Add $shrMain shrink to front clearance; Mark B = $bMain, Mark A = $aMain (spaced $travMain)."),
            CutStep(2, "Top Span (B→C = $topMain)", "Measure $topMain past Mark B to Mark C ($cMain), then $travMain past C to Mark D ($dMain)."),
            CutStep(3, "Bend 1st Offset (A & B)", "Bend A (${MeasurementFormatter.formatAngle(angle)}), flip 180°, bend B (${MeasurementFormatter.formatAngle(angle)}) to clear obstacle height."),
            CutStep(4, "Bend 2nd Offset (C & D)", "Keep orientation at C, bend ${MeasurementFormatter.formatAngle(angle)} down, flip 180° at D, bend ${MeasurementFormatter.formatAngle(angle)} parallel.")
        )

        return PipeBendResult(
            primaryReadouts = listOf(
                MetricReadout("Leg Travel (A-B / C-D)", travMain, travDual, highlight = true),
                MetricReadout("Top Span (B-C)", topMain, topDual, highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Shrink / Offset", shrMain, shrDual),
                MetricReadout("Marks A / B", "$aMain • $bMain", "Approach offset"),
                MetricReadout("Marks C / D", "$cMain • $dMain", "Return offset")
            ),
            marks = listOf(
                PipeMark("A", markA, angle, "Arrow"),
                PipeMark("B", markB, -angle, "Arrow"),
                PipeMark("C", markC, -angle, "Arrow"),
                PipeMark("D", markD, angle, "Arrow")
            ),
            multiplier = multiplier,
            shrinkageMm = totalShrink,
            deductMm = deductMm,
            gainMm = gainMm,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcKick90(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val stub = inputs.stubHeightMm.coerceAtLeast(25.0)
        val kick = inputs.kickHeightMm.coerceAtLeast(5.0)
        val angle = inputs.bendAngleDeg.coerceIn(5.0, 45.0)

        val kickRad = Math.toRadians(angle)
        val multiplier = 1.0 / sin(kickRad)
        val kickShrink = kick * tan(Math.toRadians(angle / 2.0))
        val stubMark = stub - deductMm + kickShrink
        val kickDistFrom90 = kick * multiplier

        val (smMain, smDual) = MeasurementFormatter.formatDual(stubMark, unit)
        val (kdMain, kdDual) = MeasurementFormatter.formatDual(kickDistFrom90, unit)
        val (ksMain, ksDual) = MeasurementFormatter.formatDual(kickShrink, unit)
        val multStr = String.format(Locale.US, "%.2f×", multiplier)

        val warning = buildList {
            if (stubMark <= 0.0) {
                add("90° mark is negative (${MeasurementFormatter.format(stub, unit)} stub < ${MeasurementFormatter.format(deductMm, unit)} deduct). Bend a longer stub and trim tail.")
            }
            conduitTypeWarning(inputs)?.let { add(it) }
        }.firstOrNull()

        val steps = listOf(
            CutStep(1, "Calculate 90° Mark ($smMain)", "Stub (${MeasurementFormatter.format(stub, unit)}) − Deduct (${MeasurementFormatter.format(deductMm, unit)}) + Shrink ($ksMain) = $smMain from pipe end."),
            CutStep(2, "Bend 90° Stub", "Align $smMain mark on bender ARROW and pull 90° level."),
            CutStep(3, "Mark Kick from Back of 90° ($kdMain)", "Measure ${MeasurementFormatter.format(kick, unit)} × $multStr = $kdMain from the back of the 90° bend along the straight leg."),
            CutStep(4, "Roll 90° & Bend Kick (${MeasurementFormatter.formatAngle(angle)})", "Place kick mark on ARROW with handle toward the 90°, rotate conduit 90° into kick plane, and bend ${MeasurementFormatter.formatAngle(angle)}.")
        )

        return PipeBendResult(
            primaryReadouts = listOf(
                MetricReadout("90° Arrow Mark", if (stubMark > 0) smMain else "Cut Tail", if (stubMark > 0) smDual else "Stub < Deduct", highlight = true),
                MetricReadout("Kick from Back of 90°", kdMain, "$kdDual ($multStr)", highlight = true)
            ),
            secondaryReadouts = listOf(
                MetricReadout("Kick Shrink (+90°)", ksMain, ksDual),
                MetricReadout("Multiplier", multStr, "At ${MeasurementFormatter.formatAngle(angle)} kick"),
                MetricReadout("Tool / Shoe", inputs.tradeSize.recommendedShoe(inputs.conduitType), inputs.conduitType.label)
            ),
            marks = listOf(
                PipeMark("90° Stub", stubMark.coerceAtLeast(0.0), 90.0, "Arrow"),
                PipeMark("Kick (from 90°)", kickDistFrom90, angle, "Arrow")
            ),
            multiplier = multiplier,
            shrinkageMm = kickShrink,
            deductMm = deductMm,
            gainMm = gainMm,
            warningMessage = warning,
            steps = steps
        )
    }

    private fun calcParallelRuns(
        inputs: PipeInputs,
        unit: UnitSystem,
        deductMm: Double,
        gainMm: Double
    ): PipeBendResult {
        val count = inputs.parallelCount.coerceIn(2, 6)
        val od = inputs.tradeSize.outerDiameterMm(inputs.conduitType)
        val minSpacing = od + 6.0
        val spacing = inputs.parallelSpacingMm.coerceAtLeast(minSpacing)
        val isOffset = inputs.parallelIsOffset
        val spacingWarning = if (inputs.parallelSpacingMm < od + 2.0) {
            "Requested C-C spacing was widened to ${MeasurementFormatter.format(spacing, unit)} to clear ${inputs.tradeSize.label} ${inputs.conduitType.label} OD."
        } else null
        val combinedWarning = spacingWarning ?: conduitTypeWarning(inputs)

        return if (isOffset) {
            val angle = inputs.bendAngleDeg.coerceIn(10.0, 60.0)
            val rad = Math.toRadians(angle)
            val halfRad = Math.toRadians(angle / 2.0)
            val multiplier = 1.0 / sin(rad)
            val travel = inputs.offsetHeightMm.coerceAtLeast(10.0) * multiplier
            val stagger = spacing * tan(halfRad)
            val shrink = inputs.offsetHeightMm.coerceAtLeast(10.0) * tan(halfRad)

            val (travMain, travDual) = MeasurementFormatter.formatDual(travel, unit)
            val (stagMain, stagDual) = MeasurementFormatter.formatDual(stagger, unit)
            val pipeList = (1..count).joinToString(" • ") { idx ->
                val shift = (idx - 1) * stagger
                "P$idx: +${MeasurementFormatter.format(shift, unit)}"
            }

            val marks = (0 until count).map { idx ->
                PipeMark("Pipe ${idx + 1} M1", inputs.obstacleDistMm + idx * stagger, angle, "Arrow")
            }

            PipeBendResult(
                primaryReadouts = listOf(
                    MetricReadout("Stagger / Conduit (+)", stagMain, stagDual, highlight = true),
                    MetricReadout("Offset Travel", travMain, travDual, highlight = true)
                ),
                secondaryReadouts = listOf(
                    MetricReadout("C-C Spacing", MeasurementFormatter.format(spacing, unit), "Clear gap ${MeasurementFormatter.format(spacing - od, unit)}"),
                    MetricReadout("Start Mark Shift", pipeList, "Keep identical travel $travMain"),
                    MetricReadout("Shrinkage", MeasurementFormatter.format(shrink, unit), "At ${MeasurementFormatter.formatAngle(angle)}")
                ),
                marks = marks,
                multiplier = multiplier,
                shrinkageMm = shrink,
                deductMm = deductMm,
                gainMm = gainMm,
                warningMessage = combinedWarning,
                steps = listOf(
                    CutStep(1, "Calculate Stagger ($stagMain)", "Center-to-center spacing (${MeasurementFormatter.format(spacing, unit)}) × tan(${MeasurementFormatter.formatAngle(angle / 2.0)}) = $stagMain per pipe."),
                    CutStep(2, "Shift Start Marks ($pipeList)", "Advance Mark 1 & Mark 2 together by +$stagMain on each successive outer conduit."),
                    CutStep(3, "Keep Identical Travel ($travMain)", "All $count conduits use the exact same $travMain distance between Mark 1 and Mark 2."),
                    CutStep(4, "Align Planes on Rack", "Bend all conduits ${MeasurementFormatter.formatAngle(angle)} and verify uniform spacing along the diagonal.")
                )
            )
        } else {
            // Concentric 90° Parallel Stubs
            val baseRadius = inputs.tradeSize.necMinRadiusIn * MeasurementFormatter.MM_PER_INCH
            val baseStub = inputs.stubHeightMm.coerceAtLeast(100.0)
            val baseMark1 = (baseStub - deductMm).coerceAtLeast(0.0)

            val (spMain, spDual) = MeasurementFormatter.formatDual(spacing, unit)
            val (r1Main, r1Dual) = MeasurementFormatter.formatDual(baseRadius, unit)

            val pipeList = (1..count).joinToString(" • ") { idx ->
                val adj = (idx - 1) * spacing
                "P$idx: +${MeasurementFormatter.format(adj, unit)}"
            }
            val marks = (0 until count).map { idx ->
                PipeMark("P${idx + 1} R=${MeasurementFormatter.format(baseRadius + idx * spacing, unit)}", baseMark1 + idx * spacing, 90.0, "Arrow")
            }

            PipeBendResult(
                primaryReadouts = listOf(
                    MetricReadout("Radius / Stub Step (+)", spMain, spDual, highlight = true),
                    MetricReadout("Inner CLR (R₁)", r1Main, r1Dual, highlight = true)
                ),
                secondaryReadouts = listOf(
                    MetricReadout("Concentric Marks", pipeList, "Outer stub & back-to-back shift"),
                    MetricReadout("Developed 90° Arc", MeasurementFormatter.format(baseRadius * Math.PI / 2.0, unit), "R₁ × π/2"),
                    MetricReadout("Tool / Shoe", inputs.tradeSize.recommendedShoe(inputs.conduitType), inputs.conduitType.label)
                ),
                marks = marks,
                multiplier = 1.0,
                shrinkageMm = gainMm,
                deductMm = deductMm,
                gainMm = gainMm,
                warningMessage = combinedWarning,
                steps = listOf(
                    CutStep(1, "Set Inner Radius R₁ ($r1Main)", "Establish inner pipe centerline radius R₁ and rack center-to-center pitch ($spMain)."),
                    CutStep(2, "Step Outer Radii (+$spMain)", "Each outer conduit increases centerline radius, stub height, and back-to-back dimension by +$spMain: $pipeList."),
                    CutStep(3, "Compute Segment Developed Length", "For large hydraulic concentric 90s, use Developed Length = Rₖ × 1.571 divided across an odd number of shots (e.g., 9 or 13)."),
                    CutStep(4, "Maintain Same Plane", "Use a level on every bend so all $count concentric 90s sit flat on the strut rack.")
                )
            )
        }
    }
}
