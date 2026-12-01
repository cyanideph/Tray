package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.ConduitType
import com.example.model.PipeTradeSize
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MultipliersReferenceCard() {
    ReferenceCardFrame(
        title = "Offset Multipliers & Shrinkage Table",
        subtitle = "Travel = Offset × Multiplier  |  Shrink = Offset × Shrink/in"
    ) {
        TableHeaderRow(listOf("Angle" to 0.20f, "Mult" to 0.20f, "Shrink/in" to 0.25f, "Field Use" to 0.35f))
        HelpCatalog.multipliers.forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            TableDataRow(
                listOf(
                    row.angle to 0.20f,
                    row.multiplier to 0.20f,
                    row.shrinkPerInch to 0.25f,
                    row.commonUse to 0.35f
                ),
                highlightFirst = true
            )
        }
    }
}

@Composable
fun ShoeSpecsReferenceCard() {
    ReferenceCardFrame(
        title = "Bender Shoe Deduct, Gain & NEC Min Radius",
        subtitle = "Standard Benfield geometry (override anytime with Calibrate Shoe)"
    ) {
        TableHeaderRow(
            listOf("Size" to 0.24f, "EMT Ded." to 0.18f, "Gain" to 0.18f, "Heavy/Mech" to 0.24f, "Min R" to 0.16f)
        )
        HelpCatalog.shoeSpecs.forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            TableDataRow(
                listOf(
                    row.size to 0.24f,
                    row.emtDeduct to 0.18f,
                    row.emtGain to 0.18f,
                    row.heavyDeduct to 0.24f,
                    row.necMinRadius to 0.16f
                ),
                highlightFirst = true
            )
        }
    }
}

@Composable
fun NecFillReferenceCard(
    selectedType: ConduitType,
    onSelectType: (ConduitType) -> Unit
) {
    ReferenceCardFrame(
        title = "NEC Annex C — 40% THHN Copper Fill",
        subtitle = "Max #12, #10, #8, #6 AWG stranded THHN conductors"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ConduitType.entries.forEach { type ->
                ShadcnPill(
                    label = type.label,
                    selected = type == selectedType,
                    onClick = { onSelectType(type) },
                    modifier = Modifier.testTag("help_fill_type_${type.name.lowercase()}")
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        TableHeaderRow(listOf("Trade" to 0.28f, "#12" to 0.18f, "#10" to 0.18f, "#8" to 0.18f, "#6" to 0.18f))
        PipeTradeSize.entries.forEach { size ->
            val counts = size.thhnFillCounts(selectedType)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            TableDataRow(
                listOf(
                    size.label to 0.28f,
                    "${counts["#12"] ?: 0}" to 0.18f,
                    "${counts["#10"] ?: 0}" to 0.18f,
                    "${counts["#8"] ?: 0}" to 0.18f,
                    "${counts["#6"] ?: 0}" to 0.18f
                ),
                highlightFirst = true
            )
        }
    }
}

@Composable
fun ConduitTypesCard() {
    ReferenceCardFrame(
        title = "Conduit Material Guide",
        subtitle = "EMT, IMC, RMC & PVC bending practices"
    ) {
        HelpCatalog.conduitTypesSummary.forEach { (title, detail) ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun GlossaryCard() {
    ReferenceCardFrame(
        title = "Trade Glossary",
        subtitle = "Key layout, miter & bender terminology"
    ) {
        HelpCatalog.glossaryTerms.forEach { (term, definition) ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = term,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = definition,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun AboutAndPrivacyCard() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Offline Privacy & Field Verification",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "TrayBend works 100% offline with zero network permissions, no accounts, no ads, and no tracking. Preferences and your Field Cut List stay strictly on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Always confirm manufacturer bender shoe deduct/gain markings, physical tray/wall clearances, and local electrical codes before cutting or bending.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Created by CY",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ReferenceCardFrame(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
private fun TableHeaderRow(columns: List<Pair<String, Float>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        columns.forEach { (label, weight) ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(weight),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TableDataRow(
    columns: List<Pair<String, Float>>,
    highlightFirst: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEachIndexed { idx, (value, weight) ->
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (highlightFirst && idx == 0) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (highlightFirst && idx == 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(weight)
            )
        }
    }
}
