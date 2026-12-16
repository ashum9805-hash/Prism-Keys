package com.example.keyboard.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import com.example.data.ai.AiEmojiMixResult
import com.example.data.ai.ContextAiState
import com.example.data.ai.PrismAiRepository
import com.example.data.ai.RewriteTone
import com.example.data.ai.RewriteUiState
import com.example.data.ai.TranslationUiState
import com.example.data.db.BigramEntity
import com.example.data.db.ClipboardClipEntity
import com.example.data.db.CustomLayoutEntity
import com.example.data.db.PersonalWordEntity
import com.example.data.db.PrismKeysRepository
import com.example.data.db.SavedEmojiMixEntity
import com.example.data.prefs.KeyboardSettings
import com.example.data.prefs.OneHandedMode
import com.example.keyboard.emoji.EmojiCatalog
import com.example.keyboard.emoji.EmojiKitchenLookupResult
import com.example.keyboard.emoji.EmojiKitchenRepository
import com.example.keyboard.emoji.EmojiMixSource
import com.example.keyboard.emoji.EmojiMixStyle
import com.example.keyboard.emoji.EmojiMixerEngine
import com.example.keyboard.model.KeyCenter
import com.example.keyboard.model.KeyboardEngine
import com.example.keyboard.model.KeyboardLayoutSpec
import com.example.keyboard.model.KeyboardLayouts
import com.example.keyboard.model.KeyboardThemeSpec
import com.example.keyboard.model.KeyboardThemes
import com.example.keyboard.model.SuggestionCandidate
import com.example.keyboard.voice.VoiceInputController
import com.example.keyboard.voice.VoiceInputState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KeyboardPanel {
    KEYS,
    HUB,
    TEXT_EDIT,
    TRANSLATE,
    EMOJI,
    MIXER,
    CLIPBOARD,
    REWRITE,
    NUMPAD,
    VOICE,
    LAYOUTS,
    THEMES
}

enum class ShiftMode {
    OFF,
    ONCE,
    CAPS_LOCK
}

enum class KeyPage {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2
}

interface KeyboardInputBridge {
    fun commitText(text: String)
    fun setComposingText(text: String)
    fun finishComposingText()
    fun deleteBackward(count: Int = 1)
    fun getTextBeforeCursor(maxChars: Int = 120): String
    fun getSelectedOrComposingText(): String? = null
    fun moveCursorBy(delta: Int)
    fun moveCursorStep(delta: Int, select: Boolean = false) = moveCursorBy(delta)
    fun moveCursorVertical(direction: Int, select: Boolean = false) = Unit
    fun moveCursorWord(direction: Int, select: Boolean = false) = Unit
    fun moveCursorLineEdge(toEnd: Boolean, select: Boolean = false) = Unit
    fun selectAllText() = Unit
    fun cutSelection(): String? = null
    fun copySelection(): String? = null
    fun replaceTargetText(original: String, replacement: String) = commitText(replacement)
    fun performEnter()
    fun commitSticker(bitmap: Bitmap, fallbackEmoji: String, label: String)
    fun switchToNextSystemIme()
    fun canSwitchSystemIme(): Boolean
    fun requestVoicePermissionIfNeeded(): Boolean
}

sealed interface EmojiMixPreviewState {
    data class Loading(val message: String) : EmojiMixPreviewState
    data class Ready(
        val bitmap: Bitmap,
        val source: EmojiMixSource,
        val label: String
    ) : EmojiMixPreviewState
    data object NotInKitchen : EmojiMixPreviewState
    data class Error(val message: String) : EmojiMixPreviewState
}

data class EmojiMixerUiState(
    val emojiA: String = "😃",
    val emojiB: String = "🔥",
    val activeSlot: Int = 0, // 0 = A, 1 = B
    val style: EmojiMixStyle = EmojiMixStyle.FUSION,
    val auraColorHex: Long = EmojiMixerEngine.auraColors.first(),
    val scaleRatio: Float = 1.0f,
    val caption: String = "",
    val compatiblePartners: Set<String> = emptySet(),
    val indexReady: Boolean = false
)

data class KeyboardPanelData(
    val settings: KeyboardSettings = KeyboardSettings(),
    val layout: KeyboardLayoutSpec = KeyboardLayouts.presets.first(),
    val theme: KeyboardThemeSpec = KeyboardThemes.presets.first(),
    val customLayouts: List<CustomLayoutEntity> = emptyList(),
    val personalWords: List<PersonalWordEntity> = emptyList(),
    val savedMixes: List<SavedEmojiMixEntity> = emptyList(),
    val userBigrams: List<BigramEntity> = emptyList(),
    val clipboardClips: List<ClipboardClipEntity> = emptyList()
)

class KeyboardSessionController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val bridge: KeyboardInputBridge
) {
    private val repository = PrismKeysRepository.getInstance(context)
    private val systemClipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val voiceController = VoiceInputController(context)

    private data class CoreMeta(
        val settings: KeyboardSettings,
        val customLayouts: List<CustomLayoutEntity>,
        val personalWords: List<PersonalWordEntity>
    )

    private data class VaultMeta(
        val savedMixes: List<SavedEmojiMixEntity>,
        val userBigrams: List<BigramEntity>,
        val clipboardClips: List<ClipboardClipEntity>
    )

    val panelData: StateFlow<KeyboardPanelData> = combine(
        combine(repository.settings, repository.customLayouts, repository.personalWords) { settings, customLayouts, personalWords ->
            CoreMeta(settings, customLayouts, personalWords)
        },
        combine(repository.savedEmojiMixes, repository.userBigrams, repository.clipboardClips) { savedMixes, bigrams, clips ->
            VaultMeta(savedMixes, bigrams, clips)
        }
    ) { core, vault ->
        KeyboardPanelData(
            settings = core.settings,
            layout = KeyboardLayouts.resolveLayout(core.settings.activeLayoutId, core.customLayouts),
            theme = KeyboardThemes.resolve(core.settings),
            customLayouts = core.customLayouts,
            personalWords = core.personalWords,
            savedMixes = vault.savedMixes,
            userBigrams = vault.userBigrams,
            clipboardClips = vault.clipboardClips
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = KeyboardPanelData()
    )

    private val _activePanel = MutableStateFlow(KeyboardPanel.KEYS)
    val activePanel: StateFlow<KeyboardPanel> = _activePanel.asStateFlow()

    private val _shiftMode = MutableStateFlow(ShiftMode.ONCE)
    val shiftMode: StateFlow<ShiftMode> = _shiftMode.asStateFlow()

    private val _keyPage = MutableStateFlow(KeyPage.ALPHA)
    val keyPage: StateFlow<KeyPage> = _keyPage.asStateFlow()

    private val _currentWord = MutableStateFlow("")
    val currentWord: StateFlow<String> = _currentWord.asStateFlow()

    private val _lastCommittedWord = MutableStateFlow("")
    private val _lastAutoCorrectedOriginal = MutableStateFlow<String?>(null)
    val lastAutoCorrectedOriginal: StateFlow<String?> = _lastAutoCorrectedOriginal.asStateFlow()

    private val _suggestions = MutableStateFlow<List<SuggestionCandidate>>(emptyList())
    val suggestions: StateFlow<List<SuggestionCandidate>> = _suggestions.asStateFlow()

    private val _aiContextState = MutableStateFlow<ContextAiState>(ContextAiState.Idle)
    val aiContextState: StateFlow<ContextAiState> = _aiContextState.asStateFlow()

    // In-Keyboard Translator state
    private val _translateDraft = MutableStateFlow("")
    val translateDraft: StateFlow<String> = _translateDraft.asStateFlow()

    private val _translateToDraft = MutableStateFlow(false)
    val translateToDraft: StateFlow<Boolean> = _translateToDraft.asStateFlow()

    private val _liveSyncToEditor = MutableStateFlow(true)
    val liveSyncToEditor: StateFlow<Boolean> = _liveSyncToEditor.asStateFlow()

    private val _translationState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    // Emoji Mixer state
    private val _mixerState = MutableStateFlow(EmojiMixerUiState())
    val mixerState: StateFlow<EmojiMixerUiState> = _mixerState.asStateFlow()

    private val _mixerPreviewState = MutableStateFlow<EmojiMixPreviewState>(
        EmojiMixPreviewState.Loading("Loading Emoji Kitchen...")
    )
    val mixerPreviewState: StateFlow<EmojiMixPreviewState> = _mixerPreviewState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Text Editing & Selection state
    private val _textSelectMode = MutableStateFlow(false)
    val textSelectMode: StateFlow<Boolean> = _textSelectMode.asStateFlow()

    // Inline Calculator / Math hint state: (rawTrailingExpr, evaluatedResult)
    private val _mathResultHint = MutableStateFlow<Pair<String, String>?>(null)
    val mathResultHint: StateFlow<Pair<String, String>?> = _mathResultHint.asStateFlow()

    // Backspace continuous swipe range deletion state
    private val _backspaceSwipeWordCount = MutableStateFlow(0)
    val backspaceSwipeWordCount: StateFlow<Int> = _backspaceSwipeWordCount.asStateFlow()
    private val swipeDeletedChunks = mutableListOf<String>()

    // AI Rewrite & Proofread state
    private val _rewriteTone = MutableStateFlow(RewriteTone.PROOFREAD)
    val rewriteTone: StateFlow<RewriteTone> = _rewriteTone.asStateFlow()

    private val _rewriteSourceText = MutableStateFlow("")
    val rewriteSourceText: StateFlow<String> = _rewriteSourceText.asStateFlow()

    private val _rewriteState = MutableStateFlow<RewriteUiState>(RewriteUiState.Idle)
    val rewriteState: StateFlow<RewriteUiState> = _rewriteState.asStateFlow()

    private var keyCenters: Map<String, KeyCenter> = emptyMap()
    private var lastShiftTapMs = 0L
    private var lastSpaceTapMs = 0L
    private var translateJob: Job? = null
    private var rewriteJob: Job? = null
    private var aiPredictJob: Job? = null
    private var mixerJob: Job? = null
    private var voicePartialCommittedLength = 0

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncFromSystemClipboard()
    }

    init {
        refreshSuggestions()
        try {
            systemClipboard?.addPrimaryClipChangedListener(clipboardListener)
            syncFromSystemClipboard()
        } catch (_: Throwable) {
        }
        scope.launch {
            val loaded = EmojiKitchenRepository.ensureIndexLoaded(context.applicationContext)
            refreshCompatiblePartners()
            if (_activePanel.value == KeyboardPanel.MIXER || loaded) {
                resolveCurrentEmojiMix()
            }
        }
    }

    fun dispose() {
        voiceController.stopListening()
        translateJob?.cancel()
        rewriteJob?.cancel()
        aiPredictJob?.cancel()
        mixerJob?.cancel()
        try {
            systemClipboard?.removePrimaryClipChangedListener(clipboardListener)
        } catch (_: Throwable) {
        }
    }

    fun updateKeyCenters(centers: Map<String, KeyCenter>) {
        keyCenters = centers
    }

    fun selectPanel(panel: KeyboardPanel) {
        if (_activePanel.value == KeyboardPanel.VOICE && panel != KeyboardPanel.VOICE) {
            voiceController.stopListening()
        }
        if (_activePanel.value == KeyboardPanel.TRANSLATE && panel != KeyboardPanel.TRANSLATE) {
            finalizeLiveTranslationSession(clearDraft = true)
        }
        _activePanel.value = panel
        if (panel == KeyboardPanel.TRANSLATE) {
            if (_currentWord.value.isNotEmpty()) {
                bridge.finishComposingText()
                _currentWord.value = ""
            }
            _translateToDraft.value = true
            refreshSuggestions()
        } else {
            _translateToDraft.value = false
        }
        if (panel == KeyboardPanel.CLIPBOARD) {
            syncFromSystemClipboard()
        }
        if (panel == KeyboardPanel.MIXER) {
            resolveCurrentEmojiMix()
        }
        if (panel == KeyboardPanel.REWRITE) {
            prepareRewriteFromEditor()
        }
        if (panel == KeyboardPanel.NUMPAD) {
            refreshMathHint()
        }
        if (panel == KeyboardPanel.TEXT_EDIT) {
            if (_currentWord.value.isNotEmpty()) {
                bridge.finishComposingText()
                _currentWord.value = ""
            }
        }
        if (panel == KeyboardPanel.VOICE) {
            startVoiceInput()
        }
    }

    // --- Clipboard Actions ---
    fun syncFromSystemClipboard() {
        val text = try {
            val clip = systemClipboard?.primaryClip ?: return
            if (clip.itemCount <= 0) return
            clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        } catch (_: Throwable) {
            ""
        }
        if (text.isNotEmpty()) {
            scope.launch {
                repository.saveOrTouchClip(text)
            }
        }
    }

    fun copyFromCurrentInput(pinImmediately: Boolean = false) {
        val selectedOrField = bridge.getSelectedOrComposingText()?.trim().orEmpty()
            .ifEmpty { _currentWord.value.trim() }
            .ifEmpty { bridge.getTextBeforeCursor(500).trim() }
        if (selectedOrField.isEmpty()) {
            _statusBanner.value = "Nothing to copy from text box"
            return
        }
        copyTextToClipboard(selectedOrField, pinImmediately = pinImmediately)
    }

    fun copyTextToClipboard(text: String, pinImmediately: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        try {
            systemClipboard?.setPrimaryClip(ClipData.newPlainText("PrismKeys", clean))
        } catch (_: Exception) {
        }
        scope.launch {
            repository.saveOrTouchClip(clean, pinned = pinImmediately)
            _statusBanner.value = if (pinImmediately) "Copied & pinned" else "Copied to clipboard"
        }
    }

    fun pasteClip(clip: ClipboardClipEntity) {
        _statusBanner.value = null
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            updateTranslateDraft(_translateDraft.value + clip.text)
        } else {
            if (_currentWord.value.isNotEmpty()) {
                bridge.finishComposingText()
                _currentWord.value = ""
            }
            bridge.commitText(clip.text)
        }
        try {
            systemClipboard?.setPrimaryClip(ClipData.newPlainText("PrismKeys", clip.text))
        } catch (_: Exception) {
        }
        scope.launch {
            repository.saveOrTouchClip(clip.text)
        }
    }

    fun toggleClipPin(clip: ClipboardClipEntity) {
        scope.launch {
            repository.setClipPinned(clip.id, !clip.isPinned)
            _statusBanner.value = if (!clip.isPinned) "Pinned clip for long-term saving" else "Unpinned clip"
        }
    }

    fun deleteClip(clip: ClipboardClipEntity) {
        scope.launch {
            repository.deleteClip(clip.id)
        }
    }

    fun clearUnpinnedClips() {
        scope.launch {
            repository.clearUnpinnedClips()
            _statusBanner.value = "Cleared unpinned history (pinned items kept)"
        }
    }

    fun setTranslateToDraft(enabled: Boolean) {
        _translateToDraft.value = enabled
    }

    fun toggleLiveSyncToEditor() {
        val next = !_liveSyncToEditor.value
        _liveSyncToEditor.value = next
        if (!next) {
            bridge.finishComposingText()
        } else {
            val currentTranslated = currentTranslatedText()
            if (currentTranslated.isNotBlank()) {
                bridge.setComposingText(currentTranslated)
            }
        }
    }

    fun updateTranslateDraft(text: String) {
        _translateDraft.value = text
        scheduleLiveTranslation()
        refreshSuggestions()
    }

    fun toggleShift() {
        val now = System.currentTimeMillis()
        _shiftMode.value = when (_shiftMode.value) {
            ShiftMode.OFF -> ShiftMode.ONCE
            ShiftMode.ONCE -> if (now - lastShiftTapMs < 350L) ShiftMode.CAPS_LOCK else ShiftMode.OFF
            ShiftMode.CAPS_LOCK -> ShiftMode.OFF
        }
        lastShiftTapMs = now
    }

    fun toggleSymbolPage() {
        _keyPage.value = when (_keyPage.value) {
            KeyPage.ALPHA -> KeyPage.SYMBOLS_1
            KeyPage.SYMBOLS_1, KeyPage.SYMBOLS_2 -> KeyPage.ALPHA
        }
    }

    fun toggleExtendedSymbols() {
        _keyPage.value = when (_keyPage.value) {
            KeyPage.SYMBOLS_1 -> KeyPage.SYMBOLS_2
            else -> KeyPage.SYMBOLS_1
        }
    }

    fun onKeyPressed(rawKey: String) {
        _statusBanner.value = null
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            val charToAppend = applyShiftCase(rawKey)
            updateTranslateDraft(_translateDraft.value + charToAppend)
            if (_shiftMode.value == ShiftMode.ONCE && rawKey.any { it.isLetter() }) {
                _shiftMode.value = ShiftMode.OFF
            }
            return
        }

        val charToAppend = applyShiftCase(rawKey)
        if (rawKey.length == 1 && (rawKey[0].isLetter() || rawKey == "'")) {
            _lastAutoCorrectedOriginal.value = null
            val updated = _currentWord.value + charToAppend
            _currentWord.value = updated
            bridge.setComposingText(updated)
            if (_shiftMode.value == ShiftMode.ONCE) {
                _shiftMode.value = ShiftMode.OFF
            }
            refreshSuggestions()
        } else {
            commitCurrentWordWithAutocorrectIfNeeded(appendSeparator = charToAppend)
        }
        refreshMathHint()
    }

    fun onSpacePressed() {
        _statusBanner.value = null
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            updateTranslateDraft(_translateDraft.value + " ")
            return
        }
        val settings = panelData.value.settings
        val now = System.currentTimeMillis()
        if (settings.doubleSpacePeriod &&
            _currentWord.value.isEmpty() &&
            (now - lastSpaceTapMs) < 750L &&
            KeyboardEngine.shouldTriggerDoubleSpacePeriod(bridge.getTextBeforeCursor(4))
        ) {
            bridge.deleteBackward(1)
            bridge.commitText(". ")
            if (settings.autoCapitalize) {
                _shiftMode.value = ShiftMode.ONCE
            }
            lastSpaceTapMs = 0L
            refreshSuggestions()
            refreshMathHint()
            return
        }
        lastSpaceTapMs = now
        commitCurrentWordWithAutocorrectIfNeeded(appendSeparator = " ")
        refreshMathHint()
    }

    fun onBackspacePressed() {
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            val curr = _translateDraft.value
            updateTranslateDraft(if (curr.isNotEmpty()) curr.dropLast(1) else "")
            return
        }
        val undoOriginal = _lastAutoCorrectedOriginal.value
        if (undoOriginal != null && _currentWord.value.isEmpty()) {
            // Undo last autocorrect cleanly
            val prevLen = _lastCommittedWord.value.length + 1
            bridge.deleteBackward(prevLen)
            bridge.commitText(undoOriginal)
            _currentWord.value = ""
            _lastAutoCorrectedOriginal.value = null
            refreshSuggestions()
            return
        }

        if (_currentWord.value.isNotEmpty()) {
            val updated = _currentWord.value.dropLast(1)
            _currentWord.value = updated
            if (updated.isEmpty()) {
                bridge.setComposingText("")
                bridge.finishComposingText()
            } else {
                bridge.setComposingText(updated)
            }
            refreshSuggestions()
        } else {
            bridge.deleteBackward(1)
            updateContextFromCursor()
        }
        refreshMathHint()
    }

    fun onBackspaceWordDelete() {
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            val next = _translateDraft.value.trimEnd().substringBeforeLast(' ', "")
            updateTranslateDraft(if (next.isEmpty()) "" else "$next ")
            return
        }
        if (_currentWord.value.isNotEmpty()) {
            _currentWord.value = ""
            bridge.setComposingText("")
            bridge.finishComposingText()
            refreshSuggestions()
        } else {
            val before = bridge.getTextBeforeCursor(40)
            if (before.isNotEmpty()) {
                val trimmed = before.trimEnd()
                val lastSpace = trimmed.lastIndexOf(' ')
                val deleteCount = if (lastSpace >= 0) before.length - lastSpace - 1 else before.length
                bridge.deleteBackward(deleteCount.coerceAtLeast(1))
                updateContextFromCursor()
            }
        }
    }

    fun startBackspaceRangeDelete() {
        swipeDeletedChunks.clear()
        _backspaceSwipeWordCount.value = 0
    }

    fun updateBackspaceRangeTarget(targetWordCount: Int) {
        val target = targetWordCount.coerceAtLeast(0)
        val inTranslateDraft = _activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value

        while (swipeDeletedChunks.size < target) {
            if (inTranslateDraft) {
                val draft = _translateDraft.value
                if (draft.isEmpty()) break
                var i = draft.length - 1
                while (i >= 0 && draft[i].isWhitespace()) i--
                while (i >= 0 && !draft[i].isWhitespace()) i--
                val startIdx = (i + 1).coerceAtLeast(0)
                val chunk = draft.substring(startIdx)
                if (chunk.isEmpty()) break
                swipeDeletedChunks.add(chunk)
                updateTranslateDraft(draft.substring(0, startIdx))
            } else if (_currentWord.value.isNotEmpty()) {
                val chunk = _currentWord.value
                _currentWord.value = ""
                bridge.setComposingText("")
                bridge.finishComposingText()
                swipeDeletedChunks.add(chunk)
            } else {
                val before = bridge.getTextBeforeCursor(80)
                if (before.isEmpty()) break
                var i = before.length - 1
                while (i >= 0 && before[i].isWhitespace()) i--
                while (i >= 0 && !before[i].isWhitespace()) i--
                val startIdx = (i + 1).coerceAtLeast(0)
                val chunk = before.substring(startIdx)
                if (chunk.isEmpty()) break
                bridge.deleteBackward(chunk.length)
                swipeDeletedChunks.add(chunk)
            }
        }

        while (swipeDeletedChunks.size > target) {
            val restored = swipeDeletedChunks.removeAt(swipeDeletedChunks.lastIndex)
            if (inTranslateDraft) {
                updateTranslateDraft(_translateDraft.value + restored)
            } else {
                bridge.commitText(restored)
            }
        }

        _backspaceSwipeWordCount.value = swipeDeletedChunks.size
        updateContextFromCursor()
        refreshMathHint()
    }

    fun finishBackspaceRangeDelete() {
        swipeDeletedChunks.clear()
        _backspaceSwipeWordCount.value = 0
        refreshSuggestions()
        refreshMathHint()
    }

    fun onEnterPressed() {
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            if (_translateDraft.value.isNotBlank()) {
                commitLiveTranslationAndStartFresh()
            } else {
                bridge.performEnter()
            }
            return
        }
        if (_currentWord.value.isNotEmpty()) {
            commitCurrentWordWithAutocorrectIfNeeded(appendSeparator = "")
        }
        bridge.performEnter()
        if (panelData.value.settings.autoCapitalize) {
            _shiftMode.value = ShiftMode.ONCE
        }
        _lastCommittedWord.value = ""
        refreshSuggestions()
    }

    fun onCursorSwipe(stepDelta: Int) {
        if (_currentWord.value.isNotEmpty()) {
            bridge.finishComposingText()
            _currentWord.value = ""
        }
        bridge.moveCursorBy(stepDelta)
    }

    fun onSuggestionSelected(candidate: SuggestionCandidate) {
        val text = candidate.text
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            val draft = _translateDraft.value
            val prefix = draft.substringBeforeLast(' ', "")
            val updated = if (prefix.isEmpty() && !draft.contains(' ')) "$text " else "$prefix $text "
            updateTranslateDraft(updated)
            return
        }

        val prev = _lastCommittedWord.value
        if (_currentWord.value.isNotEmpty()) {
            bridge.setComposingText("$text ")
            bridge.finishComposingText()
        } else {
            bridge.commitText("$text ")
        }
        recordAcceptedWord(prev, text, candidate.isPersonal)
        _currentWord.value = ""
        _lastAutoCorrectedOriginal.value = null
        _lastCommittedWord.value = text
        _aiContextState.value = ContextAiState.Idle
        if (_shiftMode.value == ShiftMode.ONCE) {
            _shiftMode.value = ShiftMode.OFF
        }
        refreshSuggestions()
    }

    fun onGestureTraceCompleted(points: List<Pair<Float, Float>>) {
        val data = panelData.value
        if (!data.settings.gestureTypingEnabled) return
        val decoded = KeyboardEngine.decodeGesturePath(
            rawPoints = points,
            keyCenters = keyCenters,
            personalWords = data.personalWords,
            previousWord = _lastCommittedWord.value
        )
        if (decoded.isEmpty()) return

        val topWord = applyShiftForWord(decoded.first().text)
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            val draft = _translateDraft.value
            val updated = if (draft.isBlank() || draft.endsWith(" ")) "$draft$topWord " else "$draft $topWord "
            updateTranslateDraft(updated)
            return
        }

        if (_currentWord.value.isNotEmpty()) {
            bridge.finishComposingText()
            _currentWord.value = ""
        }
        val prev = _lastCommittedWord.value
        val before = bridge.getTextBeforeCursor(2)
        val leadingSpace = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        bridge.commitText("$leadingSpace$topWord ")
        recordAcceptedWord(prev, topWord, decoded.first().isPersonal)
        _lastCommittedWord.value = topWord
        _suggestions.value = decoded
        if (_shiftMode.value == ShiftMode.ONCE) {
            _shiftMode.value = ShiftMode.OFF
        }
    }

    fun addCurrentWordToDictionary() {
        val word = _currentWord.value.trim().ifEmpty {
            _lastAutoCorrectedOriginal.value.orEmpty()
        }
        if (word.length < 2) return
        scope.launch {
            repository.addOrUpdatePersonalWord(word)
            _statusBanner.value = "Saved \"$word\" to personal dictionary"
            refreshSuggestions()
        }
    }

    fun triggerAiContextPredictions() {
        val before = bridge.getTextBeforeCursor(160)
        val curr = _currentWord.value
        aiPredictJob?.cancel()
        aiPredictJob = scope.launch {
            _aiContextState.value = ContextAiState.Loading
            val res = PrismAiRepository.predictContextCompletions(
                contextBeforeCursor = before,
                currentWord = curr
            )
            _aiContextState.value = res
        }
    }

    // --- Translator Actions ---
    fun swapTranslationLanguages() {
        val curr = panelData.value.settings
        val newSrc = if (curr.translateTargetLang == "Auto-detect") "English" else curr.translateTargetLang
        val newTarget = if (curr.translateSourceLang == "Auto-detect") "English" else curr.translateSourceLang
        scope.launch {
            repository.preferences.setTranslationLanguages(newSrc, newTarget)
            if (_translateDraft.value.isNotBlank()) {
                runTranslationImmediate(newSrc, newTarget)
            }
        }
    }

    fun setSourceLanguage(lang: String) {
        val target = panelData.value.settings.translateTargetLang
        scope.launch {
            repository.preferences.setTranslationLanguages(lang, target)
            if (_translateDraft.value.isNotBlank()) {
                runTranslationImmediate(lang, target)
            }
        }
    }

    fun setTargetLanguage(lang: String) {
        val source = panelData.value.settings.translateSourceLang
        scope.launch {
            repository.preferences.setTranslationLanguages(source, lang)
            if (_translateDraft.value.isNotBlank()) {
                runTranslationImmediate(source, lang)
            }
        }
    }

    fun grabEditorTextForTranslation() {
        val text = bridge.getTextBeforeCursor(240).trim()
        if (text.isNotEmpty()) {
            bridge.deleteBackward(text.length)
            _translateDraft.value = text
            runTranslationImmediate()
            refreshSuggestions()
        }
    }

    fun commitLiveTranslationAndStartFresh() {
        finalizeLiveTranslationSession(clearDraft = true, appendSpace = true)
    }

    private fun finalizeLiveTranslationSession(clearDraft: Boolean, appendSpace: Boolean = false) {
        translateJob?.cancel()
        val translated = currentTranslatedText()
        if (translated.isNotBlank()) {
            if (_liveSyncToEditor.value) {
                if (appendSpace) {
                    bridge.setComposingText("$translated ")
                }
                bridge.finishComposingText()
            }
        } else if (_liveSyncToEditor.value) {
            bridge.setComposingText("")
            bridge.finishComposingText()
        }
        if (clearDraft) {
            _translateDraft.value = ""
            _translationState.value = TranslationUiState.Idle
        }
    }

    private fun currentTranslatedText(): String = when (val st = _translationState.value) {
        is TranslationUiState.Success -> st.text
        is TranslationUiState.Streaming -> st.text
        else -> ""
    }

    private fun scheduleLiveTranslation() {
        val text = _translateDraft.value.trim()
        translateJob?.cancel()
        if (text.isEmpty()) {
            _translationState.value = TranslationUiState.Idle
            if (_liveSyncToEditor.value) {
                bridge.setComposingText("")
                bridge.finishComposingText()
            }
            return
        }
        val settings = panelData.value.settings
        translateJob = scope.launch {
            kotlinx.coroutines.delay(180L)
            executeLiveTranslation(text, settings.translateSourceLang, settings.translateTargetLang)
        }
    }

    fun runTranslation() {
        runTranslationImmediate()
    }

    private fun runTranslationImmediate(
        sourceOverride: String? = null,
        targetOverride: String? = null
    ) {
        val text = _translateDraft.value.trim()
        if (text.isEmpty()) return
        val settings = panelData.value.settings
        val src = sourceOverride ?: settings.translateSourceLang
        val tgt = targetOverride ?: settings.translateTargetLang
        translateJob?.cancel()
        translateJob = scope.launch {
            executeLiveTranslation(text, src, tgt)
        }
    }

    private suspend fun executeLiveTranslation(
        text: String,
        sourceLang: String,
        targetLang: String
    ) {
        PrismAiRepository.translateStream(
            text = text,
            sourceLang = sourceLang,
            targetLang = targetLang
        ).collect { state ->
            _translationState.value = state
            if (_liveSyncToEditor.value && _activePanel.value == KeyboardPanel.TRANSLATE) {
                val translated = when (state) {
                    is TranslationUiState.Streaming -> state.text
                    is TranslationUiState.Success -> state.text
                    else -> null
                }
                if (!translated.isNullOrBlank()) {
                    bridge.setComposingText(translated)
                }
            }
        }
    }

    fun insertTranslationResult(replaceDraft: Boolean) {
        val text = currentTranslatedText()
        if (text.isBlank()) return
        if (_liveSyncToEditor.value) {
            bridge.setComposingText("$text ")
            bridge.finishComposingText()
        } else {
            if (replaceDraft) {
                val existing = bridge.getTextBeforeCursor(240)
                val draft = _translateDraft.value.trim()
                if (draft.isNotEmpty() && existing.endsWith(draft)) {
                    bridge.deleteBackward(draft.length)
                }
            }
            bridge.commitText("$text ")
        }
        _translateDraft.value = ""
        _translationState.value = TranslationUiState.Idle
        _translateToDraft.value = false
        _activePanel.value = KeyboardPanel.KEYS
    }

    // --- Emoji & Emoji Mixer Actions ---
    fun commitEmoji(emoji: String) {
        if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            updateTranslateDraft(_translateDraft.value + emoji)
        } else {
            if (_currentWord.value.isNotEmpty()) {
                commitCurrentWordWithAutocorrectIfNeeded(appendSeparator = "")
            }
            bridge.commitText(emoji)
        }
        scope.launch {
            repository.preferences.recordRecentEmoji(emoji)
        }
    }

    fun updateMixerState(transform: (EmojiMixerUiState) -> EmojiMixerUiState) {
        val prev = _mixerState.value
        val next = transform(prev)
        _mixerState.value = next
        if (prev.emojiA != next.emojiA || prev.emojiB != next.emojiB || prev.activeSlot != next.activeSlot) {
            refreshCompatiblePartners()
        }
        if (prev.emojiA != next.emojiA || prev.emojiB != next.emojiB) {
            resolveCurrentEmojiMix()
        }
    }

    fun applySavedMix(mix: SavedEmojiMixEntity) {
        val style = EmojiMixStyle.entries.firstOrNull { it.name == mix.styleName } ?: EmojiMixStyle.FUSION
        _mixerState.update {
            it.copy(
                emojiA = mix.emojiA,
                emojiB = mix.emojiB,
                activeSlot = 0,
                style = style,
                auraColorHex = mix.auraColorHex,
                scaleRatio = mix.scaleRatio,
                caption = mix.caption
            )
        }
        refreshCompatiblePartners()
        resolveCurrentEmojiMix()
    }

    fun randomizeKitchenMix() {
        val pair = EmojiKitchenRepository.pickRandomSupportedPair() ?: run {
            val a = EmojiCatalog.mixablePalette.random()
            val b = EmojiCatalog.mixablePalette.filter { it != a }.random()
            a to b
        }
        updateMixerState { it.copy(emojiA = pair.first, emojiB = pair.second) }
    }

    fun resolveCurrentEmojiMix() {
        val appCtx = context.applicationContext
        val st = _mixerState.value
        mixerJob?.cancel()
        mixerJob = scope.launch {
            _mixerPreviewState.value = EmojiMixPreviewState.Loading("Mixing ${st.emojiA} + ${st.emojiB}...")
            when (val res = EmojiKitchenRepository.loadKitchenSticker(appCtx, st.emojiA, st.emojiB)) {
                is EmojiKitchenLookupResult.Found -> {
                    _mixerPreviewState.value = EmojiMixPreviewState.Ready(
                        bitmap = res.bitmap,
                        source = EmojiMixSource.GOOGLE_KITCHEN,
                        label = "Emoji Kitchen"
                    )
                }

                is EmojiKitchenLookupResult.NotSupported -> {
                    val cachedAi = EmojiKitchenRepository.getCachedAiSticker(appCtx, st.emojiA, st.emojiB)
                    if (cachedAi != null) {
                        _mixerPreviewState.value = EmojiMixPreviewState.Ready(
                            bitmap = cachedAi,
                            source = EmojiMixSource.GEMINI_AI,
                            label = "AI Fusion"
                        )
                    } else {
                        _mixerPreviewState.value = EmojiMixPreviewState.NotInKitchen
                    }
                }

                is EmojiKitchenLookupResult.NetworkError -> {
                    val cachedAi = EmojiKitchenRepository.getCachedAiSticker(appCtx, st.emojiA, st.emojiB)
                    if (cachedAi != null) {
                        _mixerPreviewState.value = EmojiMixPreviewState.Ready(
                            bitmap = cachedAi,
                            source = EmojiMixSource.GEMINI_AI,
                            label = "AI Fusion"
                        )
                    } else {
                        _mixerPreviewState.value = EmojiMixPreviewState.Error(res.message)
                    }
                }
            }
            refreshCompatiblePartners()
        }
    }

    fun generateAiEmojiFusion() {
        val appCtx = context.applicationContext
        val st = _mixerState.value
        mixerJob?.cancel()
        mixerJob = scope.launch {
            _mixerPreviewState.value = EmojiMixPreviewState.Loading("AI fusing ${st.emojiA} + ${st.emojiB}...")
            when (val res = PrismAiRepository.generateEmojiFusionBitmap(st.emojiA, st.emojiB)) {
                is AiEmojiMixResult.Success -> {
                    EmojiKitchenRepository.saveAiStickerToCache(appCtx, st.emojiA, st.emojiB, res.bitmap)
                    _mixerPreviewState.value = EmojiMixPreviewState.Ready(
                        bitmap = res.bitmap,
                        source = EmojiMixSource.GEMINI_AI,
                        label = "AI Fusion"
                    )
                }

                is AiEmojiMixResult.Error -> {
                    _mixerPreviewState.value = EmojiMixPreviewState.Error(res.message)
                }
            }
        }
    }

    private fun refreshCompatiblePartners() {
        val st = _mixerState.value
        val anchorEmoji = if (st.activeSlot == 0) st.emojiB else st.emojiA
        val partners = EmojiKitchenRepository.getValidPartners(anchorEmoji)
        _mixerState.update {
            it.copy(
                compatiblePartners = partners,
                indexReady = EmojiKitchenRepository.hasIndexedPairs()
            )
        }
    }

    fun sendMixAsEmoji() {
        val st = _mixerState.value
        val output = EmojiMixerEngine.computeMixedEmojiText(
            emojiA = st.emojiA,
            emojiB = st.emojiB,
            style = st.style,
            caption = st.caption
        )
        commitEmoji(output)
    }

    fun sendMixAsSticker() {
        val st = _mixerState.value
        val preview = _mixerPreviewState.value
        if (preview !is EmojiMixPreviewState.Ready) {
            if (preview is EmojiMixPreviewState.NotInKitchen) {
                generateAiEmojiFusion()
            } else {
                _statusBanner.value = "Waiting for mixed emoji sticker..."
            }
            return
        }
        val fallback = EmojiMixerEngine.computeMixedEmojiText(
            emojiA = st.emojiA,
            emojiB = st.emojiB,
            style = st.style,
            caption = st.caption
        )
        if (_currentWord.value.isNotEmpty()) {
            bridge.finishComposingText()
            _currentWord.value = ""
        }
        bridge.commitSticker(preview.bitmap, fallback, "PrismKeys Emoji Mix ${st.emojiA}${st.emojiB}")
    }

    fun saveCurrentMix() {
        val st = _mixerState.value
        val output = EmojiMixerEngine.computeMixedEmojiText(
            emojiA = st.emojiA,
            emojiB = st.emojiB,
            style = st.style,
            caption = st.caption
        )
        scope.launch {
            repository.saveEmojiMix(
                SavedEmojiMixEntity(
                    emojiA = st.emojiA,
                    emojiB = st.emojiB,
                    styleName = st.style.name,
                    caption = st.caption,
                    auraColorHex = st.auraColorHex,
                    scaleRatio = st.scaleRatio,
                    emojiOutput = output
                )
            )
            _statusBanner.value = "Saved ${st.emojiA}+${st.emojiB} mix"
        }
    }

    // --- Quick Layout & Theme switching ---
    fun selectLayout(layoutId: String) {
        scope.launch {
            repository.preferences.setActiveLayout(layoutId)
        }
        _activePanel.value = KeyboardPanel.KEYS
    }

    fun selectTheme(themeId: String) {
        scope.launch {
            repository.preferences.setActiveTheme(themeId)
        }
    }

    fun adjustHeightScale(delta: Float) {
        val next = (panelData.value.settings.keyboardHeightScale + delta).coerceIn(0.75f, 1.35f)
        scope.launch {
            repository.preferences.updateStylePreferences(keyboardHeightScale = next)
        }
    }

    fun adjustHorizontalGap(delta: Float) {
        val next = (panelData.value.settings.horizontalKeyGapDp + delta).coerceIn(1.5f, 10f)
        scope.launch {
            repository.preferences.updateStylePreferences(horizontalKeyGapDp = next)
        }
    }

    fun adjustVerticalGap(delta: Float) {
        val next = (panelData.value.settings.verticalKeyGapDp + delta).coerceIn(2f, 14f)
        scope.launch {
            repository.preferences.updateStylePreferences(verticalKeyGapDp = next)
        }
    }

    fun resetSizingAndSpacing() {
        scope.launch {
            repository.preferences.resetSizingAndSpacing()
        }
    }

    fun toggleToolbarFeature(featureId: String) {
        val current = panelData.value.settings.enabledToolbarFeatures
        val next = if (featureId in current) {
            if (current.size <= 1) return
            current - featureId
        } else {
            current + featureId
        }
        scope.launch {
            repository.preferences.updateStylePreferences(enabledToolbarFeatures = next)
        }
    }

    fun moveToolbarFeature(featureId: String, direction: Int) {
        val list = panelData.value.settings.toolbarFeatureOrder.toMutableList()
        val idx = list.indexOf(featureId)
        val target = idx + direction
        if (idx >= 0 && target in list.indices) {
            val item = list.removeAt(idx)
            list.add(target, item)
            scope.launch {
                repository.preferences.updateStylePreferences(toolbarFeatureOrder = list)
            }
        }
    }

    fun resetToolbarDefaults() {
        scope.launch {
            repository.preferences.updateStylePreferences(
                toolbarFeatureOrder = com.example.data.prefs.ToolbarFeatureIds.defaultOrder,
                enabledToolbarFeatures = com.example.data.prefs.ToolbarFeatureIds.defaultPinned
            )
        }
    }

    // --- One-Handed Mode ---
    fun setOneHandedMode(mode: OneHandedMode) {
        scope.launch {
            repository.preferences.updateStylePreferences(oneHandedMode = mode)
        }
    }

    fun toggleOneHandedMode() {
        val current = panelData.value.settings.oneHandedMode
        val next = if (current == OneHandedMode.OFF) OneHandedMode.RIGHT else OneHandedMode.OFF
        setOneHandedMode(next)
    }

    fun flipOneHandedSide() {
        val next = when (panelData.value.settings.oneHandedMode) {
            OneHandedMode.LEFT -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.OFF -> OneHandedMode.RIGHT
        }
        setOneHandedMode(next)
    }

    // --- Inline Math Evaluation ---
    fun refreshMathHint() {
        val before = bridge.getTextBeforeCursor(40)
        _mathResultHint.value = KeyboardEngine.extractTrailingMathResult(before)
    }

    fun applyMathEvaluation() {
        val hint = _mathResultHint.value ?: return
        if (_currentWord.value.isNotEmpty()) {
            bridge.finishComposingText()
            _currentWord.value = ""
        }
        val before = bridge.getTextBeforeCursor(48)
        if (before.trimEnd().endsWith("=")) {
            bridge.commitText(hint.second)
        } else {
            bridge.replaceTargetText(hint.first, hint.second)
        }
        _mathResultHint.value = null
        refreshSuggestions()
    }

    // --- Text Editing & Cursor Control ---
    fun toggleTextSelectMode() {
        _textSelectMode.value = !_textSelectMode.value
    }

    fun textEditMoveStep(delta: Int) {
        bridge.moveCursorStep(delta, select = _textSelectMode.value)
        updateContextFromCursor()
    }

    fun textEditMoveVertical(direction: Int) {
        bridge.moveCursorVertical(direction, select = _textSelectMode.value)
        updateContextFromCursor()
    }

    fun textEditMoveWord(direction: Int) {
        bridge.moveCursorWord(direction, select = _textSelectMode.value)
        updateContextFromCursor()
    }

    fun textEditLineEdge(toEnd: Boolean) {
        bridge.moveCursorLineEdge(toEnd, select = _textSelectMode.value)
        updateContextFromCursor()
    }

    fun textEditSelectAll() {
        bridge.selectAllText()
        _textSelectMode.value = true
    }

    fun textEditCut() {
        val cut = bridge.cutSelection()
        if (!cut.isNullOrEmpty()) {
            copyTextToClipboard(cut, pinImmediately = false)
            _statusBanner.value = "Cut to clipboard"
        } else {
            _statusBanner.value = "Select text first to cut"
        }
        _textSelectMode.value = false
    }

    fun textEditCopy() {
        val copied = bridge.copySelection()
        if (!copied.isNullOrEmpty()) {
            copyTextToClipboard(copied, pinImmediately = false)
            _statusBanner.value = "Copied selection"
        } else {
            copyFromCurrentInput(pinImmediately = false)
        }
        _textSelectMode.value = false
    }

    fun textEditPasteLatest() {
        val latest = panelData.value.clipboardClips.firstOrNull()
        if (latest != null) {
            pasteClip(latest)
            _textSelectMode.value = false
        } else {
            syncFromSystemClipboard()
            _statusBanner.value = "Clipboard is empty"
        }
    }

    // --- AI Rewrite & Proofread ---
    fun prepareRewriteFromEditor() {
        if (_currentWord.value.isNotEmpty()) {
            bridge.finishComposingText()
            _currentWord.value = ""
        }
        val source = bridge.getSelectedOrComposingText()?.trim().orEmpty()
            .ifEmpty { bridge.getTextBeforeCursor(400).trim() }
        _rewriteSourceText.value = source
        if (source.isNotEmpty()) {
            runRewriteNow()
        } else {
            _rewriteState.value = RewriteUiState.Idle
        }
    }

    fun selectRewriteTone(tone: RewriteTone) {
        _rewriteTone.value = tone
        if (_rewriteSourceText.value.isNotBlank()) {
            runRewriteNow()
        }
    }

    fun runRewriteNow() {
        val text = _rewriteSourceText.value.trim()
        if (text.isEmpty()) {
            _rewriteState.value = RewriteUiState.Error("Type or select text first to rewrite.")
            return
        }
        val tone = _rewriteTone.value
        rewriteJob?.cancel()
        rewriteJob = scope.launch {
            PrismAiRepository.rewriteTextStream(text, tone).collect { st ->
                _rewriteState.value = st
            }
        }
    }

    fun applyRewriteResult(replaceOriginal: Boolean) {
        val output = when (val st = _rewriteState.value) {
            is RewriteUiState.Success -> st.text
            is RewriteUiState.Streaming -> st.text
            else -> ""
        }
        if (output.isBlank()) return
        if (replaceOriginal) {
            bridge.replaceTargetText(_rewriteSourceText.value, output)
        } else {
            bridge.commitText(output)
        }
        _rewriteState.value = RewriteUiState.Idle
        _activePanel.value = KeyboardPanel.KEYS
        refreshSuggestions()
    }

    // --- Voice Input ---
    fun startVoiceInput() {
        if (!voiceController.hasAudioPermission()) {
            voiceController.markPermissionRequired()
            bridge.requestVoicePermissionIfNeeded()
            return
        }
        voicePartialCommittedLength = 0
        voiceController.startListening(
            onPartialResult = { partial ->
                if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
                    updateTranslateDraft(partial)
                } else {
                    bridge.setComposingText(partial)
                    voicePartialCommittedLength = partial.length
                }
            },
            onFinalResult = { finalText ->
                if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
                    updateTranslateDraft(finalText)
                } else {
                    bridge.setComposingText("$finalText ")
                    bridge.finishComposingText()
                    voicePartialCommittedLength = 0
                    _activePanel.value = KeyboardPanel.KEYS
                }
            }
        )
    }

    fun stopVoiceInput() {
        voiceController.stopListening()
        if (voicePartialCommittedLength > 0) {
            bridge.finishComposingText()
            voicePartialCommittedLength = 0
        }
        _activePanel.value = KeyboardPanel.KEYS
    }

    fun onSessionPaused() {
        if (voiceController.state.value is VoiceInputState.Listening) {
            voiceController.stopListening()
            if (voicePartialCommittedLength > 0) {
                bridge.finishComposingText()
                voicePartialCommittedLength = 0
            }
        }
        if (_activePanel.value == KeyboardPanel.TRANSLATE) {
            finalizeLiveTranslationSession(clearDraft = false)
        } else {
            translateJob?.cancel()
        }
        rewriteJob?.cancel()
        aiPredictJob?.cancel()
        if (_backspaceSwipeWordCount.value > 0 || swipeDeletedChunks.isNotEmpty()) {
            finishBackspaceRangeDelete()
        }
    }

    fun switchSystemKeyboard() {
        bridge.switchToNextSystemIme()
    }

    fun canSwitchSystemKeyboard(): Boolean = bridge.canSwitchSystemIme()

    fun resetComposingForNewField(resetTransientPanel: Boolean = false) {
        _currentWord.value = ""
        _lastAutoCorrectedOriginal.value = null
        _aiContextState.value = ContextAiState.Idle
        _textSelectMode.value = false
        _keyPage.value = KeyPage.ALPHA
        _statusBanner.value = null
        swipeDeletedChunks.clear()
        _backspaceSwipeWordCount.value = 0
        if (resetTransientPanel && _activePanel.value in listOf(
                KeyboardPanel.TRANSLATE,
                KeyboardPanel.VOICE,
                KeyboardPanel.REWRITE
            )
        ) {
            if (_activePanel.value == KeyboardPanel.VOICE) {
                voiceController.stopListening()
                voicePartialCommittedLength = 0
            }
            if (_activePanel.value == KeyboardPanel.TRANSLATE) {
                translateJob?.cancel()
                _translateDraft.value = ""
                _translationState.value = TranslationUiState.Idle
            }
            _translateToDraft.value = false
            _activePanel.value = KeyboardPanel.KEYS
        }

        if (_shiftMode.value != ShiftMode.CAPS_LOCK) {
            if (panelData.value.settings.autoCapitalize) {
                val beforeRaw = bridge.getTextBeforeCursor(4)
                val shouldCap = beforeRaw.isEmpty() ||
                    beforeRaw.endsWith('\n') ||
                    beforeRaw.trimEnd().let { it.endsWith('.') || it.endsWith('!') || it.endsWith('?') }
                _shiftMode.value = if (shouldCap) ShiftMode.ONCE else ShiftMode.OFF
            } else {
                _shiftMode.value = ShiftMode.OFF
            }
        }

        updateContextFromCursor()
        refreshMathHint()
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    private fun commitCurrentWordWithAutocorrectIfNeeded(appendSeparator: String) {
        val word = _currentWord.value
        val data = panelData.value
        val prev = _lastCommittedWord.value

        if (word.isNotEmpty()) {
            var finalWord = word
            val shouldCheckAuto = data.settings.autoCorrectEnabled &&
                (appendSeparator == " " || appendSeparator in listOf(".", ",", "!", "?"))

            if (shouldCheckAuto) {
                val top = _suggestions.value.firstOrNull()
                if (top != null && (top.isAutocorrect || top.isShortcutExpansion)) {
                    finalWord = top.text
                    _lastAutoCorrectedOriginal.value = word
                } else {
                    _lastAutoCorrectedOriginal.value = null
                }
            } else {
                _lastAutoCorrectedOriginal.value = null
            }

            bridge.setComposingText("$finalWord$appendSeparator")
            bridge.finishComposingText()
            recordAcceptedWord(prev, finalWord, data.personalWords.any { it.word.equals(finalWord, true) })
            _lastCommittedWord.value = finalWord
            _currentWord.value = ""
        } else if (appendSeparator.isNotEmpty()) {
            bridge.commitText(appendSeparator)
        }

        if (appendSeparator in listOf(".", "!", "?") && data.settings.autoCapitalize) {
            _shiftMode.value = ShiftMode.ONCE
        }
        _aiContextState.value = ContextAiState.Idle
        refreshSuggestions()
    }

    private fun recordAcceptedWord(prevWord: String, word: String, isPersonal: Boolean) {
        scope.launch {
            if (isPersonal) {
                repository.boostPersonalWordUsage(word)
            }
            if (prevWord.isNotBlank()) {
                repository.recordUserBigram(prevWord, word)
            }
        }
    }

    private fun updateContextFromCursor() {
        val before = bridge.getTextBeforeCursor(80).trimEnd()
        val lastToken = before.substringAfterLast(' ', before)
        _lastCommittedWord.value = lastToken
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        val data = panelData.value
        val (activeWord, prevWord) = if (_activePanel.value == KeyboardPanel.TRANSLATE && _translateToDraft.value) {
            val draft = _translateDraft.value
            if (draft.endsWith(" ")) {
                "" to draft.trim().substringAfterLast(' ', "")
            } else {
                val curr = draft.substringAfterLast(' ')
                val before = draft.dropLast(curr.length).trim().substringAfterLast(' ', "")
                curr to before
            }
        } else {
            _currentWord.value to _lastCommittedWord.value
        }
        _suggestions.value = KeyboardEngine.getSuggestions(
            currentWord = activeWord,
            previousWord = prevWord,
            personalWords = data.personalWords,
            userBigrams = data.userBigrams,
            keyCenters = keyCenters,
            autoCorrectEnabled = data.settings.autoCorrectEnabled
        )
    }

    private fun applyShiftCase(rawKey: String): String {
        if (rawKey.length != 1) return rawKey
        return when (_shiftMode.value) {
            ShiftMode.OFF -> rawKey.lowercase()
            ShiftMode.ONCE, ShiftMode.CAPS_LOCK -> rawKey.uppercase()
        }
    }

    private fun applyShiftForWord(word: String): String {
        return when (_shiftMode.value) {
            ShiftMode.OFF -> word
            ShiftMode.ONCE -> word.replaceFirstChar { it.uppercase() }
            ShiftMode.CAPS_LOCK -> word.uppercase()
        }
    }

    fun isCurrentWordUnknown(): Boolean {
        val word = _currentWord.value.trim()
        if (word.length < 2) return false
        return !KeyboardEngine.isKnownWord(word, panelData.value.personalWords)
    }
}
