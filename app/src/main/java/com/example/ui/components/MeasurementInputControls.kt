package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MeasurementFormatter
import com.example.model.CutStep
import com.example.model.MetricReadout
import com.example.model.UnitSystem
import com.example.ui.theme.LocalBlueprintPalette

@Composable
fun MeasurementInputControl(
    label: String,
    valueMm: Double,
    unitSystem: UnitSystem,
    onValueMmChange: (Double) -> Unit,
    presetsMm: List<Double>,
    minMm: Double = 10.0,
    maxMm: Double = 3000.0,
    stepMm: Double = 25.0,
    testTag: String,
    helperText: String? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var text by remember(valueMm, unitSystem) {
        mutableStateOf(MeasurementFormatter.formatInputValue(valueMm, unitSystem))
    }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(valueMm, unitSystem) {
        if (!isFocused) {
            text = MeasurementFormatter.formatInputValue(valueMm, unitSystem)
        }
    }

    val effectiveStepMm = if (unitSystem == UnitSystem.METRIC) stepMm else {
        // roughly 0.5" or 1" increments when in imperial
        val inStep = if (stepMm <= 15.0) 0.25 else if (stepMm <= 30.0) 1.0 else 2.0
        MeasurementFormatter.inchesToMm(inStep)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = MeasurementFormatter.formatDual(valueMm, unitSystem).second,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = {
                        onValueMmChange((valueMm - effectiveStepMm).coerceIn(minMm, maxMm))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTag}_minus")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease $label"
                    )
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    text = raw
                    val parsed = raw.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        val mm = if (unitSystem == UnitSystem.METRIC) parsed else MeasurementFormatter.inchesToMm(parsed)
                        onValueMmChange(mm.coerceIn(minMm, maxMm))
                    }
                },
                singleLine = true,
                suffix = {
                    Text(
                        text = unitSystem.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                textStyle = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        if (!focusState.isFocused) {
                            text = MeasurementFormatter.formatInputValue(valueMm, unitSystem)
                        }
                    }
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = {
                        onValueMmChange((valueMm + effectiveStepMm).coerceIn(minMm, maxMm))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTag}_plus")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase $label"
                    )
                }
            }
        }

        if (presetsMm.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetsMm.forEach { preset ->
                    val selected = kotlin.math.abs(valueMm - preset) < 1.5
                    ShadcnPill(
                        label = MeasurementFormatter.format(preset, unitSystem),
                        selected = selected,
                        onClick = { onValueMmChange(preset) }
                    )
                }
            }
        }
    }
}

@Composable
fun AnglePresetControl(
    label: String,
    angleDeg: Double,
    presetsDeg: List<Double>,
    onAngleChange: (Double) -> Unit,
    minDeg: Double = 5.0,
    maxDeg: Double = 135.0,
    testTag: String,
    helperText: String? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    fun formatAngleText(deg: Double): String =
        if (kotlin.math.abs(deg - deg.toInt()) < 0.05) deg.toInt().toString()
        else String.format(java.util.Locale.US, "%.1f", deg)

    var text by remember(angleDeg) { mutableStateOf(formatAngleText(angleDeg)) }

    LaunchedEffect(angleDeg) {
        if (!isFocused) {
            text = formatAngleText(angleDeg)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = MeasurementFormatter.formatAngle(angleDeg),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    text = raw
                    raw.toDoubleOrNull()?.let { deg ->
                        onAngleChange(deg.coerceIn(minDeg, maxDeg))
                    }
                },
                singleLine = true,
                suffix = { Text("°", style = MaterialTheme.typography.labelMedium) },
                textStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .width(104.dp)
                    .testTag(testTag)
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        if (!focusState.isFocused) {
                            text = formatAngleText(angleDeg)
                        }
                    }
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetsDeg.forEach { preset ->
                    val selected = kotlin.math.abs(angleDeg - preset) < 0.1
                    ShadcnPill(
                        label = MeasurementFormatter.formatAngle(preset),
                        selected = selected,
                        onClick = { onAngleChange(preset) }
                    )
                }
            }
        }
    }
}

@Composable
fun ReadoutSection(
    primaryReadouts: List<MetricReadout>,
    secondaryReadouts: List<MetricReadout>,
    warningMessage: String?,
    modifier: Modifier = Modifier
) {
    val palette = LocalBlueprintPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (warningMessage != null) {
            Surface(
                color = palette.warningBannerBg,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, palette.warningBannerText.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Fabrication warning",
                        tint = palette.warningBannerText
                    )
                    Text(
                        text = warningMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warningBannerText
                    )
                }
            }
        }

        // Primary Highlighted KPI Cards (shadcn/ui card surface + hairline border + subtle blueprint dot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            primaryReadouts.forEachIndexed { idx, readout ->
                val isFirst = idx == 0
                val dotColor = if (isFirst) palette.cutStroke else palette.foldLine
                Card(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = dotColor,
                                modifier = Modifier.size(7.dp)
                            ) {}
                            Text(
                                text = readout.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = readout.value,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (readout.secondaryValue != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = readout.secondaryValue,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Secondary Spec Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            secondaryReadouts.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { item ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.secondaryValue != null) {
                                    Text(
                                        text = item.secondaryValue,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun StepByStepGuideCard(
    title: String,
    steps: List<CutStep>,
    modifier: Modifier = Modifier
) {
    val completedSteps = remember(title) { mutableStateMapOf<Int, Boolean>() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Tap to check",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            steps.forEachIndexed { index, step ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                }
                val done = completedSteps[step.stepNumber] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { completedSteps[step.stepNumber] = !done }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Step ${step.stepNumber} completed",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = step.stepNumber.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
