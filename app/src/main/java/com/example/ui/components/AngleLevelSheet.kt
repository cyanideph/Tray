package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBlueprintPalette
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class LevelMode(val label: String, val hint: String) {
    EDGE_PIPE("Pipe / Tray Edge", "Rest long edge of phone along the conduit or tray rail"),
    FLAT_SURFACE("Flat Bubble", "Lay phone flat on its back on top of tray, box, or strut")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngleLevelBottomSheet(
    initialTargetDeg: Double = 45.0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val palette = LocalBlueprintPalette.current

    var levelMode by remember { mutableStateOf(LevelMode.EDGE_PIPE) }
    var rawEdgeDeg by remember { mutableFloatStateOf(0f) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }
    var zeroOffsetDeg by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var targetAngleDeg by remember { mutableFloatStateOf(initialTargetDeg.toFloat()) }
    var soundEnabled by remember { mutableStateOf(true) }
    var wasLocked by remember { mutableStateOf(false) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                private var smoothX = 0f
                private var smoothY = 9.8f
                private var smoothZ = 0f
                private var initialized = false

                override fun onSensorChanged(event: SensorEvent) {
                    val alpha = 0.2f
                    if (!initialized) {
                        smoothX = event.values[0]
                        smoothY = event.values[1]
                        smoothZ = event.values[2]
                        initialized = true
                    } else {
                        smoothX = smoothX * (1f - alpha) + event.values[0] * alpha
                        smoothY = smoothY * (1f - alpha) + event.values[1] * alpha
                        smoothZ = smoothZ * (1f - alpha) + event.values[2] * alpha
                    }

                    // Edge angle in screen plane: 0° when horizontal/vertical depending on tare,
                    // default 0° when phone is upright portrait, 90° when on side edge.
                    val edgeRad = atan2(smoothX.toDouble(), smoothY.toDouble())
                    rawEdgeDeg = Math.toDegrees(edgeRad).toFloat()

                    // Flat surface pitch & roll when phone lies on its back (Z ~ 9.8)
                    val pRad = atan2(smoothY.toDouble(), hypot(smoothX.toDouble(), smoothZ.toDouble()))
                    val rRad = atan2(-smoothX.toDouble(), hypot(smoothY.toDouble(), smoothZ.toDouble()))
                    pitchDeg = Math.toDegrees(pRad).toFloat()
                    rollDeg = Math.toDegrees(rRad).toFloat()
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val measuredAngle = if (levelMode == LevelMode.EDGE_PIPE) {
        // Shortest wrapped difference from zeroOffsetDeg, magnitude 0..180
        var diff = (rawEdgeDeg - zeroOffsetDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        abs(diff)
    } else {
        hypot(pitchDeg, rollDeg)
    }

    val effectiveTarget = if (levelMode == LevelMode.FLAT_SURFACE) 0f else targetAngleDeg
    val signedDelta = effectiveTarget - measuredAngle
    val deltaAbs = abs(signedDelta)
    val isLocked = hasSensor && deltaAbs <= 0.7f

    LaunchedEffect(isLocked) {
        if (isLocked && !wasLocked) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (soundEnabled) {
                runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 140) }
            }
        }
        wasLocked = isLocked
    }

    val coachingText = when {
        !hasSensor -> "Tilt sensor unavailable on this device"
        isLocked -> if (levelMode == LevelMode.FLAT_SURFACE) "LEVEL ✓ Surface is flat" else "ON TARGET ✓ Hold bend here"
        levelMode == LevelMode.FLAT_SURFACE -> "Tilt ${String.format(Locale.US, "%.1f°", deltaAbs)} to level flat"
        signedDelta > 0f -> "Bend ${String.format(Locale.US, "%.1f°", signedDelta)} more to hit ${String.format(Locale.US, "%.1f°", effectiveTarget)}"
        else -> "Over by ${String.format(Locale.US, "%.1f°", -signedDelta)} — ease back slightly"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Phone Level & Angle Guide", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = levelMode.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { soundEnabled = !soundEnabled },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (soundEnabled) "Mute target lock beep" else "Enable target lock beep",
                        tint = if (soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ShadcnTabs(
                items = LevelMode.entries,
                selectedItem = levelMode,
                onSelect = { levelMode = it },
                labelFor = { it.label }
            )

            // Live Protractor / Bubble Level Canvas
            Surface(
                shape = MaterialTheme.shapes.large,
                color = palette.canvasBackground,
                border = BorderStroke(
                    1.8.dp,
                    if (isLocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .testTag("angle_level_gauge")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawBlueprintGrid(palette)
                        if (levelMode == LevelMode.EDGE_PIPE) {
                            val cx = size.width / 2f
                            val cy = size.height * 0.80f
                            val radius = size.height * 0.56f

                            // Protractor arc
                            drawArc(
                                color = palette.gridMajor,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(cx - radius, cy - radius),
                                size = Size(radius * 2f, radius * 2f),
                                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Tick marks every 15 degrees
                            for (deg in 0..180 step 15) {
                                val r = Math.toRadians((180 + deg).toDouble()).toFloat()
                                val inner = if (deg % 45 == 0) 0.88f else 0.94f
                                drawLine(
                                    color = palette.gridMajor,
                                    start = Offset(cx + cos(r) * radius * inner, cy + sin(r) * radius * inner),
                                    end = Offset(cx + cos(r) * radius, cy + sin(r) * radius),
                                    strokeWidth = if (deg % 45 == 0) 2.dp.toPx() else 1.dp.toPx()
                                )
                            }

                            // Target angle line
                            val targetRad = Math.toRadians((180.0 + effectiveTarget).coerceIn(180.0, 360.0)).toFloat()
                            val targetEnd = Offset(cx + cos(targetRad) * radius, cy + sin(targetRad) * radius)
                            drawLine(palette.foldLine, Offset(cx, cy), targetEnd, strokeWidth = 2.2.dp.toPx())
                            drawCircle(palette.foldLine, radius = 5.5.dp.toPx(), center = targetEnd)

                            // Live measured needle
                            val liveRad = Math.toRadians((180.0 + measuredAngle.coerceIn(0f, 180f)).toDouble()).toFloat()
                            val liveEnd = Offset(cx + cos(liveRad) * (radius * 0.92f), cy + sin(liveRad) * (radius * 0.92f))
                            val needleColor = if (isLocked) palette.keepRail else palette.cutStroke
                            drawLine(needleColor, Offset(cx, cy), liveEnd, strokeWidth = 4.2.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(needleColor, radius = 6.5.dp.toPx(), center = Offset(cx, cy))
                        } else {
                            // 2D Spirit Bubble Bullseye + Crosshairs
                            val cx = size.width / 2f
                            val cy = size.height * 0.54f
                            val ringR = size.height * 0.34f
                            drawCircle(palette.gridMajor, radius = ringR, center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                            drawCircle(palette.foldLine.copy(alpha = 0.65f), radius = ringR * 0.32f, center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
                            drawLine(palette.gridMajor, Offset(cx - ringR, cy), Offset(cx + ringR, cy), 1.2.dp.toPx())
                            drawLine(palette.gridMajor, Offset(cx, cy - ringR), Offset(cx, cy + ringR), 1.2.dp.toPx())

                            val maxTilt = 20f
                            val normX = (rollDeg / maxTilt).coerceIn(-1f, 1f)
                            val normY = (-pitchDeg / maxTilt).coerceIn(-1f, 1f)
                            val bubblePos = Offset(cx + normX * (ringR * 0.8f), cy + normY * (ringR * 0.8f))
                            val bubbleColor = if (isLocked) palette.keepRail else palette.cutStroke
                            drawCircle(bubbleColor.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = bubblePos)
                            drawCircle(bubbleColor, radius = 11.dp.toPx(), center = bubblePos, style = Stroke(2.4.dp.toPx()))
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Text(
                            text = if (levelMode == LevelMode.EDGE_PIPE) {
                                String.format(Locale.US, "%.1f°", measuredAngle)
                            } else {
                                "P ${String.format(Locale.US, "%.1f°", pitchDeg)} • R ${String.format(Locale.US, "%.1f°", rollDeg)}"
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isLocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = coachingText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLocked) MaterialTheme.colorScheme.tertiary else palette.dimensionText
                        )
                    }

                    if (isLocked) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "LOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }

            if (levelMode == LevelMode.EDGE_PIPE) {
                Text("Target Angle", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0f, 10f, 22.5f, 30f, 45f, 60f, 90f).forEach { deg ->
                        val lbl = when (deg) {
                            0f -> "0° Level"
                            22.5f -> "22.5°"
                            else -> "${deg.toInt()}°"
                        }
                        ShadcnPill(
                            label = lbl,
                            selected = abs(targetAngleDeg - deg) < 0.2f,
                            onClick = { targetAngleDeg = deg }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { zeroOffsetDeg = rawEdgeDeg },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_zero_level")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Zero Here (Tare)")
                    }
                    Button(
                        onClick = { zeroOffsetDeg = 0f },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text("Reset to True Plumb")
                    }
                }
            }

            // Beginner Instructions Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "How to use your phone while bending",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "1. Hold the flat side edge of your phone along the unbent pipe or tray.\n" +
                            "2. Tap 'Zero Here (Tare)' to match any floor or strut slope.\n" +
                            "3. Bend until the screen turns green and beeps at your target angle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tip: If a thick camera bump tilts your phone, place a small block or use the opposite side edge.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
