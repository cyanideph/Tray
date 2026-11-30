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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ConduitType
import com.example.model.PipeBendResult
import com.example.model.PipeInputs
import com.example.model.PipeMode
import com.example.model.PipeTradeSize
import com.example.model.UnitSystem
import com.example.ui.components.AnglePresetControl
import com.example.ui.components.MeasurementInputControl
import com.example.ui.components.ReadoutSection
import com.example.ui.components.ShadcnPill
import com.example.ui.components.ShadcnTabs
import com.example.ui.components.StepByStepGuideCard

@Composable
fun PipeModeSelector(
    selectedMode: PipeMode,
    onSelectMode: (PipeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PipeMode.entries.forEach { mode ->
            ShadcnPill(
                label = mode.label,
                selected = mode == selectedMode,
                onClick = { onSelectMode(mode) },
                modifier = Modifier.testTag("pipe_mode_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
fun PipeControlsPanel(
    inputs: PipeInputs,
    result: PipeBendResult,
    unitSystem: UnitSystem,
    onUpdateInputs: ((PipeInputs) -> PipeInputs) -> Unit,
    onOpenBenderCalibration: () -> Unit,
    onSaveToCutList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thhnFill = inputs.tradeSize.thhnFillCounts(inputs.conduitType)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conduit Spec",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = onOpenBenderCalibration,
                        modifier = Modifier.testTag("btn_calibrate_bender")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Shoe & NEC")
                    }
                }

                // 4-way Conduit Type selector: EMT, IMC, RMC, PVC
                ShadcnTabs(
                    items = ConduitType.entries,
                    selectedItem = inputs.conduitType,
                    onSelect = { type ->
                        onUpdateInputs {
                            it.copy(
                                conduitType = type,
                                customDeductMm = null,
                                customGainMm = null
                            )
                        }
                    },
                    labelFor = { it.label },
                    testTagFor = { "conduit_type_${it.name.lowercase()}" }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PipeTradeSize.entries.forEach { size ->
                        val lbl = if (unitSystem == UnitSystem.IMPERIAL) size.label else "${size.label} (${size.metricLabel})"
                        ShadcnPill(
                            label = lbl,
                            selected = inputs.tradeSize == size,
                            onClick = {
                                onUpdateInputs {
                                    it.copy(
                                        tradeSize = size,
                                        customDeductMm = null,
                                        customGainMm = null
                                    )
                                }
                            },
                            modifier = Modifier.testTag("trade_size_${size.name.lowercase()}")
                        )
                    }
                }

                // Quick NEC 40% THHN Fill strip
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Max Wires (NEC 40% THHN)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = thhnFill.entries.joinToString(" • ") { "${it.key}: ${it.value}" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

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
                    text = "${inputs.mode.label} Dimensions",
                    style = MaterialTheme.typography.titleMedium
                )

                when (inputs.mode) {
                    PipeMode.STUB_90 -> {
                        MeasurementInputControl(
                            label = "Finished Stub Height",
                            valueMm = inputs.stubHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(stubHeightMm = v) } },
                            presetsMm = listOf(152.4, 228.6, 304.8, 457.2, 609.6, 914.4),
                            minMm = 50.0,
                            maxMm = 2500.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_stub_height",
                            helperText = "Total height you want from the floor to the end of the 90°"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Back-to-Back 90°", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Calculate Star mark for opposite 90°",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = inputs.backToBackEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateInputs { it.copy(backToBackEnabled = enabled) }
                                },
                                modifier = Modifier.testTag("switch_back_to_back")
                            )
                        }

                        if (inputs.backToBackEnabled) {
                            MeasurementInputControl(
                                label = "Outside-to-Outside Distance",
                                valueMm = inputs.backToBackDistMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { v -> onUpdateInputs { it.copy(backToBackDistMm = v) } },
                                presetsMm = listOf(304.8, 457.2, 609.6, 914.4, 1219.2),
                                minMm = 100.0,
                                maxMm = 3000.0,
                                stepMm = 25.4,
                                testTag = "input_pipe_b2b_dist"
                            )
                        }
                    }

                    PipeMode.OFFSET -> {
                        MeasurementInputControl(
                            label = "Offset Height",
                            valueMm = inputs.offsetHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(offsetHeightMm = v) } },
                            presetsMm = listOf(50.8, 76.2, 101.6, 152.4, 203.2, 254.0),
                            minMm = 12.7,
                            maxMm = 1200.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_offset_height",
                            helperText = "How high or far sideways the pipe needs to step"
                        )
                        AnglePresetControl(
                            label = "Bend Angle",
                            angleDeg = inputs.bendAngleDeg,
                            presetsDeg = listOf(10.0, 22.5, 30.0, 45.0, 60.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(bendAngleDeg = a) } },
                            minDeg = 5.0,
                            maxDeg = 60.0,
                            testTag = "input_pipe_offset_angle",
                            helperText = "30° is easiest to bend & pull wire through"
                        )
                        MeasurementInputControl(
                            label = "Distance to Obstacle Face",
                            valueMm = inputs.obstacleDistMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(obstacleDistMm = v) } },
                            presetsMm = listOf(304.8, 457.2, 609.6, 914.4),
                            minMm = 100.0,
                            maxMm = 2800.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_obstacle_dist",
                            helperText = "Tape distance from your pipe end to the edge of the obstacle"
                        )
                    }

                    PipeMode.ROLLING_OFFSET -> {
                        MeasurementInputControl(
                            label = "Vertical Rise (V)",
                            valueMm = inputs.offsetHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(offsetHeightMm = v) } },
                            presetsMm = listOf(50.8, 76.2, 101.6, 152.4, 203.2),
                            minMm = 12.7,
                            maxMm = 1200.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_roll_v"
                        )
                        MeasurementInputControl(
                            label = "Horizontal Roll (H)",
                            valueMm = inputs.rollHorizontalMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { h -> onUpdateInputs { it.copy(rollHorizontalMm = h) } },
                            presetsMm = listOf(50.8, 76.2, 101.6, 152.4, 203.2),
                            minMm = 12.7,
                            maxMm = 1200.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_roll_h"
                        )
                        AnglePresetControl(
                            label = "Bend Angle",
                            angleDeg = inputs.bendAngleDeg,
                            presetsDeg = listOf(22.5, 30.0, 45.0, 60.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(bendAngleDeg = a) } },
                            minDeg = 10.0,
                            maxDeg = 60.0,
                            testTag = "input_pipe_roll_angle"
                        )
                        MeasurementInputControl(
                            label = "Distance to Obstacle Face",
                            valueMm = inputs.obstacleDistMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(obstacleDistMm = v) } },
                            presetsMm = listOf(304.8, 457.2, 609.6, 914.4),
                            minMm = 100.0,
                            maxMm = 2800.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_roll_dist"
                        )
                    }

                    PipeMode.SADDLE_3PT -> {
                        MeasurementInputControl(
                            label = "Saddle Height (Pipe OD + Clearance)",
                            valueMm = inputs.saddleHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(saddleHeightMm = v) } },
                            presetsMm = listOf(50.8, 76.2, 101.6, 127.0, 152.4),
                            minMm = 20.0,
                            maxMm = 600.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_saddle3_height"
                        )
                        AnglePresetControl(
                            label = "Center Bend Angle (Outer = ½)",
                            angleDeg = inputs.saddleCenterAngleDeg,
                            presetsDeg = listOf(22.5, 30.0, 45.0, 60.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(saddleCenterAngleDeg = a) } },
                            minDeg = 20.0,
                            maxDeg = 60.0,
                            testTag = "input_pipe_saddle3_angle"
                        )
                        MeasurementInputControl(
                            label = "Distance to Obstacle Center",
                            valueMm = inputs.obstacleDistMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(obstacleDistMm = v) } },
                            presetsMm = listOf(304.8, 457.2, 609.6, 914.4),
                            minMm = 100.0,
                            maxMm = 2800.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_saddle3_dist"
                        )
                    }

                    PipeMode.SADDLE_4PT -> {
                        MeasurementInputControl(
                            label = "Obstacle Height (Clearance)",
                            valueMm = inputs.saddleHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(saddleHeightMm = v) } },
                            presetsMm = listOf(76.2, 101.6, 152.4, 203.2),
                            minMm = 20.0,
                            maxMm = 800.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_saddle4_height"
                        )
                        MeasurementInputControl(
                            label = "Obstacle Width",
                            valueMm = inputs.obstacleWidthMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(obstacleWidthMm = v) } },
                            presetsMm = listOf(101.6, 152.4, 203.2, 304.8, 457.2),
                            minMm = 25.0,
                            maxMm = 1500.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_saddle4_width"
                        )
                        MeasurementInputControl(
                            label = "Side Clearance Margin",
                            valueMm = inputs.clearanceMarginMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(clearanceMarginMm = v) } },
                            presetsMm = listOf(0.0, 25.4, 50.8),
                            minMm = 0.0,
                            maxMm = 150.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_saddle4_margin"
                        )
                        AnglePresetControl(
                            label = "Offset Bend Angle",
                            angleDeg = inputs.bendAngleDeg,
                            presetsDeg = listOf(22.5, 30.0, 45.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(bendAngleDeg = a) } },
                            minDeg = 15.0,
                            maxDeg = 45.0,
                            testTag = "input_pipe_saddle4_angle"
                        )
                        MeasurementInputControl(
                            label = "Distance to Obstacle Start",
                            valueMm = inputs.obstacleDistMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(obstacleDistMm = v) } },
                            presetsMm = listOf(304.8, 457.2, 609.6, 914.4),
                            minMm = 100.0,
                            maxMm = 2800.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_saddle4_dist"
                        )
                    }

                    PipeMode.KICK_90 -> {
                        MeasurementInputControl(
                            label = "90° Stub Height",
                            valueMm = inputs.stubHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(stubHeightMm = v) } },
                            presetsMm = listOf(203.2, 304.8, 457.2, 609.6),
                            minMm = 50.0,
                            maxMm = 2500.0,
                            stepMm = 25.4,
                            testTag = "input_pipe_kick_stub"
                        )
                        MeasurementInputControl(
                            label = "Kick Rise Height",
                            valueMm = inputs.kickHeightMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { v -> onUpdateInputs { it.copy(kickHeightMm = v) } },
                            presetsMm = listOf(25.4, 50.8, 76.2, 101.6, 152.4),
                            minMm = 12.7,
                            maxMm = 600.0,
                            stepMm = 12.7,
                            testTag = "input_pipe_kick_height"
                        )
                        AnglePresetControl(
                            label = "Kick Angle",
                            angleDeg = inputs.bendAngleDeg,
                            presetsDeg = listOf(10.0, 15.0, 22.5, 30.0, 45.0),
                            onAngleChange = { a -> onUpdateInputs { it.copy(bendAngleDeg = a) } },
                            minDeg = 5.0,
                            maxDeg = 45.0,
                            testTag = "input_pipe_kick_angle"
                        )
                    }

                    PipeMode.PARALLEL -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Parallel Run Type", style = MaterialTheme.typography.titleSmall)
                            ShadcnTabs(
                                items = listOf(true, false),
                                selectedItem = inputs.parallelIsOffset,
                                onSelect = { isOff -> onUpdateInputs { it.copy(parallelIsOffset = isOff) } },
                                labelFor = { isOff -> if (isOff) "Parallel Offset" else "Concentric 90°" }
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Number of Conduits", style = MaterialTheme.typography.titleSmall)
                            ShadcnTabs(
                                items = listOf(2, 3, 4, 5, 6),
                                selectedItem = inputs.parallelCount,
                                onSelect = { count -> onUpdateInputs { it.copy(parallelCount = count) } },
                                labelFor = { "${it}×" }
                            )
                        }

                        MeasurementInputControl(
                            label = "Center-to-Center Conduit Spacing",
                            valueMm = inputs.parallelSpacingMm,
                            unitSystem = unitSystem,
                            onValueMmChange = { s -> onUpdateInputs { it.copy(parallelSpacingMm = s) } },
                            presetsMm = listOf(38.1, 50.8, 63.5, 76.2, 101.6),
                            minMm = 25.0,
                            maxMm = 400.0,
                            stepMm = 6.35,
                            testTag = "input_pipe_parallel_spacing"
                        )

                        if (inputs.parallelIsOffset) {
                            MeasurementInputControl(
                                label = "Offset Height",
                                valueMm = inputs.offsetHeightMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { o -> onUpdateInputs { it.copy(offsetHeightMm = o) } },
                                presetsMm = listOf(50.8, 101.6, 152.4, 203.2),
                                minMm = 12.7,
                                maxMm = 1200.0,
                                stepMm = 12.7,
                                testTag = "input_pipe_parallel_offset"
                            )
                            AnglePresetControl(
                                label = "Offset Angle",
                                angleDeg = inputs.bendAngleDeg,
                                presetsDeg = listOf(10.0, 22.5, 30.0, 45.0),
                                onAngleChange = { a -> onUpdateInputs { it.copy(bendAngleDeg = a) } },
                                minDeg = 10.0,
                                maxDeg = 60.0,
                                testTag = "input_pipe_parallel_angle"
                            )
                        } else {
                            MeasurementInputControl(
                                label = "Inner Pipe Stub Height",
                                valueMm = inputs.stubHeightMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { s -> onUpdateInputs { it.copy(stubHeightMm = s) } },
                                presetsMm = listOf(152.4, 304.8, 457.2, 609.6),
                                minMm = 100.0,
                                maxMm = 2000.0,
                                stepMm = 25.4,
                                testTag = "input_pipe_parallel_stub"
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onSaveToCutList,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("btn_save_pipe_bend"),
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
fun PipeStepsSection(result: PipeBendResult, inputs: PipeInputs) {
    StepByStepGuideCard(
        title = "${inputs.tradeSize.label} ${inputs.conduitType.label} Bending Sequence",
        steps = result.steps
    )
}
