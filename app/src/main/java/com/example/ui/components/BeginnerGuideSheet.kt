package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.PipeMode
import com.example.model.TrayMode
import com.example.model.WorkspaceTab
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBlueprintPalette

private data class BeginnerModeInfo(
    val title: String,
    val plainSummary: String,
    val howToMeasure: String,
    val rookieMistake: String
)

private data class TradeTerm(
    val term: String,
    val explanation: String
)

fun plainSummaryForTrayMode(mode: TrayMode): String = when (mode) {
    TrayMode.TURN -> "Bends a flat tray left or right by cutting a V-shaped notch out of one side rail."
    TrayMode.OFFSET -> "Steps a tray sideways to dodge a column or pipe, then returns parallel."
    TrayMode.ROLLING_OFFSET -> "Combines a sideways shift AND an up/down height change in one 3D bypass."
    TrayMode.VERTICAL_BEND -> "Climbs up or drops down vertically while keeping the tray bottom intact as a hinge."
    TrayMode.VERTICAL_OFFSET -> "Steps a tray up or down over an obstacle and continues level on the other side."
    TrayMode.PARALLEL_RUN -> "Keeps multiple trays spaced evenly side-by-side through turns or offsets."
    TrayMode.TEE_CROSS -> "Cuts a clean 90° doorway in the side rail so another tray can branch off."
    TrayMode.REDUCER -> "Tapers a wide tray down smoothly to connect into a narrower tray."
}

fun plainSummaryForPipeMode(mode: PipeMode): String = when (mode) {
    PipeMode.STUB_90 -> "Turns conduit 90° up or sideways to reach a exact finished height off the floor."
    PipeMode.OFFSET -> "Shifts a pipe run up or sideways to clear a wall edge, box, or beam."
    PipeMode.ROLLING_OFFSET -> "Moves a pipe both up/down AND sideways at the same time around a corner."
    PipeMode.SADDLE_3PT -> "Hops neatly over a small round pipe or obstacle using 3 bends (center + 2 outer)."
    PipeMode.SADDLE_4PT -> "Steps squarely over a wide duct or beam using 4 matching offset bends."
    PipeMode.KICK_90 -> "Adds a small angled kick to a 90° stub so the pipe aligns cleanly into a box."
    PipeMode.PARALLEL -> "Bends 2 to 6 pipes side-by-side so every gap stays even around corners."
}

private fun detailForTrayMode(mode: TrayMode): BeginnerModeInfo = when (mode) {
    TrayMode.TURN -> BeginnerModeInfo(
        title = "Cable Tray Horizontal Turn",
        plainSummary = "To turn a metal tray left or right, you cut a V-shaped notch out of the INSIDE rail and base, while leaving the OUTSIDE rail completely uncut as a hinge.",
        howToMeasure = "1. Mark your bend centerline across the tray.\n2. Measure the 'Cut Back (±)' distance backward AND forward on the inner rail.\n3. Cut straight down the inner rail at those two outer marks, then cut diagonally to the uncut outer hinge edge.",
        rookieMistake = "Cutting through the outer hinge rail! Always leave the outer rail whole so the tray folds cleanly and stays strong."
    )
    TrayMode.OFFSET -> BeginnerModeInfo(
        title = "Cable Tray Sideways Offset",
        plainSummary = "Uses two equal opposing V-cuts so the tray jogs sideways around an obstacle and runs straight again.",
        howToMeasure = "Mark Bend 1 on the inside rail of the turn, then measure 'Center-to-Center' along the tray to mark Bend 2 on the OPPOSITE rail.",
        rookieMistake = "Cutting both V-notches on the same rail—that makes a U-turn instead of an offset! Bend 1 and Bend 2 always go on opposite rails."
    )
    TrayMode.ROLLING_OFFSET -> BeginnerModeInfo(
        title = "3D Tray Rolling Offset",
        plainSummary = "Combines a horizontal sideways move (H) and a vertical rise/drop (V) using Pythagoras: True Offset = √(H² + V²).",
        howToMeasure = "Measure how far sideways (H) and how far up/down (V) you need to move. Use the calculated 'Center-to-Center' spacing between the two bends.",
        rookieMistake = "Using straight horizontal offset math when the tray also changes height—always combine both H and V first."
    )
    TrayMode.VERTICAL_BEND -> BeginnerModeInfo(
        title = "Vertical Rise or Drop",
        plainSummary = "Bends the tray upward (Inside Rise) or downward (Outside Drop). Here the BOTTOM FLOOR is your uncut hinge, and you cut BOTH side rails.",
        howToMeasure = "Measure Side Rail Height (H). For a Rise, cut a V-wedge out of both side rails. For a Drop, make one straight cut down both side rails—bending down opens the gap automatically.",
        rookieMistake = "Cutting through the tray bottom plate! Keep the bottom uncut so cables stay supported."
    )
    TrayMode.VERTICAL_OFFSET -> BeginnerModeInfo(
        title = "Vertical Elevation Step",
        plainSummary = "Steps a tray run up or down to clear ductwork or pipes and levels back out.",
        howToMeasure = "One bend is an Inside V-cut and the other is a straight Outside cut, spaced by the Center-to-Center readout along the side rails.",
        rookieMistake = "Forgetting splice plates on the outside-cut bend where the rail opens into a V-gap."
    )
    TrayMode.PARALLEL_RUN -> BeginnerModeInfo(
        title = "Parallel Tray Rack",
        plainSummary = "When multiple trays run side by side, each outer tray has to travel farther around a turn. Staggering each tray's mark keeps the air gap equal.",
        howToMeasure = "Mark Tray 1 normally, then shift each outer tray's bend centerline forward by the exact 'Stagger / Tray (+)' amount.",
        rookieMistake = "Cutting all trays at the same mark—the outer trays will collide or pinch the air gap."
    )
    TrayMode.TEE_CROSS -> BeginnerModeInfo(
        title = "90° Tee or 4-Way Cross",
        plainSummary = "Creates a side doorway in a main tray so a branch tray can bolt in at 90°.",
        howToMeasure = "Mark the branch tray's width on the main tray's side rail, plus optional fold-out splice tabs on each side.",
        rookieMistake = "Cutting the opening wider than the branch tray without leaving tabs or L-brackets to bolt them together."
    )
    TrayMode.REDUCER -> BeginnerModeInfo(
        title = "Tray Width Reducer",
        plainSummary = "Smoothly narrows a wide tray down to match a smaller tray width over a transition length.",
        howToMeasure = "Choose Centered, Left Flush, or Right Flush depending on which side wall stays straight, then cut the diagonal taper across the tray floor.",
        rookieMistake = "Choosing Centered when the tray needs to stay tight against a wall—use Left or Right Flush against walls."
    )
}

private fun detailForPipeMode(mode: PipeMode): BeginnerModeInfo = when (mode) {
    PipeMode.STUB_90 -> BeginnerModeInfo(
        title = "90° Stub-Up & Back-to-Back",
        plainSummary = "Bends a pipe 90° so it stands at an exact height from the floor. Because the bender shoe has a curved radius, it naturally adds extra height called 'Deduct'.",
        howToMeasure = "Subtract the Deduct from your wanted height, mark the pipe, and line that mark up with the ARROW on your hand bender. For a second 90° facing back (Back-to-Back), hook your tape on the back of the 1st 90°, subtract Gain, and line up on the STAR.",
        rookieMistake = "Putting the bender Arrow directly at 12\" without subtracting Deduct (5\" for 1/2\" EMT, 6\" for 3/4\" EMT)—your stub will come out too tall!"
    )
    PipeMode.OFFSET -> BeginnerModeInfo(
        title = "Two-Bend Pipe Offset",
        plainSummary = "Shifts conduit sideways or up/down with two equal bends facing opposite directions. Bending toward an obstacle makes the pipe 'shrink' slightly shorter.",
        howToMeasure = "1. Mark Bend 2 at (Obstacle Distance + Shrinkage).\n2. Measure backward by 'Distance Between Marks' to place Mark 1.\n3. Bend Mark 1 on the Arrow, flip the pipe 180° (half turn), then bend Mark 2 on the Arrow.",
        rookieMistake = "Creating a 'dog-leg' (crooked pipe that won't lie flat) because the pipe twisted slightly instead of rotating an exact 180° between bends."
    )
    PipeMode.ROLLING_OFFSET -> BeginnerModeInfo(
        title = "3D Rolling Offset",
        plainSummary = "Moves a pipe both vertically (Rise) and sideways (Roll) in one pair of bends using True Offset = √(Rise² + Roll²).",
        howToMeasure = "Bend a normal offset using the 'True 3D Offset' travel distance, then rotate/roll the whole bent assembly by the Roll Plane Angle so both dimensions line up.",
        rookieMistake = "Adding Rise + Roll directly instead of using the diagonal √(Rise² + Roll²)."
    )
    PipeMode.SADDLE_3PT -> BeginnerModeInfo(
        title = "3-Point Saddle",
        plainSummary = "Jumps over a single round pipe or conduit with 3 bends: one big center bend (e.g. 45°) and two half-angle outer bends (22.5°).",
        howToMeasure = "Mark Center B at (Obstacle Center + Center Shift), then measure 'Outer Spacing' equally left (A) and right (C). Bend Center B first on the Rim/Notch, flip pipe 180°, then bend A and C.",
        rookieMistake = "Putting Center Mark B on the Arrow instead of the center Rim/Notch—this shifts the hump off-center from the pipe underneath."
    )
    PipeMode.SADDLE_4PT -> BeginnerModeInfo(
        title = "4-Point Saddle",
        plainSummary = "Steps squarely over wide ducts, beams, or cable trays. It is simply two back-to-back Offsets separated by a flat top span.",
        howToMeasure = "Marks A–B climb up to clear the obstacle height, B–C spans the obstacle width + side clearance, and C–D steps back down.",
        rookieMistake = "Forgetting to keep the top B–C span wide enough for the obstacle plus bender clearance."
    )
    PipeMode.KICK_90 -> BeginnerModeInfo(
        title = "Kick 90°",
        plainSummary = "Adds a slight upward or sideways tilt ('kick') behind a 90° bend so the stub enters a panel or box cleanly.",
        howToMeasure = "Bend the 90° stub first (using Stub − Deduct + Kick Shrink), then measure from the back of the 90° to place the Kick mark on the Arrow.",
        rookieMistake = "Forgetting to add Kick Shrink to the initial 90° stub mark, leaving the stub slightly short."
    )
    PipeMode.PARALLEL -> BeginnerModeInfo(
        title = "Parallel Conduit Runs",
        plainSummary = "Keeps multiple conduits spaced evenly side-by-side through offsets (using Start Stagger) or 90° turns (Concentric Radii).",
        howToMeasure = "For Parallel Offsets, advance every next pipe's Mark 1 & Mark 2 by Stagger while keeping the distance between marks identical. For Concentric 90s, increase each outer pipe's radius and stub by one Center-to-Center pitch.",
        rookieMistake = "Changing the travel distance between marks on outer pipes—always keep travel identical and only shift the start mark!"
    )
}

private val COMMON_TERMS = listOf(
    TradeTerm("Deduct (Take-Up)", "How many inches the bender shoe automatically consumes while curving a 90°. Always subtract Deduct from your wanted stub height before marking."),
    TradeTerm("Gain", "Extra length saved because a curved 90° arc is shorter than two straight lines meeting at a sharp square corner. Subtract Gain when measuring back-to-back 90s."),
    TradeTerm("Shrinkage", "How much shorter a pipe becomes along the wall when it climbs over an offset. Add Shrinkage to your obstacle distance so bends land in front of the obstacle."),
    TradeTerm("Multiplier (Cosecant)", "Number you multiply Offset Height by to find the spacing between your two offset marks (e.g., 30° = 2.0×, 45° = 1.41×)."),
    TradeTerm("Arrow / Star / Rim", "Cast-in marks on a hand bender shoe: Arrow starts stubs & offsets; Star aligns the back of a 90° for back-to-back bends; Rim/Notch marks the center of a 3-point saddle."),
    TradeTerm("Dog-Leg", "A crooked offset where the pipe twists sideways off the wall because it wasn't rotated cleanly 180° in the same plane."),
    TradeTerm("V-Cut Back (±) & Hinge Rail", "In cable tray turns, measure Cut Back both ways from your centerline on the inside rail, and never cut the outer hinge rail.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeginnerGuideBottomSheet(
    activeTab: WorkspaceTab,
    trayMode: TrayMode,
    pipeMode: PipeMode,
    onOpenFullHelp: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val modeInfo = if (activeTab == WorkspaceTab.CABLE_TRAY) {
        detailForTrayMode(trayMode)
    } else {
        detailForPipeMode(pipeMode)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text("Beginner Field Guide", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Plain-English instructions & bender markings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenFullHelp,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_guide_to_full_help")
                ) {
                    Text("Full Manual", style = MaterialTheme.typography.labelMedium)
                }
            }

            ShadcnTabs(
                items = listOf(0, 1, 2),
                selectedItem = selectedSection,
                onSelect = { selectedSection = it },
                labelFor = {
                    when (it) {
                        0 -> "This Bend"
                        1 -> "Terms & Marks"
                        else -> "About & Privacy"
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedSection == 0) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = modeInfo.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = modeInfo.plainSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = LocalBlueprintPalette.current.foldLine,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Where to Measure & Mark",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = modeInfo.howToMeasure,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val palette = LocalBlueprintPalette.current
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = palette.warningBannerBg,
                        border = BorderStroke(1.dp, palette.warningBannerText.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = palette.warningBannerText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Common Beginner Mistake",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.warningBannerText
                                )
                            }
                            Text(
                                text = modeInfo.rookieMistake,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.warningBannerText
                            )
                        }
                    }
                } else if (selectedSection == 1) {
                    BenderMarksDiagramCard()
                    COMMON_TERMS.forEach { item ->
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
                                    text = item.term,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "100% Offline & Private",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "TrayBend runs completely offline with zero network permissions, no accounts, no ads, and no analytics or tracking. Unit preferences, dark/light theme choice, and your Field Cut List are stored locally on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Field & Code Verification",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Calculations follow standard Benfield bending geometry and NEC Annex C 40% THHN fill tables. Always verify manufacturer bender shoe deduct/gain markings, physical clearances, and local electrical codes before cutting or bending.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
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
                                    text = "Created by",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "CY",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TrayBend Version",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun BenderMarksDiagramCard() {
    val palette = LocalBlueprintPalette.current
    val textMeasurer = rememberTextMeasurer()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.canvasBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Hand Bender Shoe Marks (Quick Visual)",
                style = MaterialTheme.typography.titleSmall,
                color = palette.dimensionText
            )
            Spacer(Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                drawBlueprintGrid(palette)
                val pipeY = size.height * 0.66f
                // Horizontal conduit passing through shoe
                drawLine(
                    color = palette.metalStroke,
                    start = Offset(size.width * 0.06f, pipeY),
                    end = Offset(size.width * 0.94f, pipeY),
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Curved bender shoe silhouette
                val shoeLeft = size.width * 0.22f
                val shoeRight = size.width * 0.78f
                val shoeArc = Path().apply {
                    moveTo(shoeLeft, pipeY - 6.dp.toPx())
                    quadraticTo(size.width * 0.5f, size.height * 0.10f, shoeRight, pipeY - 6.dp.toPx())
                    close()
                }
                drawPath(shoeArc, palette.metalFill.copy(alpha = 0.85f))
                drawPath(shoeArc, palette.metalStroke, style = Stroke(2.dp.toPx()))

                // Arrow, Notch, Star positions
                val arrowX = size.width * 0.30f
                val notchX = size.width * 0.50f
                val starX = size.width * 0.70f

                fun drawMark(x: Float, label: String, sub: String, color: androidx.compose.ui.graphics.Color) {
                    drawLine(color, Offset(x, pipeY - 22.dp.toPx()), Offset(x, pipeY + 12.dp.toPx()), 2.4.dp.toPx())
                    drawCircle(color, 4.5.dp.toPx(), Offset(x, pipeY))
                    val titleRes = textMeasurer.measure(
                        label,
                        TextStyle(
                            color = color,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    )
                    drawText(
                        titleRes,
                        topLeft = Offset(x - titleRes.size.width / 2f, pipeY - 40.dp.toPx())
                    )
                    val subRes = textMeasurer.measure(
                        sub,
                        TextStyle(
                            color = palette.dimensionText,
                            fontSize = 9.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    )
                    drawText(
                        subRes,
                        topLeft = Offset(x - subRes.size.width / 2f, pipeY + 16.dp.toPx())
                    )
                }

                drawMark(arrowX, "▲ ARROW", "Stub / Offset", palette.cutStroke)
                drawMark(notchX, "▼ RIM", "3-Pt Center", palette.foldLine)
                drawMark(starX, "★ STAR", "Back-to-Back", palette.keepRail)
            }
        }
    }
}
