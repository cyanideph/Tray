package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ConduitType
import com.example.model.PipeMode
import com.example.model.TrayMode
import com.example.ui.components.AboutAndPrivacyCard
import com.example.ui.components.ConduitTypesCard
import com.example.ui.components.GlossaryCard
import com.example.ui.components.HelpCatalog
import com.example.ui.components.HelpCategory
import com.example.ui.components.HelpGuideSection
import com.example.ui.components.MultipliersReferenceCard
import com.example.ui.components.NecFillReferenceCard
import com.example.ui.components.ShadcnPill
import com.example.ui.components.ShoeSpecsReferenceCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBlueprintPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
    onOpenTrayMode: (TrayMode) -> Unit,
    onOpenPipeMode: (PipeMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<HelpCategory?>(null) }
    var selectedFillConduit by remember { mutableStateOf(ConduitType.EMT) }
    var expandAllOverride by remember { mutableStateOf<Boolean?>(null) }
    var expandedIds by remember {
        mutableStateOf(
            setOf(
                HelpCatalog.toolGuides.first().id,
                HelpCatalog.trayGuides.first().id,
                HelpCatalog.pipeGuides.first().id
            )
        )
    }

    val allGuides = remember {
        HelpCatalog.toolGuides + HelpCatalog.trayGuides + HelpCatalog.pipeGuides
    }

    val normalizedQuery = searchQuery.trim().lowercase()

    val filteredGuides = remember(normalizedQuery, selectedCategory) {
        allGuides.filter { guide ->
            val matchesCategory = selectedCategory == null || guide.category == selectedCategory
            val matchesQuery = normalizedQuery.isEmpty() ||
                guide.title.lowercase().contains(normalizedQuery) ||
                guide.subtitle.lowercase().contains(normalizedQuery) ||
                guide.overview.lowercase().contains(normalizedQuery) ||
                (guide.formula?.lowercase()?.contains(normalizedQuery) == true) ||
                (guide.pitfall?.lowercase()?.contains(normalizedQuery) == true) ||
                guide.steps.any { it.lowercase().contains(normalizedQuery) }
            matchesCategory && matchesQuery
        }
    }

    val showTablesSection = remember(normalizedQuery, selectedCategory) {
        if (selectedCategory != null && selectedCategory != HelpCategory.TABLES) {
            false
        } else if (normalizedQuery.isEmpty()) {
            true
        } else {
            val haystack = buildString {
                HelpCatalog.multipliers.forEach {
                    append(it.angle).append(' ').append(it.multiplier).append(' ').append(it.commonUse).append(' ')
                }
                HelpCatalog.shoeSpecs.forEach {
                    append(it.size).append(' ').append(it.emtDeduct).append(' ').append(it.heavyDeduct).append(' ')
                }
                HelpCatalog.glossaryTerms.forEach {
                    append(it.first).append(' ').append(it.second).append(' ')
                }
                HelpCatalog.conduitTypesSummary.forEach {
                    append(it.first).append(' ').append(it.second).append(' ')
                }
                append("nec fill table thhn deduct gain multiplier glossary privacy about cy")
            }.lowercase()
            haystack.contains(normalizedQuery)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_help_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to calculator"
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Help & Field Manual",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Complete instructions, formulas & NEC tables",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        val allCurrentlyExpanded = expandAllOverride == true ||
                            (filteredGuides.isNotEmpty() && filteredGuides.all { it.id in expandedIds })
                        IconButton(
                            onClick = {
                                if (allCurrentlyExpanded) {
                                    expandAllOverride = false
                                    expandedIds = emptySet()
                                } else {
                                    expandAllOverride = true
                                    expandedIds = allGuides.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_help_toggle_expand_all")
                        ) {
                            Icon(
                                imageVector = if (allCurrentlyExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                                contentDescription = if (allCurrentlyExpanded) "Collapse all sections" else "Expand all sections"
                            )
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 14.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        expandAllOverride = null
                    },
                    placeholder = {
                        Text(
                            text = "Search bends, formulas, terms, NEC fill...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_help_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_help_search")
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShadcnPill(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        modifier = Modifier.testTag("help_cat_all")
                    )
                    HelpCategory.entries.forEach { category ->
                        ShadcnPill(
                            label = category.label,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            modifier = Modifier.testTag("help_cat_${category.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (filteredGuides.isEmpty() && !showTablesSection) {
                    EmptyHelpSearchState(
                        query = searchQuery,
                        onClear = {
                            searchQuery = ""
                            selectedCategory = null
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredGuides, key = { it.id }) { guide ->
                            val isExpanded = normalizedQuery.isNotEmpty() ||
                                expandAllOverride == true ||
                                (guide.id in expandedIds && expandAllOverride != false)
                            HelpGuideCard(
                                guide = guide,
                                expanded = isExpanded,
                                onToggleExpand = {
                                    expandAllOverride = null
                                    expandedIds = if (guide.id in expandedIds) {
                                        expandedIds - guide.id
                                    } else {
                                        expandedIds + guide.id
                                    }
                                },
                                onOpenTrayMode = onOpenTrayMode,
                                onOpenPipeMode = onOpenPipeMode
                            )
                        }

                        if (showTablesSection) {
                            item(key = "tables_multipliers") { MultipliersReferenceCard() }
                            item(key = "tables_shoes") { ShoeSpecsReferenceCard() }
                            item(key = "tables_nec_fill") {
                                NecFillReferenceCard(
                                    selectedType = selectedFillConduit,
                                    onSelectType = { selectedFillConduit = it }
                                )
                            }
                            item(key = "tables_conduit_types") { ConduitTypesCard() }
                            item(key = "tables_glossary") { GlossaryCard() }
                            item(key = "tables_about_privacy") { AboutAndPrivacyCard() }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpGuideCard(
    guide: HelpGuideSection,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenTrayMode: (TrayMode) -> Unit,
    onOpenPipeMode: (PipeMode) -> Unit
) {
    val palette = LocalBlueprintPalette.current

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("help_card_${guide.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = guide.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = guide.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse ${guide.title}" else "Expand ${guide.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Text(
                        text = guide.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (guide.formula != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "CORE FORMULA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = guide.formula,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Step-by-Step Instructions",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        guide.steps.forEachIndexed { index, stepText ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = stepText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (guide.pitfall != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = palette.warningBannerBg,
                            border = BorderStroke(1.dp, palette.warningBannerText.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = palette.warningBannerText,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(top = 2.dp)
                                )
                                Text(
                                    text = guide.pitfall,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.warningBannerText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (guide.targetTrayMode != null || guide.targetPipeMode != null) {
                        OutlinedButton(
                            onClick = {
                                guide.targetTrayMode?.let(onOpenTrayMode)
                                guide.targetPipeMode?.let(onOpenPipeMode)
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_open_mode_${guide.id}")
                        ) {
                            Text("Open in Calculator")
                            Spacer(Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHelpSearchState(
    query: String,
    onClear: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No matching instructions for \"$query\"",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Try searching terms like offset, deduct, saddle, miter, V-cut, or multiplier.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onClear,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Reset Filters")
            }
        }
    }
}
