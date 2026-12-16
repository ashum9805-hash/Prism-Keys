package com.example.keyboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.ContextAiState
import com.example.data.prefs.ToolbarFeatureIds
import com.example.keyboard.model.SuggestionCandidate

@Composable
fun PrismKeyboardView(
    controller: KeyboardSessionController,
    modifier: Modifier = Modifier
) {
    val data by controller.panelData.collectAsStateWithLifecycle()
    val activePanel by controller.activePanel.collectAsStateWithLifecycle()
    val shiftMode by controller.shiftMode.collectAsStateWithLifecycle()
    val keyPage by controller.keyPage.collectAsStateWithLifecycle()
    val suggestions by controller.suggestions.collectAsStateWithLifecycle()
    val currentWord by controller.currentWord.collectAsStateWithLifecycle()
    val lastAutoOriginal by controller.lastAutoCorrectedOriginal.collectAsStateWithLifecycle()
    val aiContextState by controller.aiContextState.collectAsStateWithLifecycle()
    val translateDraft by controller.translateDraft.collectAsStateWithLifecycle()
    val typingToTranslator by controller.translateToDraft.collectAsStateWithLifecycle()
    val liveSyncToEditor by controller.liveSyncToEditor.collectAsStateWithLifecycle()
    val translationState by controller.translationState.collectAsStateWithLifecycle()
    val mixerState by controller.mixerState.collectAsStateWithLifecycle()
    val mixerPreviewState by controller.mixerPreviewState.collectAsStateWithLifecycle()
    val voiceState by controller.voiceController.state.collectAsStateWithLifecycle()
    val statusBanner by controller.statusBanner.collectAsStateWithLifecycle()
    val textSelectMode by controller.textSelectMode.collectAsStateWithLifecycle()
    val mathResultHint by controller.mathResultHint.collectAsStateWithLifecycle()
    val rewriteTone by controller.rewriteTone.collectAsStateWithLifecycle()
    val rewriteSourceText by controller.rewriteSourceText.collectAsStateWithLifecycle()
    val rewriteState by controller.rewriteState.collectAsStateWithLifecycle()
    val backspaceSwipeCount by controller.backspaceSwipeWordCount.collectAsStateWithLifecycle()

    val theme = data.theme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(theme.background)
            .padding(bottom = data.settings.keyboardBottomPaddingDp.coerceIn(0f, 28f).dp)
    ) {
        // 1. Top Feature Utility Strip — 4-square Hub on top-left + equally spaced buttons across full width
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.surfaceBar)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ToolbarTabButton(
                    icon = Icons.Filled.GridView,
                    contentDesc = stringResource(R.string.cd_hub_tab),
                    selected = activePanel == KeyboardPanel.HUB,
                    accent = theme.accent,
                    onAccent = theme.onAccent,
                    inactiveTint = theme.keyText,
                    tag = "kbd_tab_hub",
                    onClick = {
                        controller.selectPanel(
                            if (activePanel == KeyboardPanel.HUB) KeyboardPanel.KEYS
                            else KeyboardPanel.HUB
                        )
                    }
                )
            }

            val pinnedFeatures = data.settings.toolbarFeatureOrder
                .filter { it in data.settings.enabledToolbarFeatures }

            pinnedFeatures.forEach { featureId ->
                val targetPanel = toolbarFeaturePanel(featureId)
                val isSelected = activePanel == targetPanel
                val descRes = when (featureId) {
                    ToolbarFeatureIds.KEYS -> R.string.cd_keys_tab
                    ToolbarFeatureIds.TEXT_EDIT -> R.string.cd_text_edit_tab
                    ToolbarFeatureIds.TRANSLATE -> R.string.cd_translate_tab
                    ToolbarFeatureIds.EMOJI -> R.string.cd_emoji_tab
                    ToolbarFeatureIds.MIXER -> R.string.cd_mixer_tab
                    ToolbarFeatureIds.CLIPBOARD -> R.string.cd_clipboard_tab
                    ToolbarFeatureIds.REWRITE -> R.string.cd_rewrite_tab
                    ToolbarFeatureIds.NUMPAD -> R.string.cd_numpad_tab
                    ToolbarFeatureIds.LAYOUTS -> R.string.cd_layouts_tab
                    ToolbarFeatureIds.THEMES -> R.string.cd_themes_tab
                    ToolbarFeatureIds.VOICE -> R.string.cd_voice_input
                    else -> R.string.cd_hub_tab
                }
                val tag = "kbd_tab_${featureId.lowercase()}"

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    ToolbarTabButton(
                        icon = toolbarFeatureIcon(featureId),
                        contentDesc = stringResource(descRes),
                        selected = isSelected,
                        accent = theme.accent,
                        onAccent = theme.onAccent,
                        inactiveTint = if (featureId == ToolbarFeatureIds.VOICE) theme.accent else theme.keySubText,
                        tag = tag,
                        onClick = {
                            if (featureId == ToolbarFeatureIds.VOICE) {
                                if (activePanel == KeyboardPanel.VOICE) controller.stopVoiceInput()
                                else controller.selectPanel(KeyboardPanel.VOICE)
                            } else if (featureId == ToolbarFeatureIds.KEYS) {
                                controller.selectPanel(KeyboardPanel.KEYS)
                            } else {
                                controller.selectPanel(
                                    if (activePanel == targetPanel) KeyboardPanel.KEYS else targetPanel
                                )
                            }
                        }
                    )
                }
            }
        }

        // Optional Status Toast Banner (e.g., Saved word / Saved mix)
        AnimatedVisibility(visible = statusBanner != null) {
            statusBanner?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(theme.accent.copy(alpha = 0.16f))
                        .clickable { controller.dismissBanner() }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = msg,
                        color = theme.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. Suggestion & Context-Aware Prediction Strip (spread evenly across full horizontal width)
        if (data.settings.showSuggestionStrip &&
            (activePanel == KeyboardPanel.KEYS || activePanel == KeyboardPanel.TRANSLATE)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.surfaceBar)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // AI Context Predict Trigger
                if (data.settings.showAiButtonInStrip) {
                    Surface(
                        color = theme.accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, theme.accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { controller.triggerAiContextPredictions() }
                            .testTag("kbd_ai_predict_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (aiContextState is ContextAiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.6.dp,
                                    color = theme.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = stringResource(R.string.cd_ai_predict),
                                    tint = theme.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "AI",
                                color = theme.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Undo autocorrect pill if applicable
                lastAutoOriginal?.let { original ->
                    Surface(
                        color = theme.keySpecialBackground,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, theme.keyBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { controller.onBackspacePressed() }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Undo \"$original\"",
                                color = theme.keySubText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // "+ Add" to Personal Dictionary pill when typing an unknown word
                if (controller.isCurrentWordUnknown()) {
                    Surface(
                        color = theme.keyBackground,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, theme.accent),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { controller.addCurrentWordToDictionary() }
                            .testTag("kbd_add_word_pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add to dictionary",
                                tint = theme.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = currentWord,
                                color = theme.keyText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Inline Math Evaluator chip when typing an arithmetic expression
                mathResultHint?.let { (_, evalResult) ->
                    Surface(
                        color = theme.accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.9.dp, theme.accent),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { controller.applyMathEvaluation() }
                            .testTag("kbd_math_eval_pill")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "= $evalResult",
                                color = theme.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Render AI Context Predictions if ready, else fast local predictions/autocorrect
                val activeCandidates: List<SuggestionCandidate> = when (val ai = aiContextState) {
                    is ContextAiState.Ready -> ai.suggestions.map {
                        SuggestionCandidate(text = it, isAiContext = true)
                    }
                    else -> suggestions
                }

                val extraSlotCount = (if (lastAutoOriginal != null) 1 else 0) +
                    (if (controller.isCurrentWordUnknown()) 1 else 0) +
                    (if (mathResultHint != null) 1 else 0) +
                    (if (aiContextState is ContextAiState.Error) 1 else 0)
                val maxCandidates = (4 - extraSlotCount).coerceAtLeast(1)

                activeCandidates.take(maxCandidates).forEach { cand ->
                    val pillColor = when {
                        cand.isAutocorrect -> theme.accent.copy(alpha = 0.24f)
                        cand.isAiContext -> theme.accent.copy(alpha = 0.16f)
                        cand.isPersonal -> theme.keyBackground
                        else -> theme.keyBackground
                    }
                    Surface(
                        color = pillColor,
                        shape = RoundedCornerShape(9.dp),
                        border = if (cand.isPersonal || cand.isAutocorrect) {
                            BorderStroke(0.8.dp, theme.accent.copy(alpha = 0.55f))
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { controller.onSuggestionSelected(cand) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (cand.isShortcutExpansion) "⚡ ${cand.text}" else cand.text,
                                color = theme.keyText,
                                fontSize = 13.sp,
                                fontWeight = if (cand.isAutocorrect || cand.isAiContext) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (aiContextState is ContextAiState.Error) {
                    Text(
                        text = (aiContextState as ContextAiState.Error).message,
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. In-Keyboard Translation Section (keeps keys below so user can type directly inside!)
        if (activePanel == KeyboardPanel.TRANSLATE) {
            TranslateBoardPanel(
                theme = theme,
                sourceLang = data.settings.translateSourceLang,
                targetLang = data.settings.translateTargetLang,
                draftText = translateDraft,
                typingToTranslator = typingToTranslator,
                liveSyncToEditor = liveSyncToEditor,
                translationState = translationState,
                onSelectSourceLang = controller::setSourceLanguage,
                onSelectTargetLang = controller::setTargetLanguage,
                onSwapLanguages = controller::swapTranslationLanguages,
                onToggleTypingToTranslator = { controller.setTranslateToDraft(!typingToTranslator) },
                onToggleLiveSync = controller::toggleLiveSyncToEditor,
                onClearDraft = { controller.updateTranslateDraft("") },
                onGrabEditorText = controller::grabEditorTextForTranslation,
                onCommitAndNext = controller::commitLiveTranslationAndStartFresh,
                onInsertResult = controller::insertTranslationResult,
                onClosePanel = { controller.selectPanel(KeyboardPanel.KEYS) }
            )
        }

        // 4. Main Panel Body
        when (activePanel) {
            KeyboardPanel.KEYS, KeyboardPanel.TRANSLATE -> {
                KeysBoardPanel(
                    layout = data.layout,
                    theme = theme,
                    settings = data.settings,
                    shiftMode = shiftMode,
                    keyPage = keyPage,
                    onUpdateKeyCenters = controller::updateKeyCenters,
                    onKeyPress = controller::onKeyPressed,
                    onShiftPress = controller::toggleShift,
                    onBackspacePress = controller::onBackspacePressed,
                    onBackspaceWordDelete = controller::onBackspaceWordDelete,
                    backspaceSwipeCount = backspaceSwipeCount,
                    onBackspaceRangeStart = controller::startBackspaceRangeDelete,
                    onBackspaceRangeTarget = controller::updateBackspaceRangeTarget,
                    onBackspaceRangeFinish = controller::finishBackspaceRangeDelete,
                    onSymbolToggle = controller::toggleSymbolPage,
                    onExtendedSymbolToggle = controller::toggleExtendedSymbols,
                    onSpacePress = controller::onSpacePressed,
                    onEnterPress = controller::onEnterPressed,
                    onCursorSwipe = controller::onCursorSwipe,
                    onEmojiQuickOpen = { controller.selectPanel(KeyboardPanel.EMOJI) },
                    onVoiceQuickOpen = { controller.selectPanel(KeyboardPanel.VOICE) },
                    onExitOneHanded = { controller.setOneHandedMode(com.example.data.prefs.OneHandedMode.OFF) },
                    onFlipOneHanded = controller::flipOneHandedSide,
                    onOpenQuickResize = { controller.selectPanel(KeyboardPanel.THEMES) },
                    onGestureComplete = controller::onGestureTraceCompleted,
                    onSwitchIme = if (controller.canSwitchSystemKeyboard()) {
                        { controller.switchSystemKeyboard() }
                    } else null
                )
            }

            KeyboardPanel.HUB -> {
                FeatureHubPanel(
                    theme = theme,
                    settings = data.settings,
                    layout = data.layout,
                    onSelectPanel = controller::selectPanel,
                    onToggleOneHanded = controller::toggleOneHandedMode,
                    onToggleToolbarFeature = controller::toggleToolbarFeature,
                    onMoveToolbarFeature = controller::moveToolbarFeature,
                    onResetToolbar = controller::resetToolbarDefaults
                )
            }

            KeyboardPanel.TEXT_EDIT -> {
                TextEditBoardPanel(
                    theme = theme,
                    hapticEnabled = data.settings.hapticFeedback,
                    selectMode = textSelectMode,
                    onMoveStep = controller::textEditMoveStep,
                    onMoveVertical = controller::textEditMoveVertical,
                    onMoveWord = controller::textEditMoveWord,
                    onLineEdge = controller::textEditLineEdge,
                    onToggleSelect = controller::toggleTextSelectMode,
                    onSelectAll = controller::textEditSelectAll,
                    onCut = controller::textEditCut,
                    onCopy = controller::textEditCopy,
                    onPaste = controller::textEditPasteLatest,
                    onBackspace = controller::onBackspacePressed,
                    onReturnToKeys = { controller.selectPanel(KeyboardPanel.KEYS) }
                )
            }

            KeyboardPanel.NUMPAD -> {
                NumberPadPanel(
                    theme = theme,
                    hapticEnabled = data.settings.hapticFeedback,
                    mathResultHint = mathResultHint,
                    onKeyPress = controller::onKeyPressed,
                    onApplyMath = controller::applyMathEvaluation,
                    onSpace = controller::onSpacePressed,
                    onBackspace = controller::onBackspacePressed,
                    onEnter = controller::onEnterPressed,
                    onReturnToKeys = { controller.selectPanel(KeyboardPanel.KEYS) }
                )
            }

            KeyboardPanel.REWRITE -> {
                RewriteBoardPanel(
                    theme = theme,
                    sourceText = rewriteSourceText,
                    selectedTone = rewriteTone,
                    rewriteState = rewriteState,
                    onSelectTone = controller::selectRewriteTone,
                    onRefreshSource = controller::prepareRewriteFromEditor,
                    onApplyResult = controller::applyRewriteResult,
                    onClosePanel = { controller.selectPanel(KeyboardPanel.KEYS) }
                )
            }

            KeyboardPanel.EMOJI -> {
                EmojiBoardPanel(
                    theme = theme,
                    recentEmojis = data.settings.recentEmojis,
                    onEmojiTap = controller::commitEmoji,
                    onBackspace = controller::onBackspacePressed,
                    onOpenMixer = { controller.selectPanel(KeyboardPanel.MIXER) },
                    onReturnToKeys = { controller.selectPanel(KeyboardPanel.KEYS) }
                )
            }

            KeyboardPanel.MIXER -> {
                EmojiMixerBoardPanel(
                    theme = theme,
                    mixerState = mixerState,
                    previewState = mixerPreviewState,
                    savedMixes = data.savedMixes,
                    onUpdateMixer = controller::updateMixerState,
                    onApplySavedMix = controller::applySavedMix,
                    onRandomizeMix = controller::randomizeKitchenMix,
                    onGenerateAiFusion = controller::generateAiEmojiFusion,
                    onRetryKitchenMix = controller::resolveCurrentEmojiMix,
                    onSendAsSticker = controller::sendMixAsSticker,
                    onSaveMix = controller::saveCurrentMix,
                    onReturnToKeys = { controller.selectPanel(KeyboardPanel.KEYS) }
                )
            }

            KeyboardPanel.CLIPBOARD -> {
                ClipboardBoardPanel(
                    theme = theme,
                    clips = data.clipboardClips,
                    onPasteClip = controller::pasteClip,
                    onCopyField = { controller.copyFromCurrentInput(pinImmediately = false) },
                    onTogglePin = controller::toggleClipPin,
                    onDeleteClip = controller::deleteClip,
                    onClearUnpinned = controller::clearUnpinnedClips,
                    onReturnToKeys = { controller.selectPanel(KeyboardPanel.KEYS) }
                )
            }

            KeyboardPanel.VOICE -> {
                VoiceBoardPanel(
                    theme = theme,
                    voiceState = voiceState,
                    onRetry = controller::startVoiceInput,
                    onStopAndReturn = controller::stopVoiceInput
                )
            }

            KeyboardPanel.LAYOUTS -> {
                QuickLayoutPanel(
                    theme = theme,
                    activeLayoutId = data.settings.activeLayoutId,
                    customLayouts = data.customLayouts,
                    onSelectLayout = controller::selectLayout
                )
            }

            KeyboardPanel.THEMES -> {
                QuickThemePanel(
                    theme = theme,
                    settings = data.settings,
                    onSelectTheme = controller::selectTheme,
                    onAdjustHeight = controller::adjustHeightScale,
                    onAdjustHorizontalGap = controller::adjustHorizontalGap,
                    onAdjustVerticalGap = controller::adjustVerticalGap,
                    onToggleOneHanded = controller::toggleOneHandedMode,
                    onResetSizing = controller::resetSizingAndSpacing
                )
            }
        }
    }
}

@Composable
private fun ToolbarTabButton(
    icon: ImageVector,
    contentDesc: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    inactiveTint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (selected) onAccent else inactiveTint,
            modifier = Modifier.size(18.dp)
        )
    }
}
