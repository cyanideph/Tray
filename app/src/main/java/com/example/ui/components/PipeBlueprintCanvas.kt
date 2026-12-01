package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.domain.MeasurementFormatter
import com.example.model.PipeBendResult
import com.example.model.PipeInputs
import com.example.model.PipeMode
import com.example.model.UnitSystem
import com.example.ui.theme.LocalBlueprintPalette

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
    val minRadiusMm = inputs.tradeSize.necMinRadiusIn * MeasurementFormatter.MM_PER_INCH
    val dwgTitle = "DWG // ${inputs.tradeSize.label} ${inputs.conduitType.label} • ${inputs.mode.label.uppercase()}"
    val scaleSpecText = "OD ${MeasurementFormatter.format(inputs.tradeSize.outerDiameterMm(inputs.conduitType), unitSystem)} • Min R ${MeasurementFormatter.format(minRadiusMm, unitSystem)} • ${unitSystem.shortLabel.uppercase()}"

    CadViewportCard(
        cardTestTag = "pipe_blueprint_card",
        dwgTitle = dwgTitle,
        scaleSpecText = scaleSpecText,
        legendItems = listOf(
            palette.cutStroke to "Arrow/Marks",
            palette.foldLine to "Center/Shoe",
            palette.obstacleStroke to "Obstacle"
        ),
        flatLabel = "Flat Marks",
        bentLabel = "Bent",
        flatButtonTestTag = "btn_pipe_flat_view",
        bentButtonTestTag = "btn_pipe_bent_view",
        sliderLabel = "BEND",
        sliderTestTag = "pipe_bend_slider",
        progress = bendProgress,
        onProgressChange = onBendProgressChange,
        overlayToggleLabel = "Bender Shoe",
        modifier = modifier
    ) { animatedBend, pal, textMeasurer, layers ->
        when (inputs.mode) {
            PipeMode.STUB_90 -> drawPipeStub90(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
            PipeMode.OFFSET -> drawPipeOffset(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
            PipeMode.ROLLING_OFFSET -> drawPipeRollingOffset(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
            PipeMode.SADDLE_3PT -> drawPipeSaddle3Pt(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
            PipeMode.SADDLE_4PT -> drawPipeSaddle4Pt(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
            PipeMode.KICK_90 -> drawPipeKick90(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
            PipeMode.PARALLEL -> drawPipeParallelRuns(inputs, result, unitSystem, animatedBend, pal, textMeasurer, layers)
        }
    }
}
