package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.CustomLayoutEntity
import com.example.data.prefs.KeyboardSettings
import com.example.data.prefs.OneHandedMode
import com.example.data.prefs.ToolbarFeatureIds
import com.example.keyboard.model.KeyboardLayoutSpec
import com.example.keyboard.model.KeyboardLayouts
import com.example.ui.PrismAppViewModel
import java.util.Locale

private enum class LayoutSectionKey {
    KEYBOARD_LAYOUTS,
    CUSTOM_ORDERS,
    TYPING_AND_GESTURES,
    BOTTOM_ROW_PLACEMENT,
    TOOLBAR_AND_FEATURES
}

@Composable
fun LayoutsScreen(
    viewModel: PrismAppViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customLayouts by viewModel.customLayouts.collectAsStateWithLifecycle()

    var editingLayout by remember { mutableStateOf<CustomLayoutEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var expandedSection by rememberSaveable { mutableStateOf<LayoutSectionKey?>(null) }

    fun toggleSection(section: LayoutSectionKey) {
        expandedSection = if (expandedSection == section) null else section
    }

    val activeLayout = remember(settings.activeLayoutId, customLayouts) {
        KeyboardLayouts.resolveLayout(settings.activeLayoutId, customLayouts)
    }

    val leftSlotOptions = remember {
        listOf(
            "," to ",",
            "/" to "/",
            "@" to "@",
            "-" to "-",
            "emoji" to "Emoji",
            "voice" to "Mic",
            "none" to "Hide"
        )
    }
    val rightSlotOptions = remember {
        listOf(
            "." to ".",
            "?" to "?",
            "!" to "!",
            "/" to "/",
            "-" to "-",
            "none" to "Hide"
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Layouts & Features",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Organized into compact sections so you can jump right to layouts, bottom keys, or toolbar features without endless scrolling.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Keyboard Layouts Section (Standard & Ergonomic Presets)
            item(key = "section_keyboard_layouts") {
                val presetActive = KeyboardLayouts.presets.any { it.id == settings.activeLayoutId }
                CollapsibleSectionCard(
                    title = "Keyboard Layouts",
                    summary = if (presetActive) {
                        "Active: ${activeLayout.name} · ${KeyboardLayouts.presets.size} key orders"
                    } else {
                        "${KeyboardLayouts.presets.size} standard & ergonomic orders"
                    },
                    icon = Icons.Filled.Keyboard,
                    expanded = expandedSection == LayoutSectionKey.KEYBOARD_LAYOUTS,
                    testTagKey = "keyboard_layouts",
                    onToggle = { toggleSection(LayoutSectionKey.KEYBOARD_LAYOUTS) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyboardLayouts.presets.forEach { spec ->
                            LayoutPresetCard(
                                spec = spec,
                                isSelected = settings.activeLayoutId == spec.id,
                                onSelect = { viewModel.setActiveLayout(spec.id) },
                                onEdit = {
                                    editingLayout = CustomLayoutEntity(
                                        id = 0L,
                                        name = "${spec.name} Custom",
                                        row1 = spec.rows.getOrElse(0) { emptyList() }.joinToString(" "),
                                        row2 = spec.rows.getOrElse(1) { emptyList() }.joinToString(" "),
                                        row3 = spec.rows.getOrElse(2) { emptyList() }.joinToString(" ")
                                    )
                                    showCreateDialog = true
                                },
                                onDelete = null
                            )
                        }
                    }
                }
            }

            // 2. Custom Key Orders Section
            item(key = "section_custom_orders") {
                val customActive = settings.activeLayoutId.startsWith("custom_")
                CollapsibleSectionCard(
                    title = "Custom Key Orders",
                    summary = when {
                        customLayouts.isEmpty() -> "No custom layouts yet · Tap to create one"
                        customActive -> "Active: ${activeLayout.name} · ${customLayouts.size} saved"
                        else -> "${customLayouts.size} custom saved order${if (customLayouts.size == 1) "" else "s"}"
                    },
                    icon = Icons.Filled.Tune,
                    expanded = expandedSection == LayoutSectionKey.CUSTOM_ORDERS,
                    testTagKey = "custom_orders",
                    onToggle = { toggleSection(LayoutSectionKey.CUSTOM_ORDERS) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (customLayouts.isEmpty()) {
                            Text(
                                text = "Rearrange keys visually or build your own layout from QWERTY, AZERTY, or A-Z order.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            customLayouts.forEach { entity ->
                                val spec = KeyboardLayouts.fromCustomEntity(entity)
                                LayoutPresetCard(
                                    spec = spec,
                                    isSelected = settings.activeLayoutId == spec.id,
                                    onSelect = { viewModel.setActiveLayout(spec.id) },
                                    onEdit = {
                                        editingLayout = entity
                                        showCreateDialog = true
                                    },
                                    onDelete = { viewModel.deleteCustomLayout(entity.id) }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                editingLayout = null
                                showCreateDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_custom_layout_inline")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(" Create New Custom Order", fontSize = 13.sp)
                        }
                    }
                }
            }

            // 3. Typing, Gestures & Quick Input Toggles Section
            item(key = "section_typing_gestures") {
                val activeToggles = listOf(
                    settings.gestureTypingEnabled,
                    settings.holdForSymbolsEnabled,
                    settings.backspaceSwipeDeleteEnabled,
                    settings.showNumberRow,
                    settings.autoCorrectEnabled,
                    settings.autoCapitalize,
                    settings.doubleSpacePeriod,
                    settings.popupOnKeypress,
                    settings.showKeyBorders,
                    settings.hapticFeedback,
                    settings.soundOnKeypress
                ).count { it }
                CollapsibleSectionCard(
                    title = "Typing, Gestures & Feedback",
                    summary = "$activeToggles/11 enabled · Glide ${if (settings.gestureTypingEnabled) "On" else "Off"} · Hold Symbols ${if (settings.holdForSymbolsEnabled) "On" else "Off"}",
                    icon = Icons.Filled.TouchApp,
                    expanded = expandedSection == LayoutSectionKey.TYPING_AND_GESTURES,
                    testTagKey = "typing_gestures",
                    onToggle = { toggleSection(LayoutSectionKey.TYPING_AND_GESTURES) }
                ) {
                    TypingAndGesturesSectionContent(
                        settings = settings,
                        viewModel = viewModel
                    )
                }
            }

            // 4. Bottom Row & Spacebar Placement Section
            item(key = "section_bottom_row") {
                val leftLabel = leftSlotOptions.firstOrNull { it.first == settings.bottomLeftKey }?.second ?: settings.bottomLeftKey
                val rightLabel = rightSlotOptions.firstOrNull { it.first == settings.bottomRightKey }?.second ?: settings.bottomRightKey
                val handSummary = if (settings.oneHandedMode == OneHandedMode.OFF) "" else " · 1H ${settings.oneHandedMode.name}"
                CollapsibleSectionCard(
                    title = "Bottom Row & Key Placement",
                    summary = "Left: $leftLabel · Right: $rightLabel · Space ${String.format(Locale.US, "%.1f", settings.spacebarWidthWeight)}x$handSummary",
                    icon = Icons.Filled.SpaceBar,
                    expanded = expandedSection == LayoutSectionKey.BOTTOM_ROW_PLACEMENT,
                    testTagKey = "bottom_row",
                    onToggle = { toggleSection(LayoutSectionKey.BOTTOM_ROW_PLACEMENT) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Left of Spacebar", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                leftSlotOptions.forEach { (value, label) ->
                                    FilterChip(
                                        selected = settings.bottomLeftKey == value,
                                        onClick = { viewModel.updateStylePreferences(bottomLeftKey = value) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("bottom_left_slot_$value")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Right of Spacebar", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rightSlotOptions.forEach { (value, label) ->
                                    FilterChip(
                                        selected = settings.bottomRightKey == value,
                                        onClick = { viewModel.updateStylePreferences(bottomRightKey = value) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("bottom_right_slot_$value")
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "Spacebar Width (${String.format(Locale.US, "%.1f", settings.spacebarWidthWeight)}x)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.spacebarWidthWeight,
                                onValueChange = { viewModel.updateStylePreferences(spacebarWidthWeight = it) },
                                valueRange = 2.5f..5.5f,
                                modifier = Modifier.testTag("spacebar_width_slider")
                            )
                        }

                        PlacementSwitchRow(
                            label = "Emoji / Globe Key on Bottom Row",
                            checked = settings.showEmojiKeyOnBottomRow,
                            tag = "toggle_bottom_emoji",
                            onCheckedChange = { viewModel.updateStylePreferences(showEmojiKeyOnBottomRow = it) }
                        )
                        PlacementSwitchRow(
                            label = "Left-Handed Bottom Row (Swap Enter & ?123)",
                            checked = settings.leftHandedBottomRow,
                            tag = "toggle_left_handed_bottom",
                            onCheckedChange = { viewModel.updateStylePreferences(leftHandedBottomRow = it) }
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("One-Handed Reach Mode", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    OneHandedMode.OFF to "Full Width",
                                    OneHandedMode.LEFT to "Left-Handed",
                                    OneHandedMode.RIGHT to "Right-Handed"
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = settings.oneHandedMode == mode,
                                        onClick = { viewModel.updateStylePreferences(oneHandedMode = mode) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("one_handed_chip_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Toolbar Features & Suggestion Strip Section
            item(key = "section_toolbar_features") {
                val enabledCount = settings.toolbarFeatureOrder.count { it in settings.enabledToolbarFeatures }
                CollapsibleSectionCard(
                    title = "Toolbar Features & Suggestions",
                    summary = "$enabledCount/${settings.toolbarFeatureOrder.size} top bar tools · Suggestions ${if (settings.showSuggestionStrip) "On" else "Off"}",
                    icon = Icons.Filled.ViewWeek,
                    expanded = expandedSection == LayoutSectionKey.TOOLBAR_AND_FEATURES,
                    testTagKey = "toolbar_features",
                    onToggle = { toggleSection(LayoutSectionKey.TOOLBAR_AND_FEATURES) }
                ) {
                    ToolbarFeaturesSectionContent(
                        settings = settings,
                        onToggleSuggestionStrip = { viewModel.updateStylePreferences(showSuggestionStrip = it) },
                        onToggleAiButton = { viewModel.updateStylePreferences(showAiButtonInStrip = it) },
                        onToggleToolbarFeature = viewModel::toggleToolbarFeature,
                        onMoveToolbarFeature = viewModel::moveToolbarFeature,
                        onResetToolbarDefaults = viewModel::resetToolbarDefaults
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingLayout = null
                showCreateDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_custom_layout_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create custom layout")
        }
    }

    if (showCreateDialog) {
        CustomLayoutBuilderDialog(
            initial = editingLayout,
            onDismiss = { showCreateDialog = false },
            onSave = { id, name, r1, r2, r3 ->
                viewModel.saveCustomLayout(id, name, r1, r2, r3)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    testTagKey: String,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        border = BorderStroke(
            width = if (expanded) 1.2.dp else 1.dp,
            color = if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("section_header_$testTagKey"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    content()
                }
            }
        }
    }
}

@Composable
private fun TypingAndGesturesSectionContent(
    settings: KeyboardSettings,
    viewModel: PrismAppViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Gestures & Quick Access",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        PlacementSwitchRow(
            label = "Glide / Swipe Typing (draw across letters)",
            checked = settings.gestureTypingEnabled,
            tag = "toggle_glide_typing",
            onCheckedChange = { viewModel.updateStylePreferences(gestureTypingEnabled = it) }
        )
        PlacementSwitchRow(
            label = "Hold Letters for Quick Symbols & Accents",
            checked = settings.holdForSymbolsEnabled,
            tag = "toggle_hold_symbols",
            onCheckedChange = { viewModel.updateStylePreferences(holdForSymbolsEnabled = it) }
        )
        PlacementSwitchRow(
            label = "Slide Left on Backspace to Delete Words",
            checked = settings.backspaceSwipeDeleteEnabled,
            tag = "toggle_backspace_swipe",
            onCheckedChange = { viewModel.updateStylePreferences(backspaceSwipeDeleteEnabled = it) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Smart Typing & Keys",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        PlacementSwitchRow(
            label = "Dedicated Top Number Row",
            checked = settings.showNumberRow,
            tag = "toggle_number_row",
            onCheckedChange = { viewModel.updateStylePreferences(showNumberRow = it) }
        )
        PlacementSwitchRow(
            label = "Smart Autocorrect",
            checked = settings.autoCorrectEnabled,
            tag = "toggle_autocorrect",
            onCheckedChange = { viewModel.updateStylePreferences(autoCorrectEnabled = it) }
        )
        PlacementSwitchRow(
            label = "Auto-Capitalize Sentences",
            checked = settings.autoCapitalize,
            tag = "toggle_autocapitalize",
            onCheckedChange = { viewModel.updateStylePreferences(autoCapitalize = it) }
        )
        PlacementSwitchRow(
            label = "Double-Space for Period (\". \")",
            checked = settings.doubleSpacePeriod,
            tag = "toggle_double_space_period",
            onCheckedChange = { viewModel.updateStylePreferences(doubleSpacePeriod = it) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Visual & Tactile Comfort",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        PlacementSwitchRow(
            label = "Keypress Magnifier Popup",
            checked = settings.popupOnKeypress,
            tag = "toggle_key_popup",
            onCheckedChange = { viewModel.updateStylePreferences(popupOnKeypress = it) }
        )
        PlacementSwitchRow(
            label = "Keycap Borders",
            checked = settings.showKeyBorders,
            tag = "toggle_key_borders",
            onCheckedChange = { viewModel.updateStylePreferences(showKeyBorders = it) }
        )
        PlacementSwitchRow(
            label = "Haptic Tap Feedback",
            checked = settings.hapticFeedback,
            tag = "toggle_haptic_feedback",
            onCheckedChange = { viewModel.updateStylePreferences(hapticFeedback = it) }
        )
        PlacementSwitchRow(
            label = "Key Tap Sound Effects",
            checked = settings.soundOnKeypress,
            tag = "toggle_key_sounds",
            onCheckedChange = { viewModel.updateStylePreferences(soundOnKeypress = it) }
        )
    }
}

@Composable
private fun ToolbarFeaturesSectionContent(
    settings: KeyboardSettings,
    onToggleSuggestionStrip: (Boolean) -> Unit,
    onToggleAiButton: (Boolean) -> Unit,
    onToggleToolbarFeature: (String) -> Unit,
    onMoveToolbarFeature: (String, Int) -> Unit,
    onResetToolbarDefaults: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PlacementSwitchRow(
            label = "Show Suggestion & Autocorrect Strip",
            checked = settings.showSuggestionStrip,
            tag = "toggle_suggestion_strip",
            onCheckedChange = onToggleSuggestionStrip
        )
        PlacementSwitchRow(
            label = "Show AI Context Predict Button",
            checked = settings.showAiButtonInStrip,
            enabled = settings.showSuggestionStrip,
            tag = "toggle_ai_strip_button",
            onCheckedChange = onToggleAiButton
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Top Toolbar Feature Buttons", style = MaterialTheme.typography.labelLarge)
            TextButton(
                onClick = onResetToolbarDefaults,
                modifier = Modifier.testTag("reset_toolbar_defaults_button")
            ) {
                Text("Reset Order", fontSize = 12.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            settings.toolbarFeatureOrder.forEachIndexed { index, featureId ->
                val enabled = featureId in settings.enabledToolbarFeatures
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = ToolbarFeatureIds.labelFor(featureId),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onMoveToolbarFeature(featureId, -1) },
                                enabled = index > 0,
                                modifier = Modifier.testTag("toolbar_up_$featureId")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = "Move ${ToolbarFeatureIds.labelFor(featureId)} earlier",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveToolbarFeature(featureId, 1) },
                                enabled = index < settings.toolbarFeatureOrder.lastIndex,
                                modifier = Modifier.testTag("toolbar_down_$featureId")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDownward,
                                    contentDescription = "Move ${ToolbarFeatureIds.labelFor(featureId)} later",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { onToggleToolbarFeature(featureId) },
                                modifier = Modifier.testTag("toolbar_toggle_$featureId")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacementSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun LayoutPresetCard(
    spec: KeyboardLayoutSpec,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelect() }
            .testTag("layout_card_${spec.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = spec.name, style = MaterialTheme.typography.titleMedium)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = spec.regionTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Customize ${spec.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete ${spec.name}",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Active",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Mini Visual Keycap Preview
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                spec.rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomLayoutBuilderDialog(
    initial: CustomLayoutEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String) -> Unit
) {
    fun parseRowTokens(raw: String): List<String> =
        raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

    var name by remember { mutableStateOf(initial?.name ?: "My Custom Order") }
    var rows by remember {
        mutableStateOf(
            listOf(
                parseRowTokens(initial?.row1 ?: "q w e r t y u i o p"),
                parseRowTokens(initial?.row2 ?: "a s d f g h j k l"),
                parseRowTokens(initial?.row3 ?: "z x c v b n m")
            )
        )
    }
    var selectedPos by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var editCharDraft by remember { mutableStateOf("") }
    var addKeyRowIdx by remember { mutableStateOf<Int?>(null) }
    var addKeyDraft by remember { mutableStateOf("") }
    var rawTextMode by remember { mutableStateOf(false) }

    fun swapKeys(a: Pair<Int, Int>, b: Pair<Int, Int>) {
        val next = rows.map { it.toMutableList() }.toMutableList()
        val valA = next.getOrNull(a.first)?.getOrNull(a.second) ?: return
        val valB = next.getOrNull(b.first)?.getOrNull(b.second) ?: return
        next[a.first][a.second] = valB
        next[b.first][b.second] = valA
        rows = next
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Key Placement Editor", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { rawTextMode = !rawTextMode }) {
                    Text(if (rawTextMode) "Visual Grid" else "Text Mode", fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Layout Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!rawTextMode) {
                    Text(
                        text = if (selectedPos == null) {
                            "Tap any key to select it, then tap another key (even in another row) to swap placement."
                        } else {
                            val r = selectedPos!!.first
                            val c = selectedPos!!.second
                            val ch = rows.getOrNull(r)?.getOrNull(c).orEmpty().uppercase()
                            "Selected \"$ch\" — tap another key to swap, or edit/move below:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Interactive Key Rows Grid
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEachIndexed { rIdx, rowKeys ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowKeys.forEachIndexed { cIdx, keyChar ->
                                    val isSelected = selectedPos == (rIdx to cIdx)
                                    Surface(
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(7.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 0.8.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .size(width = 30.dp, height = 34.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .clickable {
                                                val current = selectedPos
                                                if (current == null) {
                                                    selectedPos = rIdx to cIdx
                                                    editCharDraft = keyChar
                                                } else if (current == (rIdx to cIdx)) {
                                                    selectedPos = null
                                                } else {
                                                    swapKeys(current, rIdx to cIdx)
                                                    selectedPos = null
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = keyChar.uppercase(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // + Key button per row
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .size(width = 30.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .clickable {
                                            addKeyRowIdx = rIdx
                                            addKeyDraft = ""
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Add key to row ${rIdx + 1}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selected Key Manipulation Controls
                    selectedPos?.let { (rIdx, cIdx) ->
                        val rowSize = rows.getOrNull(rIdx)?.size ?: 0
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (cIdx > 0) {
                                                swapKeys(rIdx to cIdx, rIdx to (cIdx - 1))
                                                selectedPos = rIdx to (cIdx - 1)
                                            }
                                        },
                                        enabled = cIdx > 0,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move left", modifier = Modifier.size(15.dp))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (cIdx < rowSize - 1) {
                                                swapKeys(rIdx to cIdx, rIdx to (cIdx + 1))
                                                selectedPos = rIdx to (cIdx + 1)
                                            }
                                        },
                                        enabled = cIdx < rowSize - 1,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move right", modifier = Modifier.size(15.dp))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            if (rowSize > 1) {
                                                val next = rows.map { it.toMutableList() }.toMutableList()
                                                next[rIdx].removeAt(cIdx)
                                                rows = next
                                                selectedPos = null
                                            }
                                        },
                                        enabled = rowSize > 1
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Remove key",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = editCharDraft,
                                        onValueChange = { editCharDraft = it.take(3) },
                                        label = { Text("Character") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val clean = editCharDraft.trim()
                                            if (clean.isNotEmpty()) {
                                                val next = rows.map { it.toMutableList() }.toMutableList()
                                                next[rIdx][cIdx] = clean
                                                rows = next
                                                selectedPos = null
                                            }
                                        },
                                        enabled = editCharDraft.trim().isNotEmpty()
                                    ) {
                                        Text("Update")
                                    }
                                }
                            }
                        }
                    }

                    // Add Key to Row Inline Prompt
                    addKeyRowIdx?.let { targetRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = addKeyDraft,
                                onValueChange = { addKeyDraft = it.take(3) },
                                label = { Text("Add to Row ${targetRow + 1}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = addKeyDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        val next = rows.map { it.toMutableList() }.toMutableList()
                                        next[targetRow].add(clean)
                                        rows = next
                                    }
                                    addKeyRowIdx = null
                                }
                            ) {
                                Text("Add")
                            }
                            TextButton(onClick = { addKeyRowIdx = null }) {
                                Text("Close")
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = rows[0].joinToString(" "),
                        onValueChange = { txt ->
                            val tokens = parseRowTokens(txt)
                            rows = listOf(tokens.ifEmpty { listOf("q") }, rows[1], rows[2])
                        },
                        label = { Text("Row 1 Keys (space-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rows[1].joinToString(" "),
                        onValueChange = { txt ->
                            val tokens = parseRowTokens(txt)
                            rows = listOf(rows[0], tokens.ifEmpty { listOf("a") }, rows[2])
                        },
                        label = { Text("Row 2 Keys (space-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rows[2].joinToString(" "),
                        onValueChange = { txt ->
                            val tokens = parseRowTokens(txt)
                            rows = listOf(rows[0], rows[1], tokens.ifEmpty { listOf("z") })
                        },
                        label = { Text("Row 3 Keys (space-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Quick Starter Templates
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            rows = listOf(
                                parseRowTokens("q w e r t y u i o p"),
                                parseRowTokens("a s d f g h j k l"),
                                parseRowTokens("z x c v b n m")
                            )
                            selectedPos = null
                        }
                    ) {
                        Text("QWERTY", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            rows = listOf(
                                parseRowTokens("a b c d e f g h i j"),
                                parseRowTokens("k l m n o p q r s"),
                                parseRowTokens("t u v w x y z")
                            )
                            selectedPos = null
                        }
                    ) {
                        Text("ABC Order", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            rows = listOf(
                                parseRowTokens("a z e r t y u i o p"),
                                parseRowTokens("q s d f g h j k l m"),
                                parseRowTokens("w x c v b n '")
                            )
                            selectedPos = null
                        }
                    ) {
                        Text("AZERTY", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            val r1 = rows[0].joinToString(" ")
            val r2 = rows[1].joinToString(" ")
            val r3 = rows[2].joinToString(" ")
            Button(
                onClick = { onSave(initial?.id ?: 0L, name, r1, r2, r3) },
                enabled = r1.isNotBlank() && r2.isNotBlank() && r3.isNotBlank()
            ) {
                Text("Save & Activate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
