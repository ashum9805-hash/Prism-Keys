package com.example.keyboard.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CustomLayoutEntity
import com.example.data.prefs.KeyboardSettings
import com.example.data.prefs.OneHandedMode
import com.example.data.prefs.ToolbarFeatureIds
import com.example.keyboard.model.KeyboardLayoutSpec
import com.example.keyboard.model.KeyboardLayouts
import com.example.keyboard.model.KeyboardThemeSpec
import com.example.keyboard.model.KeyboardThemes
import com.example.keyboard.voice.VoiceInputState
import kotlin.math.roundToInt

internal fun toolbarFeatureIcon(featureId: String): ImageVector = when (featureId) {
    ToolbarFeatureIds.KEYS -> Icons.Filled.Keyboard
    ToolbarFeatureIds.TEXT_EDIT -> Icons.Filled.OpenWith
    ToolbarFeatureIds.TRANSLATE -> Icons.Filled.Translate
    ToolbarFeatureIds.EMOJI -> Icons.Filled.EmojiEmotions
    ToolbarFeatureIds.MIXER -> Icons.Filled.AutoAwesome
    ToolbarFeatureIds.CLIPBOARD -> Icons.Filled.ContentPaste
    ToolbarFeatureIds.REWRITE -> Icons.Filled.AutoFixHigh
    ToolbarFeatureIds.NUMPAD -> Icons.Filled.Dialpad
    ToolbarFeatureIds.LAYOUTS -> Icons.Filled.Language
    ToolbarFeatureIds.THEMES -> Icons.Filled.Palette
    ToolbarFeatureIds.VOICE -> Icons.Filled.Mic
    else -> Icons.Filled.GridView
}

internal fun toolbarFeaturePanel(featureId: String): KeyboardPanel = when (featureId) {
    ToolbarFeatureIds.KEYS -> KeyboardPanel.KEYS
    ToolbarFeatureIds.TEXT_EDIT -> KeyboardPanel.TEXT_EDIT
    ToolbarFeatureIds.TRANSLATE -> KeyboardPanel.TRANSLATE
    ToolbarFeatureIds.EMOJI -> KeyboardPanel.EMOJI
    ToolbarFeatureIds.MIXER -> KeyboardPanel.MIXER
    ToolbarFeatureIds.CLIPBOARD -> KeyboardPanel.CLIPBOARD
    ToolbarFeatureIds.REWRITE -> KeyboardPanel.REWRITE
    ToolbarFeatureIds.NUMPAD -> KeyboardPanel.NUMPAD
    ToolbarFeatureIds.LAYOUTS -> KeyboardPanel.LAYOUTS
    ToolbarFeatureIds.THEMES -> KeyboardPanel.THEMES
    ToolbarFeatureIds.VOICE -> KeyboardPanel.VOICE
    else -> KeyboardPanel.KEYS
}

@Composable
fun VoiceBoardPanel(
    theme: KeyboardThemeSpec,
    voiceState: VoiceInputState,
    onRetry: () -> Unit,
    onStopAndReturn: () -> Unit
) {
    val rms = (voiceState as? VoiceInputState.Listening)?.rmsDb ?: 0f
    val normalizedScale by animateFloatAsState(
        targetValue = 1f + (rms.coerceIn(0f, 12f) / 18f),
        animationSpec = spring(stiffness = 380f),
        label = "voice_rms"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(theme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = when (voiceState) {
                is VoiceInputState.Listening -> "Listening... Speak clearly"
                is VoiceInputState.Error -> "Voice Input"
                VoiceInputState.Idle -> "Tap microphone to dictate"
            },
            color = theme.keySubText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(92.dp)
        ) {
            if (voiceState is VoiceInputState.Listening) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(normalizedScale)
                        .clip(CircleShape)
                        .background(theme.accent.copy(alpha = 0.22f))
                )
            }
            Surface(
                color = if (voiceState is VoiceInputState.Listening) theme.accent else theme.keyBackground,
                shape = CircleShape,
                border = BorderStroke(2.dp, theme.accent),
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (voiceState is VoiceInputState.Listening) onStopAndReturn()
                        else onRetry()
                    }
                    .testTag("voice_mic_action")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (voiceState is VoiceInputState.Listening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Voice toggle",
                        tint = if (voiceState is VoiceInputState.Listening) theme.onAccent else theme.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        when (voiceState) {
            is VoiceInputState.Listening -> {
                Text(
                    text = voiceState.partialText.ifEmpty { "Waiting for speech..." },
                    color = theme.keyText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            is VoiceInputState.Error -> {
                Text(
                    text = voiceState.message,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
            VoiceInputState.Idle -> {
                Spacer(Modifier.height(16.dp))
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = theme.keySpecialBackground,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onStopAndReturn() }
            ) {
                Text(
                    text = "Back to Keys",
                    color = theme.keyText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            if (voiceState is VoiceInputState.Error) {
                Surface(
                    color = theme.accent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onRetry() }
                ) {
                    Text(
                        text = if (voiceState.needsPermission) "Grant Mic" else "Try Again",
                        color = theme.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickLayoutPanel(
    theme: KeyboardThemeSpec,
    activeLayoutId: String,
    customLayouts: List<CustomLayoutEntity>,
    onSelectLayout: (String) -> Unit
) {
    val allLayouts = KeyboardLayouts.presets + customLayouts.map { KeyboardLayouts.fromCustomEntity(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(theme.background)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Key Order & Language Layout",
            color = theme.keySubText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allLayouts) { spec ->
                val selected = spec.id == activeLayoutId
                Surface(
                    color = if (selected) theme.accent.copy(alpha = 0.2f) else theme.keyBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 0.8.dp,
                        color = if (selected) theme.accent else theme.keyBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectLayout(spec.id) }
                        .testTag("quick_layout_${spec.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.name,
                                color = theme.keyText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = spec.rows.firstOrNull()?.take(6)?.joinToString(" ")?.uppercase() ?: "",
                                color = theme.keySubText,
                                fontSize = 11.sp
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Active layout",
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickThemePanel(
    theme: KeyboardThemeSpec,
    settings: KeyboardSettings,
    onSelectTheme: (String) -> Unit,
    onAdjustHeight: (Float) -> Unit,
    onAdjustHorizontalGap: (Float) -> Unit,
    onAdjustVerticalGap: (Float) -> Unit,
    onToggleOneHanded: () -> Unit,
    onResetSizing: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(252.dp)
            .background(theme.background)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Quick Height & Button Spacing Strip
        Surface(
            color = theme.surfaceBar,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, theme.keyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickStepperControl(
                    label = "Height ${(settings.keyboardHeightScale * 100).roundToInt()}%",
                    theme = theme,
                    minusTag = "quick_height_minus",
                    plusTag = "quick_height_plus",
                    onMinus = { onAdjustHeight(-0.05f) },
                    onPlus = { onAdjustHeight(0.05f) }
                )
                QuickStepperControl(
                    label = "Gap ${settings.horizontalKeyGapDp.roundToInt()}/${settings.verticalKeyGapDp.roundToInt()}dp",
                    theme = theme,
                    minusTag = "quick_gap_minus",
                    plusTag = "quick_gap_plus",
                    onMinus = {
                        onAdjustHorizontalGap(-0.5f)
                        onAdjustVerticalGap(-1f)
                    },
                    onPlus = {
                        onAdjustHorizontalGap(0.5f)
                        onAdjustVerticalGap(1f)
                    }
                )
                Surface(
                    color = if (settings.oneHandedMode != OneHandedMode.OFF) theme.accent else theme.keySpecialBackground,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onToggleOneHanded() }
                        .testTag("quick_one_handed_toggle")
                ) {
                    Text(
                        text = if (settings.oneHandedMode == OneHandedMode.OFF) "1-Hand" else "1H:${settings.oneHandedMode.name.take(1)}",
                        color = if (settings.oneHandedMode != OneHandedMode.OFF) theme.onAccent else theme.keyText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = theme.keySpecialBackground,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onResetSizing() }
                        .testTag("quick_sizing_reset")
                ) {
                    Text(
                        text = "Reset",
                        color = theme.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Text(
            text = "Keyboard Theme",
            color = theme.keySubText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(KeyboardThemes.presets) { preset ->
                val selected = preset.id == settings.activeThemeId
                Surface(
                    color = preset.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) preset.accent else preset.keyBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTheme(preset.id) }
                        .testTag("quick_theme_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(preset.accent)
                                .border(1.dp, preset.keyText.copy(alpha = 0.4f), CircleShape)
                        )
                        Text(
                            text = preset.name,
                            color = preset.keyText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Active theme",
                                tint = preset.accent,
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
private fun QuickStepperControl(
    label: String,
    theme: KeyboardThemeSpec,
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = theme.keyBackground,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable { onMinus() }
                .testTag(minusTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("-", color = theme.keyText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = label,
            color = theme.keyText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Surface(
            color = theme.keyBackground,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable { onPlus() }
                .testTag(plusTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("+", color = theme.keyText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FeatureHubPanel(
    theme: KeyboardThemeSpec,
    settings: KeyboardSettings,
    layout: KeyboardLayoutSpec,
    onSelectPanel: (KeyboardPanel) -> Unit,
    onToggleOneHanded: () -> Unit,
    onToggleToolbarFeature: (String) -> Unit,
    onMoveToolbarFeature: (String, Int) -> Unit,
    onResetToolbar: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    var selectedEditId by remember { mutableStateOf<String?>(null) }

    val orderedIds = settings.toolbarFeatureOrder
    val pinnedOrdered = orderedIds.filter { it in settings.enabledToolbarFeatures }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .background(theme.background)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header Row: Title + Layout Badge + Reset (in edit) + Edit Bar Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (editMode) "Customize Top Bar" else "Keyboard Tools",
                    color = theme.keyText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = theme.keyBackground,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onSelectPanel(KeyboardPanel.LAYOUTS) }
                ) {
                    Text(
                        text = layout.badge,
                        color = theme.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (editMode) {
                    Surface(
                        color = theme.keySpecialBackground,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onResetToolbar()
                                selectedEditId = null
                            }
                            .testTag("hub_reset_toolbar")
                    ) {
                        Text(
                            text = "Reset",
                            color = theme.keySubText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                Surface(
                    color = if (editMode) theme.accent else theme.keySpecialBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = if (editMode) null else BorderStroke(0.8.dp, theme.accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            editMode = !editMode
                            selectedEditId = null
                        }
                        .testTag("hub_edit_toolbar_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (editMode) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = if (editMode) "Done editing top bar" else "Edit top bar",
                            tint = if (editMode) theme.onAccent else theme.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (editMode) "Done" else "Edit Bar",
                            color = if (editMode) theme.onAccent else theme.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (editMode) {
            // Live Top Bar Preview with Equal Spacing — tap any pinned icon to reorder or unpin
            Surface(
                color = theme.surfaceBar,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = "Hub pinned",
                            tint = theme.keySubText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    pinnedOrdered.forEach { id ->
                        val isSelected = selectedEditId == id
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) theme.accent else theme.keyBackground)
                                    .clickable {
                                        selectedEditId = if (isSelected) null else id
                                    }
                                    .testTag("hub_preview_$id"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = toolbarFeatureIcon(id),
                                    contentDescription = ToolbarFeatureIds.labelFor(id),
                                    tint = if (isSelected) theme.onAccent else theme.keyText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Reorder Strip for Selected Pinned Button
            val activeId = selectedEditId?.takeIf { it in settings.enabledToolbarFeatures }
            if (activeId != null) {
                val idx = orderedIds.indexOf(activeId)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ToolbarFeatureIds.labelFor(activeId),
                        color = theme.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = theme.keyBackground,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = idx > 0) { onMoveToolbarFeature(activeId, -1) }
                            .testTag("hub_move_left_$activeId")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Move left",
                                tint = if (idx > 0) theme.keyText else theme.keySubText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Left",
                                color = if (idx > 0) theme.keyText else theme.keySubText,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Surface(
                        color = theme.keyBackground,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = idx < orderedIds.lastIndex) { onMoveToolbarFeature(activeId, 1) }
                            .testTag("hub_move_right_$activeId")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Right",
                                color = if (idx < orderedIds.lastIndex) theme.keyText else theme.keySubText,
                                fontSize = 11.sp
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Move right",
                                tint = if (idx < orderedIds.lastIndex) theme.keyText else theme.keySubText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (pinnedOrdered.size > 1) {
                        Surface(
                            color = theme.keySpecialBackground,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onToggleToolbarFeature(activeId)
                                    selectedEditId = null
                                }
                                .testTag("hub_unpin_$activeId")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove from top bar",
                                tint = theme.keyText,
                                modifier = Modifier
                                    .padding(5.dp)
                                    .size(14.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Tap a top icon above to reorder left/right, or tap tiles below to pin/unpin:",
                    color = theme.keySubText,
                    fontSize = 11.sp
                )
            }

            // Pin / Unpin Tools Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(orderedIds) { id ->
                    val pinned = id in settings.enabledToolbarFeatures
                    Surface(
                        color = if (pinned) theme.accent.copy(alpha = 0.18f) else theme.keyBackground,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (pinned) 1.4.dp else 0.8.dp,
                            color = if (pinned) theme.accent else theme.keyBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onToggleToolbarFeature(id)
                                if (!pinned) selectedEditId = id
                            }
                            .testTag("hub_pin_toggle_$id")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Icon(
                                    imageVector = toolbarFeatureIcon(id),
                                    contentDescription = ToolbarFeatureIds.labelFor(id),
                                    tint = if (pinned) theme.accent else theme.keySubText,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.Center)
                                )
                                Icon(
                                    imageVector = if (pinned) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = if (pinned) theme.accent else theme.keySubText,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }
                            Text(
                                text = ToolbarFeatureIds.labelFor(id),
                                color = theme.keyText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            // Normal Gboard-style 4-square Tools Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(orderedIds) { id ->
                    val isPinned = id in settings.enabledToolbarFeatures
                    Surface(
                        color = theme.keyBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, theme.keyBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPanel(toolbarFeaturePanel(id)) }
                            .testTag("hub_launch_$id")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.accent.copy(alpha = if (isPinned) 0.16f else 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = toolbarFeatureIcon(id),
                                    contentDescription = ToolbarFeatureIds.labelFor(id),
                                    tint = theme.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = ToolbarFeatureIds.labelFor(id),
                                color = theme.keyText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // One-Handed quick toggle tile
                item {
                    val isOneHanded = settings.oneHandedMode != OneHandedMode.OFF
                    Surface(
                        color = if (isOneHanded) theme.accent.copy(alpha = 0.2f) else theme.keyBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            0.9.dp,
                            if (isOneHanded) theme.accent else theme.keyBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onToggleOneHanded()
                                onSelectPanel(KeyboardPanel.KEYS)
                            }
                            .testTag("hub_one_handed_tile")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.accent.copy(alpha = if (isOneHanded) 0.28f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhoneAndroid,
                                    contentDescription = "Toggle one-handed mode",
                                    tint = theme.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = if (isOneHanded) "Full Width" else "One-Handed",
                                color = if (isOneHanded) theme.accent else theme.keyText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Edit Top Bar tile
                item {
                    Surface(
                        color = theme.keySpecialBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, theme.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { editMode = true }
                            .testTag("hub_customize_tile")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit top bar",
                                    tint = theme.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "Edit Bar",
                                color = theme.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
