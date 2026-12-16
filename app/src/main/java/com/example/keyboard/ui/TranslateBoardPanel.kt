package com.example.keyboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.PrismAiRepository
import com.example.data.ai.TranslationUiState
import com.example.keyboard.model.KeyboardThemeSpec

@Composable
fun TranslateBoardPanel(
    theme: KeyboardThemeSpec,
    sourceLang: String,
    targetLang: String,
    draftText: String,
    typingToTranslator: Boolean,
    liveSyncToEditor: Boolean,
    translationState: TranslationUiState,
    onSelectSourceLang: (String) -> Unit,
    onSelectTargetLang: (String) -> Unit,
    onSwapLanguages: () -> Unit,
    onToggleTypingToTranslator: () -> Unit,
    onToggleLiveSync: () -> Unit,
    onClearDraft: () -> Unit,
    onGrabEditorText: () -> Unit,
    onCommitAndNext: () -> Unit,
    onInsertResult: (Boolean) -> Unit,
    onClosePanel: () -> Unit
) {
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.surfaceBar)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Language Selector Bar + Live Sync Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                LanguageChip(
                    label = sourceLang,
                    selected = showSourceMenu,
                    theme = theme,
                    onClick = {
                        showSourceMenu = !showSourceMenu
                        if (showSourceMenu) showTargetMenu = false
                    },
                    modifier = Modifier.testTag("translate_source_lang")
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.keyBackground)
                    .clickable {
                        showSourceMenu = false
                        showTargetMenu = false
                        onSwapLanguages()
                    }
                    .testTag("translate_swap_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = "Swap languages",
                    tint = theme.accent,
                    modifier = Modifier.size(17.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                LanguageChip(
                    label = targetLang,
                    selected = showTargetMenu,
                    theme = theme,
                    onClick = {
                        showTargetMenu = !showTargetMenu
                        if (showTargetMenu) showSourceMenu = false
                    },
                    modifier = Modifier.testTag("translate_target_lang")
                )
            }

            // Live Auto-Write to Original Text Box toggle pill
            Surface(
                color = if (liveSyncToEditor) theme.accent.copy(alpha = 0.2f) else theme.keyBackground,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    0.9.dp,
                    if (liveSyncToEditor) theme.accent else theme.keyBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleLiveSync() }
                    .testTag("translate_live_sync_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (liveSyncToEditor) theme.accent else theme.keySubText)
                    )
                    Text(
                        text = "Live",
                        color = if (liveSyncToEditor) theme.accent else theme.keySubText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = onClosePanel,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close translator",
                    tint = theme.keySubText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Inline Language Picker Strip (safe inside IME window without Popup WindowManager tokens)
        AnimatedVisibility(visible = showSourceMenu || showTargetMenu) {
            val isSource = showSourceMenu
            val activeLang = if (isSource) sourceLang else targetLang
            val langs = if (isSource) {
                PrismAiRepository.supportedLanguages
            } else {
                PrismAiRepository.supportedLanguages.filter { it != "Auto-detect" }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                langs.forEach { lang ->
                    val selected = lang == activeLang
                    Surface(
                        color = if (selected) theme.accent else theme.keyBackground,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, if (selected) theme.accent else theme.keyBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (isSource) {
                                    onSelectSourceLang(lang)
                                    showSourceMenu = false
                                } else {
                                    onSelectTargetLang(lang)
                                    showTargetMenu = false
                                }
                            }
                    ) {
                        Text(
                            text = lang,
                            color = if (selected) theme.onAccent else theme.keyText,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Live Translation Input Box (automatically translates every keystroke to original text box!)
        Surface(
            color = theme.keyBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                1.dp,
                if (typingToTranslator) theme.accent else theme.keyBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleTypingToTranslator() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = draftText.ifEmpty {
                        if (liveSyncToEditor) "Type below — translates live into your text box..."
                        else "Type below to translate..."
                    },
                    color = if (draftText.isEmpty()) theme.keySubText else theme.keyText,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (draftText.isNotEmpty()) {
                    Text(
                        text = "Clear",
                        color = theme.keySubText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onClearDraft() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    color = theme.keySpecialBackground,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onGrabEditorText() }
                        .testTag("translate_grab_text")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentPasteGo,
                            contentDescription = "Grab text",
                            tint = theme.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Grab",
                            color = theme.keyText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (draftText.isNotEmpty() && liveSyncToEditor) {
                    Spacer(Modifier.width(5.dp))
                    Surface(
                        color = theme.accent,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { onCommitAndNext() }
                            .testTag("translate_done_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Done translating phrase",
                                tint = theme.onAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Done",
                                color = theme.onAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Live Streaming Output Status & Preview
        when (translationState) {
            TranslationUiState.Idle -> Unit
            TranslationUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = theme.accent
                    )
                    Text(
                        text = if (liveSyncToEditor) "Live translating to $targetLang..." else "Translating to $targetLang...",
                        color = theme.keySubText,
                        fontSize = 11.sp
                    )
                }
            }
            is TranslationUiState.Streaming, is TranslationUiState.Success -> {
                val output = when (translationState) {
                    is TranslationUiState.Streaming -> translationState.text
                    is TranslationUiState.Success -> translationState.text
                    else -> ""
                }
                Surface(
                    color = theme.accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (liveSyncToEditor) "→ $output" else output,
                            color = theme.keyText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!liveSyncToEditor) {
                            Surface(
                                color = theme.accent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onInsertResult(false) }
                                    .testTag("translate_insert_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Insert",
                                        color = theme.onAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Insert translation",
                                        tint = theme.onAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is TranslationUiState.Error -> {
                Surface(
                    color = Color(0xFFEF4444).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = translationState.message,
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(
    label: String,
    theme: KeyboardThemeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    Surface(
        color = if (selected) theme.accent.copy(alpha = 0.2f) else theme.keyBackground,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) theme.accent else theme.keyBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) theme.accent else theme.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
