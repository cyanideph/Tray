package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.MeasurementFormatter
import com.example.model.ConduitType
import com.example.model.CutListItem
import com.example.model.PipeTradeSize
import com.example.model.UnitSystem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CutListBottomSheet(
    items: List<CutListItem>,
    onToggleItem: (Long) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearCompleted: () -> Unit,
    onCopiedNotice: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun buildExportText(): String {
        return buildString {
            appendLine("TrayBend — Job-Site Cut & Bend Sheet")
            appendLine("====================================")
            items.forEachIndexed { idx, item ->
                val mark = if (item.isDone) "[DONE]" else "[TODO]"
                appendLine("${idx + 1}. $mark ${item.title}")
                appendLine("   ${item.subtitle}")
                appendLine("   ${item.keyMetrics}")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Field Cut & Bend List",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${items.count { !it.isDone }} remaining • ${items.size} saved (persists offline)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (items.isNotEmpty()) {
                    Row {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(buildExportText()))
                                onCopiedNotice()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_copy_cut_list")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy cut list")
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "TrayBend Field Cut List")
                                    putExtra(Intent.EXTRA_TEXT, buildExportText())
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Cut List"))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_share_cut_list")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share cut list")
                        }
                    }
                }
            }

            if (items.any { it.isDone }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onClearCompleted) {
                        Text("Clear Done")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (items.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No saved cuts or bends yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap \"Save to Field Cut List\" on any tray or conduit calculation to queue up your run.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items, key = { it.id }) { item ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (item.isDone) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleItem(item.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "Toggle completed",
                                        tint = if (item.isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                                        color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = item.keyMetrics,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteItem(item.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete item",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BenderSettingsDialog(
    conduitType: ConduitType,
    tradeSize: PipeTradeSize,
    unitSystem: UnitSystem,
    currentDeductMm: Double?,
    currentGainMm: Double?,
    onApply: (deductMm: Double?, gainMm: Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultDeduct = tradeSize.defaultDeductMm(conduitType)
    val defaultGain = tradeSize.defaultGainMm(conduitType)

    var deductText by remember {
        mutableStateOf(
            MeasurementFormatter.formatInputValue(currentDeductMm ?: defaultDeduct, unitSystem)
        )
    }
    var gainText by remember {
        mutableStateOf(
            MeasurementFormatter.formatInputValue(currentGainMm ?: defaultGain, unitSystem)
        )
    }

    val fillCounts = tradeSize.thhnFillCounts(conduitType)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                text = "Shoe & NEC Spec (${tradeSize.label} ${conduitType.label})",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = conduitType.wallNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = deductText,
                    onValueChange = { deductText = it },
                    label = { Text("90° Bender Deduct (${unitSystem.shortLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_custom_deduct")
                )

                OutlinedTextField(
                    value = gainText,
                    onValueChange = { gainText = it },
                    label = { Text("90° Gain (${unitSystem.shortLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_custom_gain")
                )

                HorizontalDivider()

                Text(
                    text = "NEC Annex C Max THHN Conductors (40% Fill)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = fillCounts.entries.joinToString("  •  ") { "${it.key} AWG: ${it.value}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider()

                Text(
                    text = "Quick Offset Multipliers",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "10° → 5.76× (shrink 1/16\"/in) • 22.5° → 2.61× (3/16\"/in)\n" +
                        "30° → 2.00× (1/4\"/in) • 45° → 1.41× (3/8\"/in)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val dVal = deductText.toDoubleOrNull()?.let {
                        if (unitSystem == UnitSystem.METRIC) it else MeasurementFormatter.inchesToMm(it)
                    }
                    val gVal = gainText.toDoubleOrNull()?.let {
                        if (unitSystem == UnitSystem.METRIC) it else MeasurementFormatter.inchesToMm(it)
                    }
                    onApply(dVal, gVal)
                    onDismiss()
                }
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = {
                        onApply(null, null)
                        onDismiss()
                    }
                ) {
                    Text("Reset Default")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
