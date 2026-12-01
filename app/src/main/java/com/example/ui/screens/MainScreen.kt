package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PipeMode
import com.example.model.TrayMode
import com.example.model.WorkspaceTab
import com.example.ui.TrayBendUiState
import com.example.ui.TrayBendViewModel
import com.example.ui.components.AngleLevelBottomSheet
import com.example.ui.components.BeginnerGuideBottomSheet
import com.example.ui.components.BenderSettingsDialog
import com.example.ui.components.CutListBottomSheet
import com.example.ui.components.PipeBlueprintCard
import com.example.ui.components.ShadcnTabs
import com.example.ui.components.TrayBlueprintCard
import com.example.ui.components.plainSummaryForPipeMode
import com.example.ui.components.plainSummaryForTrayMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: TrayBendUiState,
    viewModel: TrayBendViewModel,
    modifier: Modifier = Modifier
) {
    if (state.showHelpPage) {
        HelpScreen(
            onOpenTrayMode = viewModel::openTrayModeFromHelp,
            onOpenPipeMode = viewModel::openPipeModeFromHelp,
            onBack = { viewModel.setShowHelpPage(false) },
            modifier = modifier
        )
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val onSaveCurrent: () -> Unit = {
        val title = viewModel.saveCurrentToCutList()
        scope.launch {
            snackbarHostState.showSnackbar("Saved: $title")
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Architecture,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "TrayBend",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "TRAY & CONDUIT CAD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        // Instant mm / in unit switcher pill (48dp accessible touch target)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(role = Role.Button) { viewModel.toggleUnitSystem() }
                                .testTag("btn_unit_toggle")
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Straighten,
                                        contentDescription = "Toggle units",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = state.unitSystem.shortLabel.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { viewModel.toggleDarkBlueprint() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.darkBlueprint) Icons.Default.Brightness7 else Icons.Default.Brightness4,
                                contentDescription = "Toggle dark or light blueprint"
                            )
                        }

                        IconButton(
                            onClick = { viewModel.setShowHelpPage(true) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_open_help_page")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Open help and field manual"
                            )
                        }

                        IconButton(
                            onClick = { viewModel.setShowCutListSheet(true) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_open_cut_list")
                        ) {
                            BadgedBox(
                                badge = {
                                    val openCount = state.cutList.count { !it.isDone }
                                    if (openCount > 0) {
                                        Badge { Text(openCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Assignment,
                                    contentDescription = "Open field cut list"
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
                .padding(top = 10.dp)
        ) {
            // Primary Domain Switcher: shadcn/ui Tabs
            ShadcnTabs(
                items = WorkspaceTab.entries,
                selectedItem = state.activeTab,
                onSelect = viewModel::selectTab,
                labelFor = { it.label },
                testTagFor = { "tab_${it.name.lowercase()}" },
                modifier = Modifier.padding(bottom = 10.dp)
            )

            // Mode Chips Bar
            if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
                TrayModeSelector(
                    selectedMode = state.trayInputs.mode,
                    onSelectMode = { m -> viewModel.updateTrayInputs { it.copy(mode = m) } }
                )
            } else {
                PipeModeSelector(
                    selectedMode = state.pipeInputs.mode,
                    onSelectMode = { m -> viewModel.updatePipeInputs { it.copy(mode = m) } }
                )
            }

            Spacer(Modifier.height(8.dp))

            // Plain-English Beginner Tip Bar + Field Guide Trigger
            val summaryText = if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
                plainSummaryForTrayMode(state.trayInputs.mode)
            } else {
                plainSummaryForPipeMode(state.pipeInputs.mode)
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(role = Role.Button) { viewModel.setShowAngleLevelSheet(true) }
                                .testTag("btn_tip_open_level")
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.height(36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = "Open phone level guide",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Level",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(role = Role.Button) { viewModel.setShowBeginnerGuideSheet(true) }
                                .testTag("btn_open_beginner_guide")
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = "Open beginner field guide",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Guide",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Adaptive Layout: Split Workspace on Tablets/Foldables, Vertical Scroll on Phones
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val isWide = maxWidth >= 840.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.08f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
                                TrayBlueprintCard(
                                    inputs = state.trayInputs,
                                    result = state.trayResult,
                                    unitSystem = state.unitSystem,
                                    foldProgress = state.trayFoldProgress,
                                    onFoldProgressChange = viewModel::updateTrayFoldProgress
                                )
                                TrayStepsSection(result = state.trayResult, mode = state.trayInputs.mode)
                            } else {
                                PipeBlueprintCard(
                                    inputs = state.pipeInputs,
                                    result = state.pipeResult,
                                    unitSystem = state.unitSystem,
                                    bendProgress = state.pipeBendProgress,
                                    onBendProgressChange = viewModel::updatePipeBendProgress
                                )
                                PipeStepsSection(result = state.pipeResult, inputs = state.pipeInputs)
                            }
                            Spacer(Modifier.height(16.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.92f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
                                TrayControlsPanel(
                                    inputs = state.trayInputs,
                                    result = state.trayResult,
                                    unitSystem = state.unitSystem,
                                    onUpdateInputs = viewModel::updateTrayInputs,
                                    onSaveToCutList = onSaveCurrent
                                )
                            } else {
                                PipeControlsPanel(
                                    inputs = state.pipeInputs,
                                    result = state.pipeResult,
                                    unitSystem = state.unitSystem,
                                    onUpdateInputs = viewModel::updatePipeInputs,
                                    onOpenBenderCalibration = { viewModel.setShowBenderDialog(true) },
                                    onSaveToCutList = onSaveCurrent
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
                            TrayBlueprintCard(
                                inputs = state.trayInputs,
                                result = state.trayResult,
                                unitSystem = state.unitSystem,
                                foldProgress = state.trayFoldProgress,
                                onFoldProgressChange = viewModel::updateTrayFoldProgress
                            )
                            TrayControlsPanel(
                                inputs = state.trayInputs,
                                result = state.trayResult,
                                unitSystem = state.unitSystem,
                                onUpdateInputs = viewModel::updateTrayInputs,
                                onSaveToCutList = onSaveCurrent
                            )
                            TrayStepsSection(result = state.trayResult, mode = state.trayInputs.mode)
                        } else {
                            PipeBlueprintCard(
                                inputs = state.pipeInputs,
                                result = state.pipeResult,
                                unitSystem = state.unitSystem,
                                bendProgress = state.pipeBendProgress,
                                onBendProgressChange = viewModel::updatePipeBendProgress
                            )
                            PipeControlsPanel(
                                inputs = state.pipeInputs,
                                result = state.pipeResult,
                                unitSystem = state.unitSystem,
                                onUpdateInputs = viewModel::updatePipeInputs,
                                onOpenBenderCalibration = { viewModel.setShowBenderDialog(true) },
                                onSaveToCutList = onSaveCurrent
                            )
                            PipeStepsSection(result = state.pipeResult, inputs = state.pipeInputs)
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    if (state.showCutListSheet) {
        CutListBottomSheet(
            items = state.cutList,
            onToggleItem = viewModel::toggleCutListItem,
            onDeleteItem = viewModel::deleteCutListItem,
            onClearCompleted = viewModel::clearCompletedCutList,
            onCopiedNotice = {
                scope.launch { snackbarHostState.showSnackbar("Cut list copied to clipboard") }
            },
            onDismiss = { viewModel.setShowCutListSheet(false) }
        )
    }

    if (state.showAngleLevelSheet) {
        val targetAngle = if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
            when (state.trayInputs.mode) {
                TrayMode.TEE_CROSS -> 90.0
                else -> state.trayInputs.angleDeg
            }
        } else {
            when (state.pipeInputs.mode) {
                PipeMode.STUB_90 -> 90.0
                PipeMode.SADDLE_3PT -> state.pipeInputs.saddleCenterAngleDeg
                PipeMode.PARALLEL -> if (state.pipeInputs.parallelIsOffset) state.pipeInputs.bendAngleDeg else 90.0
                else -> state.pipeInputs.bendAngleDeg
            }
        }
        AngleLevelBottomSheet(
            initialTargetDeg = targetAngle,
            onDismiss = { viewModel.setShowAngleLevelSheet(false) }
        )
    }

    if (state.showBenderDialog) {
        BenderSettingsDialog(
            conduitType = state.pipeInputs.conduitType,
            tradeSize = state.pipeInputs.tradeSize,
            unitSystem = state.unitSystem,
            currentDeductMm = state.pipeInputs.customDeductMm,
            currentGainMm = state.pipeInputs.customGainMm,
            onApply = { d, g ->
                viewModel.updatePipeInputs { it.copy(customDeductMm = d, customGainMm = g) }
            },
            onDismiss = { viewModel.setShowBenderDialog(false) }
        )
    }

    if (state.showBeginnerGuideSheet) {
        BeginnerGuideBottomSheet(
            activeTab = state.activeTab,
            trayMode = state.trayInputs.mode,
            pipeMode = state.pipeInputs.mode,
            onOpenFullHelp = { viewModel.setShowHelpPage(true) },
            onDismiss = { viewModel.setShowBeginnerGuideSheet(false) }
        )
    }
}
