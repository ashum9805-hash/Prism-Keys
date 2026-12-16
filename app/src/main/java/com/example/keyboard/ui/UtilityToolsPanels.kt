package com.example.keyboard.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.RewriteTone
import com.example.data.ai.RewriteUiState
import com.example.keyboard.model.KeyboardThemeSpec

@Composable
fun TextEditBoardPanel(
    theme: KeyboardThemeSpec,
    hapticEnabled: Boolean,
    selectMode: Boolean,
    onMoveStep: (Int) -> Unit,
    onMoveVertical: (Int) -> Unit,
    onMoveWord: (Int) -> Unit,
    onLineEdge: (Boolean) -> Unit,
    onToggleSelect: () -> Unit,
    onSelectAll: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onBackspace: () -> Unit,
    onReturnToKeys: () -> Unit
) {
    val view = LocalView.current
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)
    val currentOnMoveStep by rememberUpdatedState(onMoveStep)
    val currentOnMoveVertical by rememberUpdatedState(onMoveVertical)
    fun tick() {
        if (currentHapticEnabled) {
            try {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } catch (_: Throwable) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(242.dp)
            .background(theme.background)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenWith,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (selectMode) "Text Edit · Selecting" else "Text Edit & Trackpad",
                    color = if (selectMode) theme.accent else theme.keyText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                color = theme.keySpecialBackground,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        tick()
                        onReturnToKeys()
                    }
                    .testTag("text_edit_close")
            ) {
                Text(
                    text = "ABC",
                    color = theme.keyText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Main Split: Left 3x3 D-Pad / Trackpad + Right Editing Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Navigation & Trackpad Zone
            Column(
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top nav row: Line Start | Up | Line End
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditToolKey(
                        label = "|<",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_home"
                    ) {
                        tick()
                        onLineEdge(false)
                    }
                    EditIconKey(
                        icon = Icons.Filled.KeyboardArrowUp,
                        desc = "Cursor up",
                        theme = theme,
                        modifier = Modifier.weight(1.2f).fillMaxHeight(),
                        tag = "text_edit_up"
                    ) {
                        tick()
                        onMoveVertical(-1)
                    }
                    EditToolKey(
                        label = ">|",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_end"
                    ) {
                        tick()
                        onLineEdge(true)
                    }
                }

                // Middle row: Left | Drag Trackpad | Right
                var accumX by remember { mutableFloatStateOf(0f) }
                var accumY by remember { mutableFloatStateOf(0f) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.25f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditIconKey(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        desc = "Cursor left",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_left"
                    ) {
                        tick()
                        onMoveStep(-1)
                    }

                    // 2D Cursor Trackpad
                    Surface(
                        color = theme.surfaceBar,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        accumX = 0f
                                        accumY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        accumX += dragAmount.x
                                        accumY += dragAmount.y
                                        if (accumX > 22f) {
                                            tick()
                                            currentOnMoveStep(1)
                                            accumX = 0f
                                        } else if (accumX < -22f) {
                                            tick()
                                            currentOnMoveStep(-1)
                                            accumX = 0f
                                        }
                                        if (accumY > 34f) {
                                            tick()
                                            currentOnMoveVertical(1)
                                            accumY = 0f
                                        } else if (accumY < -34f) {
                                            tick()
                                            currentOnMoveVertical(-1)
                                            accumY = 0f
                                        }
                                    }
                                )
                            }
                            .testTag("text_edit_trackpad")
                    ) {
                        Column(
                            modifier = Modifier.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "SWIPE",
                                color = theme.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "PAD",
                                color = theme.keySubText,
                                fontSize = 9.sp
                            )
                        }
                    }

                    EditIconKey(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        desc = "Cursor right",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_right"
                    ) {
                        tick()
                        onMoveStep(1)
                    }
                }

                // Bottom row: Word Left | Down | Word Right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditToolKey(
                        label = "W←",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_word_left"
                    ) {
                        tick()
                        onMoveWord(-1)
                    }
                    EditIconKey(
                        icon = Icons.Filled.KeyboardArrowDown,
                        desc = "Cursor down",
                        theme = theme,
                        modifier = Modifier.weight(1.2f).fillMaxHeight(),
                        tag = "text_edit_down"
                    ) {
                        tick()
                        onMoveVertical(1)
                    }
                    EditToolKey(
                        label = "W→",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_word_right"
                    ) {
                        tick()
                        onMoveWord(1)
                    }
                }
            }

            // Right: Selection & Clipboard Actions Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditToolKey(
                        label = "Select",
                        theme = theme,
                        highlighted = selectMode,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_select_toggle"
                    ) {
                        tick()
                        onToggleSelect()
                    }
                    EditIconKey(
                        icon = Icons.Filled.SelectAll,
                        desc = "Select all",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_select_all"
                    ) {
                        tick()
                        onSelectAll()
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditIconKey(
                        icon = Icons.Filled.ContentCut,
                        desc = "Cut",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_cut"
                    ) {
                        tick()
                        onCut()
                    }
                    EditIconKey(
                        icon = Icons.Filled.ContentCopy,
                        desc = "Copy",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_copy"
                    ) {
                        tick()
                        onCopy()
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditIconKey(
                        icon = Icons.Filled.ContentPaste,
                        desc = "Paste",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_paste"
                    ) {
                        tick()
                        onPaste()
                    }
                    EditIconKey(
                        icon = Icons.AutoMirrored.Filled.Backspace,
                        desc = "Delete",
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        tag = "text_edit_backspace"
                    ) {
                        tick()
                        onBackspace()
                    }
                }
            }
        }
    }
}

@Composable
private fun EditToolKey(
    label: String,
    theme: KeyboardThemeSpec,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlighted) theme.accent else theme.keyBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, if (highlighted) theme.accent else theme.keyBorder),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (highlighted) theme.onAccent else theme.keyText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditIconKey(
    icon: ImageVector,
    desc: String,
    theme: KeyboardThemeSpec,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = theme.keySpecialBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, theme.keyBorder),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = theme.keyText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun NumberPadPanel(
    theme: KeyboardThemeSpec,
    hapticEnabled: Boolean,
    mathResultHint: Pair<String, String>?,
    onKeyPress: (String) -> Unit,
    onApplyMath: () -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onReturnToKeys: () -> Unit
) {
    val view = LocalView.current
    fun tick() {
        if (hapticEnabled) {
            try {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } catch (_: Throwable) {
            }
        }
    }

    val digitRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", ",")
    )
    val leftOps = listOf("+", "-", "*", "/")
    val rightOps = listOf("(", ")", "=", "%")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(242.dp)
            .background(theme.background)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header + Quick Calculator Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (mathResultHint != null) {
                Surface(
                    color = theme.accent.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.9.dp, theme.accent),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            tick()
                            onApplyMath()
                        }
                        .testTag("numpad_math_result")
                ) {
                    Text(
                        text = "= ${mathResultHint.second} (tap to fill)",
                        color = theme.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = "Number & Calculator Pad",
                    color = theme.keySubText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = theme.keySpecialBackground,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            tick()
                            onReturnToKeys()
                        }
                        .testTag("numpad_abc_button")
                ) {
                    Text(
                        text = "ABC",
                        color = theme.keyText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4x5 Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            digitRows.forEachIndexed { rIdx, digits ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left operator column
                    Surface(
                        color = theme.keySpecialBackground,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, theme.keyBorder),
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                tick()
                                onKeyPress(leftOps[rIdx])
                            }
                            .testTag("numpad_op_${leftOps[rIdx]}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = leftOps[rIdx],
                                color = theme.keyText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Center 3 digit keys
                    digits.forEach { d ->
                        Surface(
                            color = theme.keyBackground,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(0.8.dp, theme.keyBorder),
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    tick()
                                    onKeyPress(d)
                                }
                                .testTag("numpad_key_$d")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = d,
                                    color = theme.keyText,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Right action column
                    when (rIdx) {
                        0 -> {
                            EditIconKey(
                                icon = Icons.AutoMirrored.Filled.Backspace,
                                desc = "Backspace",
                                theme = theme,
                                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                                tag = "numpad_backspace"
                            ) {
                                tick()
                                onBackspace()
                            }
                        }
                        1 -> {
                            EditIconKey(
                                icon = Icons.Filled.SpaceBar,
                                desc = "Space",
                                theme = theme,
                                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                                tag = "numpad_space"
                            ) {
                                tick()
                                onSpace()
                            }
                        }
                        2 -> {
                            EditToolKey(
                                label = "=",
                                theme = theme,
                                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                                tag = "numpad_equals"
                            ) {
                                tick()
                                onKeyPress("=")
                            }
                        }
                        else -> {
                            Surface(
                                color = theme.accent,
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        tick()
                                        onEnter()
                                    }
                                    .testTag("numpad_enter")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                                        contentDescription = "Enter",
                                        tint = theme.onAccent,
                                        modifier = Modifier.size(19.dp)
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
fun RewriteBoardPanel(
    theme: KeyboardThemeSpec,
    sourceText: String,
    selectedTone: RewriteTone,
    rewriteState: RewriteUiState,
    onSelectTone: (RewriteTone) -> Unit,
    onRefreshSource: () -> Unit,
    onApplyResult: (Boolean) -> Unit,
    onClosePanel: () -> Unit
) {
    val resultText = when (rewriteState) {
        is RewriteUiState.Streaming -> rewriteState.text
        is RewriteUiState.Success -> rewriteState.text
        else -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(254.dp)
            .background(theme.background)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoFixHigh,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AI Rewrite & Proofread",
                    color = theme.keyText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = theme.keyBackground,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onRefreshSource() }
                        .testTag("rewrite_refresh_source")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Re-read text from field",
                        tint = theme.keyText,
                        modifier = Modifier
                            .padding(5.dp)
                            .size(15.dp)
                    )
                }
                Surface(
                    color = theme.keySpecialBackground,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onClosePanel() }
                        .testTag("rewrite_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close rewrite",
                        tint = theme.keyText,
                        modifier = Modifier
                            .padding(5.dp)
                            .size(15.dp)
                    )
                }
            }
        }

        // Tone Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RewriteTone.entries.forEach { tone ->
                val active = tone == selectedTone
                Surface(
                    color = if (active) theme.accent else theme.keyBackground,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.8.dp, if (active) theme.accent else theme.keyBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectTone(tone) }
                        .testTag("rewrite_tone_${tone.name}")
                ) {
                    Text(
                        text = tone.label,
                        color = if (active) theme.onAccent else theme.keyText,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Source & Streaming Output Box
        Surface(
            color = theme.surfaceBar,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.9.dp, theme.keyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (sourceText.isNotBlank()) {
                    Text(
                        text = "Original: $sourceText",
                        color = theme.keySubText,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (rewriteState) {
                    RewriteUiState.Idle -> {
                        Text(
                            text = if (sourceText.isBlank()) {
                                "Type or select some text in the field first, then tap Rewrite to proofread or polish."
                            } else {
                                "Pick a tone above to rewrite your text."
                            },
                            color = theme.keySubText,
                            fontSize = 12.sp
                        )
                    }
                    RewriteUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = theme.accent
                            )
                            Text(
                                text = "Polishing with ${selectedTone.label}...",
                                color = theme.keyText,
                                fontSize = 12.sp
                            )
                        }
                    }
                    is RewriteUiState.Streaming -> {
                        Text(
                            text = rewriteState.text,
                            color = theme.keyText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    is RewriteUiState.Success -> {
                        Text(
                            text = rewriteState.text,
                            color = theme.keyText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    is RewriteUiState.Error -> {
                        Text(
                            text = rewriteState.message,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Bottom Apply Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = theme.keySpecialBackground,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = resultText.isNotBlank()) { onApplyResult(false) }
                    .testTag("rewrite_insert_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Insert After",
                        color = if (resultText.isNotBlank()) theme.keyText else theme.keySubText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Surface(
                color = if (resultText.isNotBlank()) theme.accent else theme.keyBackground,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = resultText.isNotBlank()) { onApplyResult(true) }
                    .testTag("rewrite_replace_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Replace Text",
                        color = if (resultText.isNotBlank()) theme.onAccent else theme.keySubText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
