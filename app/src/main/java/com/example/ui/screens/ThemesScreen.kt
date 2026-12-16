package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.keyboard.model.KeyboardThemes
import com.example.ui.PrismAppViewModel
import kotlin.math.roundToInt

@Composable
fun ThemesScreen(
    viewModel: PrismAppViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val resolvedTheme = KeyboardThemes.resolve(settings)

    val bgSwatches = listOf(0xFF101322L, 0xFF050509L, 0xFF1B1429L, 0xFF081C24L, 0xFFFCEEF2L, 0xFFE9EFF6L)
    val keySwatches = listOf(0xFF1E243BL, 0xFF16162BL, 0xFF2E2242L, 0xFF123340L, 0xFFFFFFFFL, 0xFFFAF5F0L)
    val accentSwatches = listOf(0xFF38BDF8L, 0xFFFF6B6BL, 0xFF22F59AL, 0xFFA855F7L, 0xFFF97316L, 0xFF2563EBL)
    val textSwatches = listOf(0xFFF1F5F9L, 0xFFECFEFFL, 0xFFFDF2F8L, 0xFF0F172AL, 0xFF3B1522L, 0xFF1C2B1EL)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Themes & Tactile Studio", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Customize keyboard colors, keycap shape, height, gesture glide, and autocorrect.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Mini Keyboard Theme & Spacing Preview
            item {
                val hGap = settings.horizontalKeyGapDp.coerceIn(1.5f, 10f).dp
                val vGap = settings.verticalKeyGapDp.coerceIn(2f, 14f).dp
                val bottomPad = (settings.keyboardBottomPaddingDp * 0.6f).dp
                val previewKeyFont = (settings.keyFontSizeSp * 0.72f).coerceIn(10f, 17f).sp

                Surface(
                    color = resolvedTheme.background,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, resolvedTheme.keyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(
                            start = 10.dp,
                            end = 10.dp,
                            top = 10.dp,
                            bottom = 10.dp + bottomPad
                        ),
                        verticalArrangement = Arrangement.spacedBy(vGap)
                    ) {
                        Text(
                            text = "Preview: ${resolvedTheme.name} · ${(settings.keyboardHeightScale * 100).roundToInt()}% height",
                            color = resolvedTheme.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(hGap)) {
                            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P").forEach { k ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((34f * settings.keyboardHeightScale).dp)
                                        .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                                        .background(resolvedTheme.keyBackground)
                                        .then(
                                            if (settings.showKeyBorders) {
                                                Modifier.border(
                                                    0.8.dp,
                                                    resolvedTheme.keyBorder,
                                                    RoundedCornerShape(settings.keyCornerRadiusDp.dp)
                                                )
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(k, color = resolvedTheme.keyText, fontSize = previewKeyFont, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(hGap)) {
                            val leftChip = if (settings.leftHandedBottomRow) "GO" else "?123"
                            val rightChip = if (settings.leftHandedBottomRow) "?123" else "GO"
                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height((32f * settings.keyboardHeightScale).dp)
                                    .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                                    .background(if (settings.leftHandedBottomRow) resolvedTheme.accent else resolvedTheme.keySpecialBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = leftChip,
                                    color = if (settings.leftHandedBottomRow) resolvedTheme.onAccent else resolvedTheme.keyText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (settings.bottomLeftKey != "none") {
                                Box(
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height((32f * settings.keyboardHeightScale).dp)
                                        .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                                        .background(resolvedTheme.keyBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(settings.bottomLeftKey.take(3), color = resolvedTheme.keyText, fontSize = 11.sp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(settings.spacebarWidthWeight.coerceIn(2.5f, 5.5f))
                                    .height((32f * settings.keyboardHeightScale).dp)
                                    .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                                    .background(resolvedTheme.keyBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("SPACE", color = resolvedTheme.keySubText, fontSize = 10.sp)
                            }
                            if (settings.bottomRightKey != "none") {
                                Box(
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height((32f * settings.keyboardHeightScale).dp)
                                        .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                                        .background(resolvedTheme.keyBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(settings.bottomRightKey.take(3), color = resolvedTheme.keyText, fontSize = 11.sp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height((32f * settings.keyboardHeightScale).dp)
                                    .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                                    .background(if (settings.leftHandedBottomRow) resolvedTheme.keySpecialBackground else resolvedTheme.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = rightChip,
                                    color = if (settings.leftHandedBottomRow) resolvedTheme.keyText else resolvedTheme.onAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Preset Theme Gallery
            item {
                Text(
                    text = "Curated Themes",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KeyboardThemes.presets.forEach { preset ->
                        val selected = settings.activeThemeId == preset.id
                        Surface(
                            color = preset.background,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) preset.accent else preset.keyBorder
                            ),
                            modifier = Modifier
                                .width(156.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { viewModel.setActiveTheme(preset.id) }
                                .testTag("theme_preset_${preset.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(preset.keyBackground)
                                        )
                                        Box(
                                            Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(preset.accent)
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Active",
                                            tint = preset.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.name,
                                    color = preset.keyText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = preset.tagline,
                                    color = preset.keySubText,
                                    fontSize = 11.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // Custom Color Builder Card
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Custom Palette Studio", style = MaterialTheme.typography.titleMedium)

                        ColorSwatchRow("Board Background", bgSwatches, settings.customBgHex) {
                            viewModel.updateCustomColors(bgHex = it)
                        }
                        ColorSwatchRow("Keycaps", keySwatches, settings.customKeyHex) {
                            viewModel.updateCustomColors(keyHex = it)
                        }
                        ColorSwatchRow("Accent & Enter", accentSwatches, settings.customAccentHex) {
                            viewModel.updateCustomColors(accentHex = it)
                        }
                        ColorSwatchRow("Key Legends", textSwatches, settings.customTextHex) {
                            viewModel.updateCustomColors(textHex = it)
                        }
                    }
                }
            }

            // Height, Spacing & Keycap Geometry Card
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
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
                            Text("Height, Spacing & Sizing", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = { viewModel.resetSizingAndSpacing() },
                                modifier = Modifier.testTag("reset_sizing_button")
                            ) {
                                Text("Reset", fontSize = 12.sp)
                            }
                        }

                        Column {
                            Text(
                                text = "Keyboard Height (${(settings.keyboardHeightScale * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.keyboardHeightScale,
                                onValueChange = { viewModel.updateStylePreferences(keyboardHeightScale = it) },
                                valueRange = 0.75f..1.35f,
                                modifier = Modifier.testTag("height_scale_slider")
                            )
                        }

                        Column {
                            Text(
                                text = "Horizontal Button Spacing (${String.format(java.util.Locale.US, "%.1f", settings.horizontalKeyGapDp)} dp)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.horizontalKeyGapDp,
                                onValueChange = { viewModel.updateStylePreferences(horizontalKeyGapDp = it) },
                                valueRange = 1.5f..10f,
                                modifier = Modifier.testTag("horizontal_gap_slider")
                            )
                        }

                        Column {
                            Text(
                                text = "Vertical Row Spacing (${settings.verticalKeyGapDp.roundToInt()} dp)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.verticalKeyGapDp,
                                onValueChange = { viewModel.updateStylePreferences(verticalKeyGapDp = it) },
                                valueRange = 2f..14f,
                                modifier = Modifier.testTag("vertical_gap_slider")
                            )
                        }

                        Column {
                            Text(
                                text = "Bottom Ergonomic Lift (${settings.keyboardBottomPaddingDp.roundToInt()} dp)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.keyboardBottomPaddingDp,
                                onValueChange = { viewModel.updateStylePreferences(keyboardBottomPaddingDp = it) },
                                valueRange = 0f..28f,
                                modifier = Modifier.testTag("bottom_padding_slider")
                            )
                        }

                        Column {
                            Text(
                                text = "Key Legend Font Size (${settings.keyFontSizeSp.roundToInt()} sp)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.keyFontSizeSp,
                                onValueChange = { viewModel.updateStylePreferences(keyFontSizeSp = it) },
                                valueRange = 14f..24f,
                                modifier = Modifier.testTag("key_font_size_slider")
                            )
                        }

                        Column {
                            Text(
                                text = "Key Corner Radius (${settings.keyCornerRadiusDp.roundToInt()} dp)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.keyCornerRadiusDp,
                                onValueChange = { viewModel.updateStylePreferences(keyCornerRadiusDp = it) },
                                valueRange = 4f..20f,
                                modifier = Modifier.testTag("key_corner_radius_slider")
                            )
                        }
                    }
                }
            }

            // Typing Features & Behavior Card
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Keyboard Features & Behavior", style = MaterialTheme.typography.titleMedium)

                        ToggleRow("Keycap Borders", settings.showKeyBorders) {
                            viewModel.updateStylePreferences(showKeyBorders = it)
                        }
                        ToggleRow("Dedicated Number Row", settings.showNumberRow) {
                            viewModel.updateStylePreferences(showNumberRow = it)
                        }
                        ToggleRow("Suggestion & Autocorrect Strip", settings.showSuggestionStrip) {
                            viewModel.updateStylePreferences(showSuggestionStrip = it)
                        }
                        ToggleRow(
                            label = "AI Context Predict Button",
                            checked = settings.showAiButtonInStrip,
                            enabled = settings.showSuggestionStrip
                        ) {
                            viewModel.updateStylePreferences(showAiButtonInStrip = it)
                        }
                        ToggleRow("Gesture Glide Typing", settings.gestureTypingEnabled) {
                            viewModel.updateStylePreferences(gestureTypingEnabled = it)
                        }
                        ToggleRow("Hold Letters for Quick Symbols", settings.holdForSymbolsEnabled) {
                            viewModel.updateStylePreferences(holdForSymbolsEnabled = it)
                        }
                        ToggleRow("Slide Left Backspace Word Delete", settings.backspaceSwipeDeleteEnabled) {
                            viewModel.updateStylePreferences(backspaceSwipeDeleteEnabled = it)
                        }
                        ToggleRow("Smart Autocorrect", settings.autoCorrectEnabled) {
                            viewModel.updateStylePreferences(autoCorrectEnabled = it)
                        }
                        ToggleRow("Auto-Capitalization", settings.autoCapitalize) {
                            viewModel.updateStylePreferences(autoCapitalize = it)
                        }
                        ToggleRow("Double-Space Period (\". \")", settings.doubleSpacePeriod) {
                            viewModel.updateStylePreferences(doubleSpacePeriod = it)
                        }
                        ToggleRow("Keypress Magnifier Popup", settings.popupOnKeypress) {
                            viewModel.updateStylePreferences(popupOnKeypress = it)
                        }
                        ToggleRow("Key Tap Sound Effects", settings.soundOnKeypress) {
                            viewModel.updateStylePreferences(soundOnKeypress = it)
                        }
                        ToggleRow("Haptic Tap Feedback", settings.hapticFeedback) {
                            viewModel.updateStylePreferences(hapticFeedback = it)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    swatches: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.forEach { hex ->
                val isSelected = hex == selectedHex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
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
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            },
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
