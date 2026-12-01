package com.example

import com.example.domain.MeasurementFormatter
import com.example.domain.PipeCalculator
import com.example.domain.TrayCalculator
import com.example.model.ConduitType
import com.example.model.PipeInputs
import com.example.model.PipeMode
import com.example.model.PipeTradeSize
import com.example.model.TrayInputs
import com.example.model.TrayMode
import com.example.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorUnitTest {

    @Test
    fun trayTurn300mm45deg_matchesTraysWorkExactGeometry() {
        val result = TrayCalculator.calculate(
            TrayInputs(
                mode = TrayMode.TURN,
                widthMm = 300.0,
                angleDeg = 45.0,
                cutsCount = 1
            ),
            UnitSystem.METRIC
        )
        // 300 * tan(22.5°) = 124.264 mm each way, 248.528 mm total opening
        assertEquals(124.26, result.cutHalfWidthMm, 0.05)
        assertEquals(248.53, result.totalNotchMm, 0.05)
    }

    @Test
    fun trayOffset300mm45deg_computesExactCenterToCenter() {
        val result = TrayCalculator.calculate(
            TrayInputs(
                mode = TrayMode.OFFSET,
                widthMm = 300.0,
                offsetMm = 300.0,
                angleDeg = 45.0
            ),
            UnitSystem.METRIC
        )
        // O/sin(45) + W*tan(22.5) = 424.26 + 124.26 = 548.53 mm
        assertEquals(548.53, result.centerToCenterMm, 0.1)
    }

    @Test
    fun emt3QuarterStub90_uses6InchDeduct() {
        val result = PipeCalculator.calculate(
            PipeInputs(
                conduitType = ConduitType.EMT,
                tradeSize = PipeTradeSize.THREE_QUARTER,
                mode = PipeMode.STUB_90,
                stubHeightMm = MeasurementFormatter.inchesToMm(12.0)
            ),
            UnitSystem.IMPERIAL
        )
        // 12" - 6" deduct = 6" arrow mark
        assertEquals(6.0, MeasurementFormatter.mmToInches(result.marks.first().positionMm), 0.01)
    }

    @Test
    fun imc3QuarterStub90_uses8InchDeductAndNextShoe() {
        val result = PipeCalculator.calculate(
            PipeInputs(
                conduitType = ConduitType.IMC,
                tradeSize = PipeTradeSize.THREE_QUARTER,
                mode = PipeMode.STUB_90,
                stubHeightMm = MeasurementFormatter.inchesToMm(14.0)
            ),
            UnitSystem.IMPERIAL
        )
        // 14" - 8" deduct = 6" arrow mark
        assertEquals(8.0, MeasurementFormatter.mmToInches(result.deductMm), 0.01)
        assertEquals(6.0, MeasurementFormatter.mmToInches(result.marks.first().positionMm), 0.01)
    }

    @Test
    fun pipeOffset30deg_uses2xMultiplierAndQuarterInchShrink() {
        val result = PipeCalculator.calculate(
            PipeInputs(
                mode = PipeMode.OFFSET,
                offsetHeightMm = MeasurementFormatter.inchesToMm(6.0),
                bendAngleDeg = 30.0,
                obstacleDistMm = MeasurementFormatter.inchesToMm(20.0)
            ),
            UnitSystem.IMPERIAL
        )
        assertEquals(2.0, result.multiplier, 0.001)
        // 6 * tan(15°) = 1.6077 in
        assertEquals(1.608, MeasurementFormatter.mmToInches(result.shrinkageMm), 0.01)
    }

    @Test
    fun pipeSaddle3Pt45deg_computesCenterShiftAndOuterSpacing() {
        val result = PipeCalculator.calculate(
            PipeInputs(
                mode = PipeMode.SADDLE_3PT,
                saddleHeightMm = MeasurementFormatter.inchesToMm(4.0),
                saddleCenterAngleDeg = 45.0,
                obstacleDistMm = MeasurementFormatter.inchesToMm(24.0)
            ),
            UnitSystem.IMPERIAL
        )
        val markA = MeasurementFormatter.mmToInches(result.marks[0].positionMm)
        val markB = MeasurementFormatter.mmToInches(result.marks[1].positionMm)
        val markC = MeasurementFormatter.mmToInches(result.marks[2].positionMm)
        // Center shift ~ 4 * tan(11.25°) = 0.795" -> Mark B = 24.795"
        assertTrue(markB > 24.7 && markB < 24.9)
        // Outer spacing = 4 / sin(22.5°) = 10.45"
        assertEquals(10.45, markB - markA, 0.05)
        assertEquals(10.45, markC - markB, 0.05)
    }

    @Test
    fun pipeKick90_computesShrinkAdjustedStubAndKickDistance() {
        val result = PipeCalculator.calculate(
            PipeInputs(
                conduitType = ConduitType.EMT,
                tradeSize = PipeTradeSize.THREE_QUARTER,
                mode = PipeMode.KICK_90,
                stubHeightMm = MeasurementFormatter.inchesToMm(24.0),
                kickHeightMm = MeasurementFormatter.inchesToMm(4.0),
                bendAngleDeg = 30.0
            ),
            UnitSystem.IMPERIAL
        )
        // 24 - 6 + 4*tan(15) = 19.07"
        assertEquals(19.07, MeasurementFormatter.mmToInches(result.marks[0].positionMm), 0.05)
        // 4 / sin(30) = 8.0"
        assertEquals(8.0, MeasurementFormatter.mmToInches(result.marks[1].positionMm), 0.01)
    }

    @Test
    fun fractionalInchFormatter_formatsTapeMeasureSixteenths() {
        assertEquals("4-7/8", MeasurementFormatter.formatFractionalInches(4.875))
        assertEquals("11-13/16", MeasurementFormatter.formatFractionalInches(11.8125))
        assertEquals("6", MeasurementFormatter.formatFractionalInches(6.0))
    }

    @Test
    fun trayRollingOffset_computesTrue3DOffsetAndTravel() {
        val result = TrayCalculator.calculate(
            TrayInputs(
                mode = TrayMode.ROLLING_OFFSET,
                widthMm = 300.0,
                heightMm = 50.0,
                offsetMm = 300.0,
                rollVerticalMm = 400.0,
                angleDeg = 45.0
            ),
            UnitSystem.METRIC
        )
        // True 3D offset = sqrt(300^2 + 400^2) = 500 mm
        // Travel = 500/sin(45) + 300*tan(22.5) = 707.11 + 124.26 = 831.37 mm
        assertEquals(124.26, result.cutHalfWidthMm, 0.1)
        assertEquals(831.37, result.centerToCenterMm, 0.2)
    }

    @Test
    fun trayParallelRun_computesExactNestedStagger() {
        val result = TrayCalculator.calculate(
            TrayInputs(
                mode = TrayMode.PARALLEL_RUN,
                widthMm = 300.0,
                parallelGapMm = 50.0,
                parallelCount = 3,
                angleDeg = 90.0
            ),
            UnitSystem.METRIC
        )
        // Pitch = 350 mm, angle = 90 -> stagger = 350 * tan(45) = 350.0 mm
        assertEquals(350.0, result.centerToCenterMm, 0.1)
        assertEquals(300.0, result.cutHalfWidthMm, 0.1)
    }

    @Test
    fun trayTurnWithLadderRungPitch_detectsConflict() {
        // 300 mm tray at 45 deg -> d = 124.26 mm; 250 mm pitch -> 124.26 % 250 = 124.26 (clear)
        val clearResult = TrayCalculator.calculate(
            TrayInputs(
                mode = TrayMode.TURN,
                widthMm = 300.0,
                angleDeg = 45.0,
                rungPitchMm = 250.0
            ),
            UnitSystem.METRIC
        )
        assertTrue(clearResult.secondaryReadouts.any { it.value.contains("Clear") })

        // 300 mm tray at 90 deg -> d = 300 mm; 300 mm pitch -> lands directly on rung!
        val conflictResult = TrayCalculator.calculate(
            TrayInputs(
                mode = TrayMode.TURN,
                widthMm = 300.0,
                angleDeg = 90.0,
                rungPitchMm = 300.0
            ),
            UnitSystem.METRIC
        )
        assertTrue(conflictResult.secondaryReadouts.any { it.value.contains("Conflict") })
        assertTrue(conflictResult.warningMessage?.contains("ladder rung") == true)
    }

    @Test
    fun pipeRollingOffset_computesTrueHypotenuseAndTravel() {
        val result = PipeCalculator.calculate(
            PipeInputs(
                mode = PipeMode.ROLLING_OFFSET,
                offsetHeightMm = MeasurementFormatter.inchesToMm(3.0),
                rollHorizontalMm = MeasurementFormatter.inchesToMm(4.0),
                bendAngleDeg = 30.0,
                obstacleDistMm = MeasurementFormatter.inchesToMm(20.0)
            ),
            UnitSystem.IMPERIAL
        )
        // True offset = 5", 30° multiplier = 2.0 -> travel = 10"
        val m1 = MeasurementFormatter.mmToInches(result.marks[0].positionMm)
        val m2 = MeasurementFormatter.mmToInches(result.marks[1].positionMm)
        assertEquals(10.0, m2 - m1, 0.05)
        // Shrinkage = 5 * tan(15°) = 1.3397"
        assertEquals(1.34, MeasurementFormatter.mmToInches(result.shrinkageMm), 0.02)
    }

    @Test
    fun pipeParallelOffsetAndConcentric90_computeCorrectStaggerAndSteps() {
        val offsetResult = PipeCalculator.calculate(
            PipeInputs(
                mode = PipeMode.PARALLEL,
                parallelIsOffset = true,
                parallelCount = 3,
                parallelSpacingMm = MeasurementFormatter.inchesToMm(2.0),
                offsetHeightMm = MeasurementFormatter.inchesToMm(6.0),
                bendAngleDeg = 30.0,
                obstacleDistMm = MeasurementFormatter.inchesToMm(10.0)
            ),
            UnitSystem.IMPERIAL
        )
        // Stagger = 2.0 * tan(15°) = 0.5359"
        val p1 = MeasurementFormatter.mmToInches(offsetResult.marks[0].positionMm)
        val p2 = MeasurementFormatter.mmToInches(offsetResult.marks[1].positionMm)
        assertEquals(0.536, p2 - p1, 0.02)

        val concentricResult = PipeCalculator.calculate(
            PipeInputs(
                conduitType = ConduitType.RMC,
                tradeSize = PipeTradeSize.THREE_QUARTER,
                mode = PipeMode.PARALLEL,
                parallelIsOffset = false,
                parallelCount = 3,
                parallelSpacingMm = MeasurementFormatter.inchesToMm(2.5),
                stubHeightMm = MeasurementFormatter.inchesToMm(18.0)
            ),
            UnitSystem.IMPERIAL
        )
        // RMC 3/4" deduct = 8", step = 2.5" -> P1 = 10", P2 = 12.5", P3 = 15"
        assertEquals(10.0, MeasurementFormatter.mmToInches(concentricResult.marks[0].positionMm), 0.02)
        assertEquals(12.5, MeasurementFormatter.mmToInches(concentricResult.marks[1].positionMm), 0.02)
        assertEquals(15.0, MeasurementFormatter.mmToInches(concentricResult.marks[2].positionMm), 0.02)
    }

    @Test
    fun conduitRmcPvcDeductAndNecThhnFill_matchTables() {
        val pvc1In = PipeCalculator.calculate(
            PipeInputs(
                conduitType = ConduitType.PVC,
                tradeSize = PipeTradeSize.ONE,
                mode = PipeMode.STUB_90,
                stubHeightMm = MeasurementFormatter.inchesToMm(16.0)
            ),
            UnitSystem.IMPERIAL
        )
        // Heavy/PVC 1" deduct = 11" -> 16 - 11 = 5"
        assertEquals(5.0, MeasurementFormatter.mmToInches(pvc1In.marks.first().positionMm), 0.02)

        val emtFill = PipeTradeSize.THREE_QUARTER.thhnFillCounts(ConduitType.EMT)
        val imcFill = PipeTradeSize.THREE_QUARTER.thhnFillCounts(ConduitType.IMC)
        assertEquals(16, emtFill["#12"])
        assertEquals(10, emtFill["#10"])
        assertEquals(17, imcFill["#12"])
    }

    @Test
    fun helpCatalog_coversAllTrayAndPipeModesWithSteps() {
        val trayModesCovered = com.example.ui.components.HelpCatalog.trayGuides.mapNotNull { it.targetTrayMode }.toSet()
        val pipeModesCovered = com.example.ui.components.HelpCatalog.pipeGuides.mapNotNull { it.targetPipeMode }.toSet()
        assertEquals(TrayMode.entries.toSet(), trayModesCovered)
        assertEquals(PipeMode.entries.toSet(), pipeModesCovered)
        assertTrue(com.example.ui.components.HelpCatalog.toolGuides.all { it.steps.isNotEmpty() })
        assertTrue(com.example.ui.components.HelpCatalog.trayGuides.all { it.steps.isNotEmpty() })
        assertTrue(com.example.ui.components.HelpCatalog.pipeGuides.all { it.steps.isNotEmpty() })
    }
}
