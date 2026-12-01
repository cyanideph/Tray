package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.domain.MeasurementFormatter
import com.example.model.TrayCutResult
import com.example.model.TrayInputs
import com.example.model.TrayMode
import com.example.model.UnitSystem
import com.example.ui.theme.LocalBlueprintPalette

@Composable
fun TrayBlueprintCard(
    inputs: TrayInputs,
    result: TrayCutResult,
    unitSystem: UnitSystem,
    foldProgress: Float,
    onFoldProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBlueprintPalette.current

    val dwgTitle = when (inputs.mode) {
        TrayMode.TURN -> "DWG // TRAY-${inputs.mode.name} • ${MeasurementFormatter.formatAngle(inputs.angleDeg)} (${inputs.cutsCount}×)"
        TrayMode.OFFSET -> "DWG // TRAY-OFFSET • ${MeasurementFormatter.format(inputs.offsetMm, unitSystem)} @ ${MeasurementFormatter.formatAngle(inputs.angleDeg)}"
        TrayMode.ROLLING_OFFSET -> "DWG // TRAY-ROLL-3D • H=${MeasurementFormatter.format(inputs.offsetMm, unitSystem)} V=${MeasurementFormatter.format(inputs.rollVerticalMm, unitSystem)}"
        TrayMode.VERTICAL_BEND -> "DWG // RISER • ${MeasurementFormatter.formatAngle(inputs.angleDeg)} (${inputs.verticalBendType.label})"
        TrayMode.VERTICAL_OFFSET -> "DWG // VERT-OFFSET • ${MeasurementFormatter.format(inputs.offsetMm, unitSystem)}"
        TrayMode.PARALLEL_RUN -> "DWG // PARALLEL ${inputs.parallelCount}× • ${MeasurementFormatter.formatAngle(inputs.angleDeg)}"
        TrayMode.TEE_CROSS -> "DWG // ${inputs.junctionType.label.uppercase()} • ${MeasurementFormatter.format(inputs.branchWidthMm, unitSystem)}"
        TrayMode.REDUCER -> "DWG // REDUCER • ${MeasurementFormatter.format(inputs.widthMm, unitSystem)} → ${MeasurementFormatter.format(inputs.narrowWidthMm, unitSystem)}"
    }

    val scaleSpecText = "W=${MeasurementFormatter.format(inputs.widthMm, unitSystem)} × H=${MeasurementFormatter.format(inputs.heightMm, unitSystem)} • ${unitSystem.shortLabel.uppercase()}"

    CadViewportCard(
        cardTestTag = "tray_blueprint_card",
        dwgTitle = dwgTitle,
        scaleSpecText = scaleSpecText,
        legendItems = listOf(
            palette.cutStroke to "Cut",
            palette.foldLine to "Fold",
            palette.keepRail to "Keep"
        ),
        flatLabel = "Flat Cut",
        bentLabel = "Bent",
        flatButtonTestTag = "btn_tray_flat_view",
        bentButtonTestTag = "btn_tray_bent_view",
        sliderLabel = "FOLD",
        sliderTestTag = "tray_fold_slider",
        progress = foldProgress,
        onProgressChange = onFoldProgressChange,
        overlayToggleLabel = if (inputs.rungPitchMm > 10.0) "Ladder Rungs" else "Splice / Rungs",
        modifier = modifier
    ) { animatedFold, pal, textMeasurer, layers ->
        when (inputs.mode) {
            TrayMode.TURN -> drawTrayTurn(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.OFFSET -> drawTrayOffset(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.ROLLING_OFFSET -> drawTrayRollingOffset(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.VERTICAL_BEND -> drawVerticalBend(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.VERTICAL_OFFSET -> drawVerticalOffset(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.PARALLEL_RUN -> drawTrayParallelRun(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.TEE_CROSS -> drawTeeCross(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
            TrayMode.REDUCER -> drawReducer(inputs, result, unitSystem, animatedFold, pal, textMeasurer, layers)
        }
    }
}
