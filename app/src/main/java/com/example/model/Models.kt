package com.example.model

enum class UnitSystem(val shortLabel: String) {
    METRIC("mm"),
    IMPERIAL("in")
}

enum class WorkspaceTab(val label: String) {
    CABLE_TRAY("Cable Tray"),
    EMT_IMC_PIPE("Conduit")
}

enum class TrayMode(val label: String, val subtitle: String) {
    TURN("Turn", "Horizontal V-cut miter"),
    OFFSET("Offset", "Horizontal bypass step"),
    ROLLING_OFFSET("Rolling Offset", "3D horizontal + vertical bypass"),
    VERTICAL_BEND("Rise / Drop", "Vertical inside or outside bend"),
    VERTICAL_OFFSET("Vert. Offset", "Elevation step up or down"),
    PARALLEL_RUN("Parallel", "Nested concentric turns & offsets"),
    TEE_CROSS("Tee / Cross", "90° branch junction cutout"),
    REDUCER("Reducer", "Width transition taper")
}

enum class BendDirection(val label: String) {
    LEFT("Left"),
    RIGHT("Right")
}

enum class VerticalBendType(val label: String) {
    INSIDE_RISE("Inside (Rise / Dip)"),
    OUTSIDE_DROP("Outside (Drop / Hump)")
}

enum class JunctionType(val label: String) {
    TEE("90° Tee"),
    CROSS("4-Way Cross")
}

enum class ReducerAlignment(val label: String) {
    CENTER("Centered"),
    LEFT_FLUSH("Left Flush"),
    RIGHT_FLUSH("Right Flush")
}

data class TrayInputs(
    val mode: TrayMode = TrayMode.TURN,
    val widthMm: Double = 300.0,
    val heightMm: Double = 50.0,
    val angleDeg: Double = 45.0,
    val cutsCount: Int = 1,
    val segmentSpacingMm: Double = 100.0,
    val rungPitchMm: Double = 0.0, // 0 = disabled, e.g. 230 or 300 mm for ladder tray check
    val offsetMm: Double = 300.0,
    val rollVerticalMm: Double = 200.0,
    val direction: BendDirection = BendDirection.RIGHT,
    val verticalBendType: VerticalBendType = VerticalBendType.INSIDE_RISE,
    val branchWidthMm: Double = 200.0,
    val spliceTabMm: Double = 25.0,
    val junctionType: JunctionType = JunctionType.TEE,
    val narrowWidthMm: Double = 150.0,
    val reducerLengthMm: Double = 300.0,
    val reducerAlignment: ReducerAlignment = ReducerAlignment.CENTER,
    val parallelCount: Int = 3,
    val parallelGapMm: Double = 50.0,
    val parallelIsOffset: Boolean = false
)

data class MetricReadout(
    val label: String,
    val value: String,
    val secondaryValue: String? = null,
    val highlight: Boolean = false
)

data class CutStep(
    val stepNumber: Int,
    val title: String,
    val detail: String
)

data class TrayCutResult(
    val primaryReadouts: List<MetricReadout>,
    val secondaryReadouts: List<MetricReadout>,
    val cutHalfWidthMm: Double,
    val totalNotchMm: Double,
    val centerToCenterMm: Double,
    val diagonalCutLengthMm: Double,
    val warningMessage: String? = null,
    val steps: List<CutStep>
)

enum class ConduitType(
    val label: String,
    val shortSpec: String,
    val wallNote: String
) {
    EMT(
        label = "EMT",
        shortSpec = "Thin-Wall",
        wallNote = "Electrical Metallic Tubing — standard Benfield hand bender shoe matches trade size up to 1-1/4\"."
    ),
    IMC(
        label = "IMC",
        shortSpec = "Int. Metal",
        wallNote = "Intermediate Metal Conduit — heavier threaded steel; use IMC-rated or next-size-up shoe up to 1\"."
    ),
    RMC(
        label = "RMC",
        shortSpec = "Rigid Steel",
        wallNote = "Rigid Metal Conduit (GRC) — thickest steel wall; requires rigid/IMC-rated shoe or power/hydraulic bender."
    ),
    PVC(
        label = "PVC",
        shortSpec = "Sch 40/80",
        wallNote = "PVC Conduit — requires heat blanket/hot box and bending plugs for 1-1/4\"+; check minimum NEC radius."
    )
}

enum class PipeTradeSize(
    val label: String,
    val metricLabel: String,
    val inchesNominal: Double,
    val emtOdMm: Double,
    val heavyOdMm: Double,
    val defaultEmtDeductIn: Double,
    val defaultHeavyDeductIn: Double,
    val defaultEmtGainIn: Double,
    val defaultHeavyGainIn: Double,
    val necMinRadiusIn: Double,
    val emtBenderShoe: String,
    val heavyBenderShoe: String,
    val pvcBenderNote: String
) {
    HALF(
        label = "1/2\"",
        metricLabel = "16 mm",
        inchesNominal = 0.5,
        emtOdMm = 17.9,
        heavyOdMm = 21.3,
        defaultEmtDeductIn = 5.0,
        defaultHeavyDeductIn = 6.0,
        defaultEmtGainIn = 2.1875,   // 2-3/16"
        defaultHeavyGainIn = 2.75,   // 2-3/4"
        necMinRadiusIn = 4.0,
        emtBenderShoe = "1/2\" EMT Hand Bender",
        heavyBenderShoe = "1/2\" Rigid/IMC (or 3/4\" EMT Rated Shoe)",
        pvcBenderNote = "1/2\" Heat Blanket + Spring/Form"
    ),
    THREE_QUARTER(
        label = "3/4\"",
        metricLabel = "21 mm",
        inchesNominal = 0.75,
        emtOdMm = 23.4,
        heavyOdMm = 26.7,
        defaultEmtDeductIn = 6.0,
        defaultHeavyDeductIn = 8.0,
        defaultEmtGainIn = 2.75,     // 2-3/4"
        defaultHeavyGainIn = 3.875,  // 3-7/8"
        necMinRadiusIn = 4.5,
        emtBenderShoe = "3/4\" EMT Hand Bender",
        heavyBenderShoe = "3/4\" Rigid/IMC (or 1\" EMT Rated Shoe)",
        pvcBenderNote = "3/4\" Heat Blanket + Cooling Sponge"
    ),
    ONE(
        label = "1\"",
        metricLabel = "27 mm",
        inchesNominal = 1.0,
        emtOdMm = 29.5,
        heavyOdMm = 33.4,
        defaultEmtDeductIn = 8.0,
        defaultHeavyDeductIn = 11.0,
        defaultEmtGainIn = 3.875,    // 3-7/8"
        defaultHeavyGainIn = 5.0,    // 5"
        necMinRadiusIn = 5.75,
        emtBenderShoe = "1\" EMT Hand Bender",
        heavyBenderShoe = "1\" Rigid/IMC (or 1-1/4\" Rated Shoe)",
        pvcBenderNote = "1\" Heat Blanket + Plugs"
    ),
    ONE_QUARTER(
        label = "1-1/4\"",
        metricLabel = "35 mm",
        inchesNominal = 1.25,
        emtOdMm = 38.4,
        heavyOdMm = 42.2,
        defaultEmtDeductIn = 11.0,
        defaultHeavyDeductIn = 13.0,
        defaultEmtGainIn = 5.0,
        defaultHeavyGainIn = 6.0,
        necMinRadiusIn = 7.25,
        emtBenderShoe = "1-1/4\" EMT Hand / Mech Bender",
        heavyBenderShoe = "1-1/4\" Mechanical / Hydraulic",
        pvcBenderNote = "1-1/4\" Hot Box + Bending Plugs"
    ),
    ONE_HALF(
        label = "1-1/2\"",
        metricLabel = "41 mm",
        inchesNominal = 1.5,
        emtOdMm = 44.2,
        heavyOdMm = 48.3,
        defaultEmtDeductIn = 13.0,
        defaultHeavyDeductIn = 15.0,
        defaultEmtGainIn = 6.0,
        defaultHeavyGainIn = 7.25,
        necMinRadiusIn = 8.25,
        emtBenderShoe = "1-1/2\" Mechanical / Power",
        heavyBenderShoe = "1-1/2\" Power / Hydraulic",
        pvcBenderNote = "1-1/2\" Hot Box + Bending Plugs"
    ),
    TWO(
        label = "2\"",
        metricLabel = "53 mm",
        inchesNominal = 2.0,
        emtOdMm = 55.8,
        heavyOdMm = 60.3,
        defaultEmtDeductIn = 16.0,
        defaultHeavyDeductIn = 18.0,
        defaultEmtGainIn = 7.5,
        defaultHeavyGainIn = 8.75,
        necMinRadiusIn = 9.5,
        emtBenderShoe = "2\" Mechanical / Power",
        heavyBenderShoe = "2\" Power / Hydraulic",
        pvcBenderNote = "2\" Hot Box + Bending Plugs"
    );

    fun outerDiameterMm(type: ConduitType): Double =
        if (type == ConduitType.EMT) emtOdMm else heavyOdMm

    fun defaultDeductMm(type: ConduitType): Double =
        (if (type == ConduitType.EMT) defaultEmtDeductIn else defaultHeavyDeductIn) * 25.4

    fun defaultGainMm(type: ConduitType): Double =
        (if (type == ConduitType.EMT) defaultEmtGainIn else defaultHeavyGainIn) * 25.4

    fun recommendedShoe(type: ConduitType): String = when (type) {
        ConduitType.EMT -> emtBenderShoe
        ConduitType.IMC, ConduitType.RMC -> heavyBenderShoe
        ConduitType.PVC -> pvcBenderNote
    }

    /** NEC Annex C 40% fill max THHN copper conductors for (#12, #10, #8, #6 AWG). */
    fun thhnFillCounts(type: ConduitType): Map<String, Int> = when (this) {
        HALF -> when (type) {
            ConduitType.EMT -> mapOf("#12" to 9, "#10" to 5, "#8" to 3, "#6" to 2)
            ConduitType.IMC -> mapOf("#12" to 10, "#10" to 6, "#8" to 3, "#6" to 2)
            ConduitType.RMC -> mapOf("#12" to 9, "#10" to 6, "#8" to 3, "#6" to 2)
            ConduitType.PVC -> mapOf("#12" to 8, "#10" to 5, "#8" to 3, "#6" to 1)
        }
        THREE_QUARTER -> when (type) {
            ConduitType.EMT -> mapOf("#12" to 16, "#10" to 10, "#8" to 6, "#6" to 4)
            ConduitType.IMC -> mapOf("#12" to 17, "#10" to 11, "#8" to 6, "#6" to 4)
            ConduitType.RMC -> mapOf("#12" to 16, "#10" to 10, "#8" to 6, "#6" to 4)
            ConduitType.PVC -> mapOf("#12" to 15, "#10" to 9, "#8" to 5, "#6" to 4)
        }
        ONE -> when (type) {
            ConduitType.EMT -> mapOf("#12" to 26, "#10" to 16, "#8" to 9, "#6" to 7)
            ConduitType.IMC -> mapOf("#12" to 29, "#10" to 18, "#8" to 10, "#6" to 7)
            ConduitType.RMC -> mapOf("#12" to 26, "#10" to 17, "#8" to 9, "#6" to 7)
            ConduitType.PVC -> mapOf("#12" to 25, "#10" to 15, "#8" to 9, "#6" to 6)
        }
        ONE_QUARTER -> when (type) {
            ConduitType.EMT -> mapOf("#12" to 45, "#10" to 28, "#8" to 16, "#6" to 12)
            ConduitType.IMC -> mapOf("#12" to 49, "#10" to 31, "#8" to 18, "#6" to 13)
            ConduitType.RMC -> mapOf("#12" to 46, "#10" to 29, "#8" to 16, "#6" to 12)
            ConduitType.PVC -> mapOf("#12" to 43, "#10" to 27, "#8" to 16, "#6" to 11)
        }
        ONE_HALF -> when (type) {
            ConduitType.EMT -> mapOf("#12" to 61, "#10" to 38, "#8" to 22, "#6" to 16)
            ConduitType.IMC -> mapOf("#12" to 67, "#10" to 42, "#8" to 24, "#6" to 17)
            ConduitType.RMC -> mapOf("#12" to 62, "#10" to 39, "#8" to 22, "#6" to 16)
            ConduitType.PVC -> mapOf("#12" to 59, "#10" to 37, "#8" to 21, "#6" to 15)
        }
        TWO -> when (type) {
            ConduitType.EMT -> mapOf("#12" to 101, "#10" to 63, "#8" to 36, "#6" to 26)
            ConduitType.IMC -> mapOf("#12" to 109, "#10" to 68, "#8" to 39, "#6" to 28)
            ConduitType.RMC -> mapOf("#12" to 102, "#10" to 64, "#8" to 37, "#6" to 27)
            ConduitType.PVC -> mapOf("#12" to 99, "#10" to 62, "#8" to 36, "#6" to 26)
        }
    }
}

enum class PipeMode(val label: String, val subtitle: String) {
    STUB_90("90° Stub", "Stub-up & back-to-back 90°"),
    OFFSET("Offset", "Two-bend parallel shift"),
    ROLLING_OFFSET("Rolling Offset", "3D combined rise & roll"),
    SADDLE_3PT("3-Pt Saddle", "Clear round pipe or conduit"),
    SADDLE_4PT("4-Pt Saddle", "Clear wide duct or beam"),
    KICK_90("Kick 90°", "90° stub with alignment kick"),
    PARALLEL("Parallel Runs", "Concentric 90s & staggered offsets")
}

data class PipeInputs(
    val conduitType: ConduitType = ConduitType.EMT,
    val tradeSize: PipeTradeSize = PipeTradeSize.THREE_QUARTER,
    val mode: PipeMode = PipeMode.STUB_90,
    val stubHeightMm: Double = 304.8,        // 12"
    val backToBackEnabled: Boolean = false,
    val backToBackDistMm: Double = 609.6,    // 24"
    val offsetHeightMm: Double = 152.4,      // 6"
    val rollHorizontalMm: Double = 101.6,    // 4" (for Rolling Offset)
    val bendAngleDeg: Double = 30.0,
    val obstacleDistMm: Double = 457.2,      // 18"
    val saddleHeightMm: Double = 101.6,      // 4"
    val saddleCenterAngleDeg: Double = 45.0,
    val obstacleWidthMm: Double = 203.2,     // 8"
    val clearanceMarginMm: Double = 25.4,    // 1"
    val kickHeightMm: Double = 76.2,         // 3"
    val parallelCount: Int = 3,
    val parallelSpacingMm: Double = 50.8,    // 2" center-to-center spacing
    val parallelIsOffset: Boolean = true,
    val customDeductMm: Double? = null,
    val customGainMm: Double? = null
)

data class PipeMark(
    val label: String,
    val positionMm: Double,
    val angleDeg: Double,
    val benderPoint: String
)

data class PipeBendResult(
    val primaryReadouts: List<MetricReadout>,
    val secondaryReadouts: List<MetricReadout>,
    val marks: List<PipeMark>,
    val multiplier: Double,
    val shrinkageMm: Double,
    val deductMm: Double,
    val gainMm: Double,
    val warningMessage: String? = null,
    val steps: List<CutStep>
)

data class CutListItem(
    val id: Long,
    val tab: WorkspaceTab,
    val title: String,
    val subtitle: String,
    val keyMetrics: String,
    val isDone: Boolean = false
)
