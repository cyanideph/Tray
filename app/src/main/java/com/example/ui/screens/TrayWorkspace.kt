package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.MeasurementFormatter
import com.example.model.BendDirection
import com.example.model.JunctionType
import com.example.model.ReducerAlignment
import com.example.model.TrayCutResult
import com.example.model.TrayInputs
import com.example.model.TrayMode
import com.example.model.UnitSystem
import com.example.model.VerticalBendType
import com.example.ui.components.AnglePresetControl
import com.example.ui.components.MeasurementInputControl
import com.example.ui.components.ReadoutSection
import com.example.ui.components.ShadcnPill
import com.example.ui.components.ShadcnTabs
import com.example.ui.components.StepByStepGuideCard

private val TRAY_WIDTH_PRESETS_MM = listOf(100.0, 150.0, 200.0, 300.0, 450.0, 600.0)
private val TRAY_HEIGHT_PRESETS_MM = listOf(35.0, 50.0, 75.0, 100.0, 150.0)
private val TRAY_ANGLE_PRESETS = listOf(15.0, 22.5, 30.0, 45.0, 60.0, 90.0)
private val TRAY_OFFSET_PRESETS_MM = listOf(100.0, 150.0, 200.0, 300.0, 450.0, 600.0)

@Composable
fun TrayModeSelector(
    selectedMode: TrayMode,
    onSelectMode: (TrayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TrayMode.entries.forEach { mode ->
            ShadcnPill(
                label = mode.label,
                selected = mode == selectedMode,
                onClick = { onSelectMode(mode) },
                modifier = Modifier.testTag("tray_mode_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
fun TrayControlsPanel(
    inputs: TrayInputs,
    result: TrayCutResult,
    unitSystem: UnitSystem,
    onUpdateInputs: ((TrayInputs) -> TrayInputs) -> Unit,
    onSaveToCutList: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ReadoutSection(
            primaryReadouts = result.primaryReadouts,
            secondaryReadouts = result.secondaryReadouts,
            warningMessage = result.warningMessage
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${inputs.mode.label} Parameters",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (inputs.mode != TrayMode.VERTICAL_BEND && inputs.mode != TrayMode.VERTICAL_OFFSET) {
                    MeasurementInputControl(
                        label = if (inputs.mode == TrayMode.REDUCER) "Main (Wide) Tray Width" else "Tray Width (W)",
                        valueMm = inputs.widthMm,
                        unitSystem = unitSystem,
                        onValueMmChange = { w -> onUpdateInputs { it.copy(widthMm = w) } },
                        presetsMm = TRAY_WIDTH_PRESETS_MM,
                        minMm = 50.0,
                        maxMm = 1200.0,
                        stepMm = 50.0,
                        testTag = "input_tray_width",
                        helperText = "Measure across the tray floor from outer rail to outer rail"
                    )
                }

                if (inputs.mode == TrayMode.VERTICAL_BEND ||
                    inputs.mode == TrayMode.VERTICAL_OFFSET ||
                    inputs.mode == TrayMode.TURN ||
                    inputs.mode == TrayMode.ROLLING_OFFSET ||
                    inputs.mode == TrayMode.TEE_CROSS
                ) {
                    MeasurementInputControl(
                        label = "Side Rail Height (H)",
                        valueMm = inputs.heightMm,
                        unitSystem = unitSystem,
                        onValueMmChange = { h -> onUpdateInputs { it.copy(heightMm = h) } },
                        presetsMm = TRAY_HEIGHT_PRESETS_MM,
                        minMm = 20.0,
                        maxMm = 300.0,
                        stepMm = 10.0,
                        testTag = "input_tray_height",
                        helperText = "How tall the vertical side wall of the tray is"
                    )
                }

                when (inputs.mode) {
                    TrayMode.TURN -> {
                        AnglePresetControl(
                            label = "Turn Angle",
                            angleDeg = inputs.angleDeg,
                            presetsDeg = TRAY_ANGLE_PRESETS,
                            onAngleChange = { a -> onUpdateInputs { it.copy(angleDeg = a) } },
                            testTag = "input_tray_angle"
                        )

                        TrayDirectionAndCutsRow(
                            direction = inputs.direction,
                            cutsCount = inputs.cutsCount,
                            onDirectionChange = { d -> onUpdateInputs { it.copy(direction = d) } },
                            onCutsChange = { c -> onUpdateInputs { it.copy(cutsCount = c) } }
                        )

                        if (inputs.cutsCount > 1) {
                            MeasurementInputControl(
                                label = "Flat Segment Between Cuts",
                                valueMm = inputs.segmentSpacingMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { s -> onUpdateInputs { it.copy(segmentSpacingMm = s) } },
                                presetsMm = listOf(50.0, 100.0, 150.0, 200.0),
                                minMm = 20.0,
                                maxMm = 600.0,
                                stepMm = 25.0,
                                testTag = "input_tray_seg_spacing"
                            )
                        }

                        // Ladder Rung Collision Check
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Ladder Tray Rung Pitch Check", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Optional: warns if your V-cut lands on a ladder cross-rung",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0.0, 150.0, 228.6, 300.0).forEach { pitch ->
                                    val label = if (pitch == 0.0) "Off" else MeasurementFormatter.format(pitch, unitSystem)
                                    ShadcnPill(
                                        label = label,
                                        selected = kotlin.math.abs(inputs.rungPitchMm - pitch) < 2.0,
                                        onClick = { onUpdateInputs { it.copy(rungPitchMm = pitch) } }
                                    )
                                }
                            }
                        }
                    }

                    TrayMode.OFFSET -> {
                        MeasurementInputControl(
                            label = "Offset Distance (O)",
                            valueMm = inputs.offsetMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { o -> onUpdateInputs { it.copy(offsetMm = o) } },
                            presetsMm = TRAY_OFFSET_PRESETS_MM,
                            minMm = 25.0,
                            maxMm = 2000.0,
                            stepMm = 25.0,
                            testTag = "input_tray_offset",
                            helperText = "How far sideways the tray needs to shift around the obstacle"
                        )
                        AnglePresetControl(
                            label = "Offset Angle",
                            angleDeg = inputs.angleDeg,
                            presetsDeg = listOf(15.0, 22.5, 30.0, 45.0, 60.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(angleDeg = a) } },
                            minDeg = 10.0,
                            maxDeg = 90.0,
                            testTag = "input_tray_offset_angle"
                        )
                        DirectionSelectorRow(
                            label = "Offset Direction",
                            direction = inputs.direction,
                            onDirectionChange = { d -> onUpdateInputs { it.copy(direction = d) } }
                        )
                    }

                    TrayMode.ROLLING_OFFSET -> {
                        MeasurementInputControl(
                            label = "Horizontal Shift (H)",
                            valueMm = inputs.offsetMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { o -> onUpdateInputs { it.copy(offsetMm = o) } },
                            presetsMm = TRAY_OFFSET_PRESETS_MM,
                            minMm = 25.0,
                            maxMm = 2000.0,
                            stepMm = 25.0,
                            testTag = "input_tray_roll_h"
                        )
                        MeasurementInputControl(
                            label = "Vertical Rise / Drop (V)",
                            valueMm = inputs.rollVerticalMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(rollVerticalMm = v) } },
                            presetsMm = listOf(100.0, 150.0, 200.0, 300.0, 450.0),
                            minMm = 25.0,
                            maxMm = 2000.0,
                            stepMm = 25.0,
                            testTag = "input_tray_roll_v"
                        )
                        AnglePresetControl(
                            label = "Bend Angle",
                            angleDeg = inputs.angleDeg,
                            presetsDeg = listOf(22.5, 30.0, 45.0, 60.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(angleDeg = a) } },
                            minDeg = 10.0,
                            maxDeg = 60.0,
                            testTag = "input_tray_roll_angle"
                        )
                    }

                    TrayMode.VERTICAL_BEND -> {
                        VerticalBendTypeRow(
                            selected = inputs.verticalBendType,
                            onSelect = { vt -> onUpdateInputs { it.copy(verticalBendType = vt) } }
                        )
                        AnglePresetControl(
                            label = "Vertical Angle",
                            angleDeg = inputs.angleDeg,
                            presetsDeg = listOf(15.0, 30.0, 45.0, 60.0, 90.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(angleDeg = a) } },
                            minDeg = 5.0,
                            maxDeg = 90.0,
                            testTag = "input_vert_angle"
                        )
                        CutsSelectorRow(
                            cutsCount = inputs.cutsCount,
                            onCutsChange = { c -> onUpdateInputs { it.copy(cutsCount = c) } }
                        )
                        if (inputs.cutsCount > 1) {
                            MeasurementInputControl(
                                label = "Flat Segment Between Cuts",
                                valueMm = inputs.segmentSpacingMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { s -> onUpdateInputs { it.copy(segmentSpacingMm = s) } },
                                presetsMm = listOf(50.0, 100.0, 150.0),
                                minMm = 20.0,
                                maxMm = 500.0,
                                stepMm = 25.0,
                                testTag = "input_vert_seg_spacing"
                            )
                        }
                    }

                    TrayMode.VERTICAL_OFFSET -> {
                        VerticalBendTypeRow(
                            selected = inputs.verticalBendType,
                            onSelect = { vt -> onUpdateInputs { it.copy(verticalBendType = vt) } },
                            upLabel = "Step Up",
                            downLabel = "Step Down"
                        )
                        MeasurementInputControl(
                            label = "Elevation Change (O)",
                            valueMm = inputs.offsetMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { o -> onUpdateInputs { it.copy(offsetMm = o) } },
                            presetsMm = TRAY_OFFSET_PRESETS_MM,
                            minMm = 25.0,
                            maxMm = 2000.0,
                            stepMm = 25.0,
                            testTag = "input_vert_offset"
                        )
                        AnglePresetControl(
                            label = "Riser Angle",
                            angleDeg = inputs.angleDeg,
                            presetsDeg = listOf(15.0, 30.0, 45.0, 60.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(angleDeg = a) } },
                            minDeg = 10.0,
                            maxDeg = 90.0,
                            testTag = "input_vert_offset_angle"
                        )
                    }

                    TrayMode.PARALLEL_RUN -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Rack Layout Type", style = MaterialTheme.typography.titleSmall)
                            ShadcnTabs(
                                items = listOf(false, true),
                                selectedItem = inputs.parallelIsOffset,
                                onSelect = { isOff -> onUpdateInputs { it.copy(parallelIsOffset = isOff) } },
                                labelFor = { isOff -> if (isOff) "Parallel Offset" else "Concentric Turn" }
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Number of Parallel Trays", style = MaterialTheme.typography.titleSmall)
                            ShadcnTabs(
                                items = listOf(2, 3, 4, 5),
                                selectedItem = inputs.parallelCount,
                                onSelect = { count -> onUpdateInputs { it.copy(parallelCount = count) } },
                                labelFor = { "${it}×" }
                            )
                        }

                        MeasurementInputControl(
                            label = "Air Gap Between Trays",
                            valueMm = inputs.parallelGapMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { g -> onUpdateInputs { it.copy(parallelGapMm = g) } },
                            presetsMm = listOf(25.0, 50.0, 75.0, 100.0, 150.0),
                            minMm = 0.0,
                            maxMm = 500.0,
                            stepMm = 25.0,
                            testTag = "input_tray_parallel_gap"
                        )

                        if (inputs.parallelIsOffset) {
                            MeasurementInputControl(
                                label = "Offset Distance (O)",
                                valueMm = inputs.offsetMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { o -> onUpdateInputs { it.copy(offsetMm = o) } },
                                presetsMm = TRAY_OFFSET_PRESETS_MM,
                                minMm = 25.0,
                                maxMm = 2000.0,
                                stepMm = 25.0,
                                testTag = "input_tray_parallel_offset"
                            )
                        }

                        AnglePresetControl(
                            label = "Rack Bend Angle",
                            angleDeg = inputs.angleDeg,
                            presetsDeg = listOf(22.5, 30.0, 45.0, 60.0, 90.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(angleDeg = a) } },
                            minDeg = 10.0,
                            maxDeg = 90.0,
                            testTag = "input_tray_parallel_angle"
                        )
                    }

                    TrayMode.TEE_CROSS -> {
                        ShadcnTabs(
                            items = JunctionType.entries,
                            selectedItem = inputs.junctionType,
                            onSelect = { type -> onUpdateInputs { it.copy(junctionType = type) } },
                            labelFor = { it.label }
                        )
                        MeasurementInputControl(
                            label = "Branch Tray Width",
                            valueMm = inputs.branchWidthMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { bw -> onUpdateInputs { it.copy(branchWidthMm = bw) } },
                            presetsMm = TRAY_WIDTH_PRESETS_MM,
                            minMm = 50.0,
                            maxMm = 900.0,
                            stepMm = 50.0,
                            testTag = "input_branch_width"
                        )
                        MeasurementInputControl(
                            label = "Splice Tab Allowance",
                            valueMm = inputs.spliceTabMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { tab -> onUpdateInputs { it.copy(spliceTabMm = tab) } },
                            presetsMm = listOf(0.0, 20.0, 25.0, 30.0),
                            minMm = 0.0,
                            maxMm = 60.0,
                            stepMm = 5.0,
                            testTag = "input_splice_tab"
                        )
                        if (inputs.junctionType == JunctionType.TEE) {
                            DirectionSelectorRow(
                                label = "Branch Side",
                                direction = inputs.direction,
                                onDirectionChange = { d -> onUpdateInputs { it.copy(direction = d) } }
                            )
                        }
                    }

                    TrayMode.REDUCER -> {
                        MeasurementInputControl(
                            label = "Narrow Target Width",
                            valueMm = inputs.narrowWidthMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { nw -> onUpdateInputs { it.copy(narrowWidthMm = nw) } },
                            presetsMm = TRAY_WIDTH_PRESETS_MM.filter { it < inputs.widthMm },
                            minMm = 25.0,
                            maxMm = (inputs.widthMm - 10.0).coerceAtLeast(25.0),
                            stepMm = 25.0,
                            testTag = "input_narrow_width"
                        )
                        MeasurementInputControl(
                            label = "Taper Transition Length",
                            valueMm = inputs.reducerLengthMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { rl -> onUpdateInputs { it.copy(reducerLengthMm = rl) } },
                            presetsMm = listOf(150.0, 200.0, 300.0, 450.0),
                            minMm = 50.0,
                            maxMm = 1000.0,
                            stepMm = 50.0,
                            testTag = "input_reducer_length"
                        )
                        ShadcnTabs(
                            items = ReducerAlignment.entries,
                            selectedItem = inputs.reducerAlignment,
                            onSelect = { align -> onUpdateInputs { it.copy(reducerAlignment = align) } },
                            labelFor = { it.label }
                        )
                    }
                }
            }
        }

        Button(
            onClick = onSaveToCutList,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("btn_save_tray_cut"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Default.BookmarkAdd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Save to Field Cut List", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun TrayStepsSection(result: TrayCutResult, mode: TrayMode) {
    StepByStepGuideCard(
        title = "${mode.label} Fabrication Sequence",
        steps = result.steps
    )
}

@Composable
private fun TrayDirectionAndCutsRow(
    direction: BendDirection,
    cutsCount: Int,
    onDirectionChange: (BendDirection) -> Unit,
    onCutsChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DirectionSelectorRow(
            label = "Turn Direction",
            direction = direction,
            onDirectionChange = onDirectionChange
        )
        CutsSelectorRow(
            cutsCount = cutsCount,
            onCutsChange = onCutsChange
        )
    }
}

@Composable
private fun DirectionSelectorRow(
    label: String,
    direction: BendDirection,
    onDirectionChange: (BendDirection) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        ShadcnTabs(
            items = BendDirection.entries,
            selectedItem = direction,
            onSelect = onDirectionChange,
            labelFor = { it.label }
        )
    }
}

@Composable
private fun CutsSelectorRow(
    cutsCount: Int,
    onCutsChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Number of Cuts (Bend Radius)", style = MaterialTheme.typography.titleSmall)
        ShadcnTabs(
            items = listOf(1, 2, 3),
            selectedItem = cutsCount,
            onSelect = onCutsChange,
            labelFor = { if (it == 1) "1 Cut (Sharp)" else "$it Cuts (Sweep)" }
        )
    }
}

@Composable
private fun VerticalBendTypeRow(
    selected: VerticalBendType,
    onSelect: (VerticalBendType) -> Unit,
    upLabel: String = "Inside (Rise)",
    downLabel: String = "Outside (Drop)"
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Vertical Direction", style = MaterialTheme.typography.titleSmall)
        ShadcnTabs(
            items = VerticalBendType.entries,
            selectedItem = selected,
            onSelect = onSelect,
            labelFor = { if (it == VerticalBendType.INSIDE_RISE) upLabel else downLabel }
        )
    }
}
