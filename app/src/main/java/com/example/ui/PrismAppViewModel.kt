package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BigramEntity
import com.example.data.db.ClipboardClipEntity
import com.example.data.db.CustomLayoutEntity
import com.example.data.db.PersonalWordEntity
import com.example.data.db.PrismKeysRepository
import com.example.data.db.SavedEmojiMixEntity
import com.example.data.prefs.KeyboardSettings
import com.example.keyboard.ui.KeyboardInputBridge
import com.example.keyboard.ui.KeyboardSessionController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaygroundMessage(
    val id: Long = System.nanoTime(),
    val text: String = "",
    val stickerBitmap: Bitmap? = null,
    val label: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class ComposerBufferState(
    val fullText: String = "",
    val cursor: Int = 0,
    val composingStart: Int = -1,
    val composingEnd: Int = -1,
    val selectionAnchor: Int = -1
) {
    val selectionRange: IntRange?
        get() {
            if (selectionAnchor < 0 || selectionAnchor == cursor) return null
            val start = minOf(selectionAnchor, cursor).coerceIn(0, fullText.length)
            val end = maxOf(selectionAnchor, cursor).coerceIn(0, fullText.length)
            return if (start < end) start until end else null
        }
}

data class SystemImeStatus(
    val isEnabledInSettings: Boolean = false,
    val isSelectedAsDefault: Boolean = false
)

class PrismAppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PrismKeysRepository.getInstance(application)

    val settings: StateFlow<KeyboardSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KeyboardSettings())

    val personalWords: StateFlow<List<PersonalWordEntity>> = repository.personalWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedEmojiMixes: StateFlow<List<SavedEmojiMixEntity>> = repository.savedEmojiMixes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customLayouts: StateFlow<List<CustomLayoutEntity>> = repository.customLayouts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userBigrams: StateFlow<List<BigramEntity>> = repository.userBigrams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clipboardClips: StateFlow<List<ClipboardClipEntity>> = repository.clipboardClips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _composer = MutableStateFlow(ComposerBufferState())
    val composer: StateFlow<ComposerBufferState> = _composer.asStateFlow()

    private val _messages = MutableStateFlow<List<PlaygroundMessage>>(emptyList())
    val messages: StateFlow<List<PlaygroundMessage>> = _messages.asStateFlow()

    private val _imeStatus = MutableStateFlow(SystemImeStatus())
    val imeStatus: StateFlow<SystemImeStatus> = _imeStatus.asStateFlow()

    var onRequestMicPermission: (() -> Unit)? = null

    val keyboardController = KeyboardSessionController(
        context = application,
        scope = viewModelScope,
        bridge = object : KeyboardInputBridge {
            override fun commitText(text: String) {
                _composer.update { st ->
                    val sel = st.selectionRange
                    if (sel != null) {
                        val before = st.fullText.substring(0, sel.first)
                        val after = st.fullText.substring(sel.last + 1)
                        val next = before + text + after
                        ComposerBufferState(
                            fullText = next,
                            cursor = before.length + text.length
                        )
                    } else if (st.composingStart >= 0 && st.composingEnd >= st.composingStart) {
                        val before = st.fullText.substring(0, st.composingStart)
                        val after = st.fullText.substring(st.composingEnd.coerceAtMost(st.fullText.length))
                        val next = before + text + after
                        ComposerBufferState(
                            fullText = next,
                            cursor = before.length + text.length
                        )
                    } else {
                        val c = st.cursor.coerceIn(0, st.fullText.length)
                        val before = st.fullText.substring(0, c)
                        val after = st.fullText.substring(c)
                        val next = before + text + after
                        ComposerBufferState(
                            fullText = next,
                            cursor = c + text.length
                        )
                    }
                }
            }

            override fun setComposingText(text: String) {
                _composer.update { st ->
                    val sel = st.selectionRange
                    val start = sel?.first ?: if (st.composingStart >= 0) st.composingStart else st.cursor
                    val end = sel?.let { it.last + 1 } ?: if (st.composingEnd >= start) st.composingEnd else st.cursor
                    val safeStart = start.coerceIn(0, st.fullText.length)
                    val safeEnd = end.coerceIn(safeStart, st.fullText.length)
                    val before = st.fullText.substring(0, safeStart)
                    val after = st.fullText.substring(safeEnd)
                    val next = before + text + after
                    ComposerBufferState(
                        fullText = next,
                        cursor = safeStart + text.length,
                        composingStart = if (text.isEmpty()) -1 else safeStart,
                        composingEnd = if (text.isEmpty()) -1 else safeStart + text.length
                    )
                }
            }

            override fun finishComposingText() {
                _composer.update { it.copy(composingStart = -1, composingEnd = -1) }
            }

            override fun deleteBackward(count: Int) {
                _composer.update { st ->
                    val sel = st.selectionRange
                    if (sel != null) {
                        val next = st.fullText.removeRange(sel.first, sel.last + 1)
                        return@update ComposerBufferState(fullText = next, cursor = sel.first)
                    }
                    val c = st.cursor.coerceIn(0, st.fullText.length)
                    if (c == 0) return@update st
                    val removeCount = count.coerceAtMost(c)
                    val next = st.fullText.removeRange(c - removeCount, c)
                    ComposerBufferState(
                        fullText = next,
                        cursor = c - removeCount
                    )
                }
            }

            override fun getTextBeforeCursor(maxChars: Int): String {
                val st = _composer.value
                val c = st.cursor.coerceIn(0, st.fullText.length)
                return st.fullText.substring((c - maxChars).coerceAtLeast(0), c)
            }

            override fun getSelectedOrComposingText(): String? {
                val st = _composer.value
                val sel = st.selectionRange
                if (sel != null) {
                    return st.fullText.substring(sel.first, sel.last + 1)
                }
                return st.fullText
            }

            override fun moveCursorBy(delta: Int) {
                moveCursorStep(delta, select = false)
            }

            override fun moveCursorStep(delta: Int, select: Boolean) {
                _composer.update { st ->
                    val anchor = if (select) {
                        if (st.selectionAnchor >= 0) st.selectionAnchor else st.cursor
                    } else -1
                    val nextCursor = (st.cursor + delta).coerceIn(0, st.fullText.length)
                    st.copy(
                        cursor = nextCursor,
                        selectionAnchor = if (select && anchor != nextCursor) anchor else -1,
                        composingStart = -1,
                        composingEnd = -1
                    )
                }
            }

            override fun moveCursorVertical(direction: Int, select: Boolean) {
                _composer.update { st ->
                    val text = st.fullText
                    val cur = st.cursor.coerceIn(0, text.length)
                    val anchor = if (select) {
                        if (st.selectionAnchor >= 0) st.selectionAnchor else cur
                    } else -1

                    val lineStart = text.lastIndexOf('\n', (cur - 1).coerceAtLeast(0))
                        .let { if (cur == 0 || it < 0) 0 else it + 1 }
                    val col = cur - lineStart

                    val nextCursor = if (direction < 0) {
                        if (lineStart == 0) 0
                        else {
                            val prevLineEnd = lineStart - 1
                            val prevLineStart = text.lastIndexOf('\n', (prevLineEnd - 1).coerceAtLeast(0))
                                .let { if (prevLineEnd == 0 || it < 0) 0 else it + 1 }
                            (prevLineStart + col).coerceAtMost(prevLineEnd)
                        }
                    } else {
                        val lineEnd = text.indexOf('\n', cur).let { if (it < 0) text.length else it }
                        if (lineEnd >= text.length) text.length
                        else {
                            val nextLineStart = lineEnd + 1
                            val nextLineEnd = text.indexOf('\n', nextLineStart).let { if (it < 0) text.length else it }
                            (nextLineStart + col).coerceAtMost(nextLineEnd)
                        }
                    }

                    st.copy(
                        cursor = nextCursor,
                        selectionAnchor = if (select && anchor != nextCursor) anchor else -1,
                        composingStart = -1,
                        composingEnd = -1
                    )
                }
            }

            override fun moveCursorWord(direction: Int, select: Boolean) {
                _composer.update { st ->
                    val text = st.fullText
                    var pos = st.cursor.coerceIn(0, text.length)
                    val anchor = if (select) {
                        if (st.selectionAnchor >= 0) st.selectionAnchor else pos
                    } else -1

                    if (direction < 0) {
                        while (pos > 0 && text[pos - 1].isWhitespace()) pos--
                        while (pos > 0 && !text[pos - 1].isWhitespace()) pos--
                    } else {
                        while (pos < text.length && !text[pos].isWhitespace()) pos++
                        while (pos < text.length && text[pos].isWhitespace()) pos++
                    }

                    st.copy(
                        cursor = pos,
                        selectionAnchor = if (select && anchor != pos) anchor else -1,
                        composingStart = -1,
                        composingEnd = -1
                    )
                }
            }

            override fun moveCursorLineEdge(toEnd: Boolean, select: Boolean) {
                _composer.update { st ->
                    val text = st.fullText
                    val cur = st.cursor.coerceIn(0, text.length)
                    val anchor = if (select) {
                        if (st.selectionAnchor >= 0) st.selectionAnchor else cur
                    } else -1
                    val target = if (toEnd) {
                        text.indexOf('\n', cur).let { if (it < 0) text.length else it }
                    } else {
                        text.lastIndexOf('\n', (cur - 1).coerceAtLeast(0))
                            .let { if (cur == 0 || it < 0) 0 else it + 1 }
                    }
                    st.copy(
                        cursor = target,
                        selectionAnchor = if (select && anchor != target) anchor else -1,
                        composingStart = -1,
                        composingEnd = -1
                    )
                }
            }

            override fun selectAllText() {
                _composer.update { st ->
                    if (st.fullText.isEmpty()) st
                    else st.copy(
                        selectionAnchor = 0,
                        cursor = st.fullText.length,
                        composingStart = -1,
                        composingEnd = -1
                    )
                }
            }

            override fun cutSelection(): String? {
                val st = _composer.value
                val sel = st.selectionRange ?: return null
                val cut = st.fullText.substring(sel.first, sel.last + 1)
                val next = st.fullText.removeRange(sel.first, sel.last + 1)
                _composer.value = ComposerBufferState(fullText = next, cursor = sel.first)
                return cut
            }

            override fun copySelection(): String? {
                val st = _composer.value
                val sel = st.selectionRange
                if (sel != null) {
                    return st.fullText.substring(sel.first, sel.last + 1)
                }
                return st.fullText.takeIf { it.isNotBlank() }
            }

            override fun replaceTargetText(original: String, replacement: String) {
                _composer.update { st ->
                    val sel = st.selectionRange
                    if (sel != null) {
                        val before = st.fullText.substring(0, sel.first)
                        val after = st.fullText.substring(sel.last + 1)
                        return@update ComposerBufferState(
                            fullText = before + replacement + after,
                            cursor = before.length + replacement.length
                        )
                    }
                    val cur = st.cursor.coerceIn(0, st.fullText.length)
                    val beforeCursor = st.fullText.substring(0, cur)
                    val afterCursor = st.fullText.substring(cur)
                    if (original.isNotEmpty() && beforeCursor.endsWith(original)) {
                        val kept = beforeCursor.dropLast(original.length)
                        ComposerBufferState(
                            fullText = kept + replacement + afterCursor,
                            cursor = kept.length + replacement.length
                        )
                    } else if (original.isNotEmpty() && st.fullText.trim() == original.trim()) {
                        ComposerBufferState(
                            fullText = replacement,
                            cursor = replacement.length
                        )
                    } else {
                        ComposerBufferState(
                            fullText = beforeCursor + replacement + afterCursor,
                            cursor = cur + replacement.length
                        )
                    }
                }
            }

            override fun performEnter() {
                sendComposerMessage()
            }

            override fun commitSticker(bitmap: Bitmap, fallbackEmoji: String, label: String) {
                _messages.update { list ->
                    list + PlaygroundMessage(
                        stickerBitmap = bitmap,
                        label = label
                    )
                }
            }

            override fun switchToNextSystemIme() = Unit

            override fun canSwitchSystemIme(): Boolean = false

            override fun requestVoicePermissionIfNeeded(): Boolean {
                onRequestMicPermission?.invoke()
                return true
            }
        }
    )

    init {
        refreshImeStatus()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        val defaultIme = try {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        } catch (_: Exception) {
            ""
        }
        _imeStatus.value = SystemImeStatus(
            isEnabledInSettings = enabled,
            isSelectedAsDefault = defaultIme.startsWith(pkg)
        )
    }

    fun openSystemImeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun showSystemImePicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    fun sendComposerMessage() {
        val text = _composer.value.fullText.trim()
        if (text.isEmpty()) return
        _messages.update { it + PlaygroundMessage(text = text) }
        _composer.value = ComposerBufferState()
        keyboardController.resetComposingForNewField()
    }

    fun clearPlaygroundMessages() {
        _messages.value = emptyList()
    }

    fun setActiveLayout(layoutId: String) {
        viewModelScope.launch { repository.preferences.setActiveLayout(layoutId) }
    }

    fun saveCustomLayout(id: Long = 0L, name: String, row1: String, row2: String, row3: String) {
        viewModelScope.launch {
            val savedId = repository.saveCustomLayout(id, name, row1, row2, row3)
            repository.preferences.setActiveLayout("custom_$savedId")
        }
    }

    fun deleteCustomLayout(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomLayout(id)
            if (settings.value.activeLayoutId == "custom_$id") {
                repository.preferences.setActiveLayout("qwerty")
            }
        }
    }

    fun setActiveTheme(themeId: String) {
        viewModelScope.launch { repository.preferences.setActiveTheme(themeId) }
    }

    fun updateCustomColors(bgHex: Long? = null, keyHex: Long? = null, accentHex: Long? = null, textHex: Long? = null) {
        viewModelScope.launch {
            repository.preferences.updateCustomColors(bgHex, keyHex, accentHex, textHex)
        }
    }

    fun updateStylePreferences(
        keyCornerRadiusDp: Float? = null,
        showKeyBorders: Boolean? = null,
        showNumberRow: Boolean? = null,
        hapticFeedback: Boolean? = null,
        soundOnKeypress: Boolean? = null,
        popupOnKeypress: Boolean? = null,
        doubleSpacePeriod: Boolean? = null,
        autoCapitalize: Boolean? = null,
        autoCorrectEnabled: Boolean? = null,
        gestureTypingEnabled: Boolean? = null,
        holdForSymbolsEnabled: Boolean? = null,
        backspaceSwipeDeleteEnabled: Boolean? = null,
        keyboardHeightScale: Float? = null,
        horizontalKeyGapDp: Float? = null,
        verticalKeyGapDp: Float? = null,
        keyboardBottomPaddingDp: Float? = null,
        keyFontSizeSp: Float? = null,
        spacebarWidthWeight: Float? = null,
        bottomLeftKey: String? = null,
        bottomRightKey: String? = null,
        showEmojiKeyOnBottomRow: Boolean? = null,
        leftHandedBottomRow: Boolean? = null,
        oneHandedMode: com.example.data.prefs.OneHandedMode? = null,
        showSuggestionStrip: Boolean? = null,
        showAiButtonInStrip: Boolean? = null,
        toolbarFeatureOrder: List<String>? = null,
        enabledToolbarFeatures: Set<String>? = null
    ) {
        viewModelScope.launch {
            repository.preferences.updateStylePreferences(
                keyCornerRadiusDp = keyCornerRadiusDp,
                showKeyBorders = showKeyBorders,
                showNumberRow = showNumberRow,
                hapticFeedback = hapticFeedback,
                soundOnKeypress = soundOnKeypress,
                popupOnKeypress = popupOnKeypress,
                doubleSpacePeriod = doubleSpacePeriod,
                autoCapitalize = autoCapitalize,
                autoCorrectEnabled = autoCorrectEnabled,
                gestureTypingEnabled = gestureTypingEnabled,
                holdForSymbolsEnabled = holdForSymbolsEnabled,
                backspaceSwipeDeleteEnabled = backspaceSwipeDeleteEnabled,
                keyboardHeightScale = keyboardHeightScale,
                horizontalKeyGapDp = horizontalKeyGapDp,
                verticalKeyGapDp = verticalKeyGapDp,
                keyboardBottomPaddingDp = keyboardBottomPaddingDp,
                keyFontSizeSp = keyFontSizeSp,
                spacebarWidthWeight = spacebarWidthWeight,
                bottomLeftKey = bottomLeftKey,
                bottomRightKey = bottomRightKey,
                showEmojiKeyOnBottomRow = showEmojiKeyOnBottomRow,
                leftHandedBottomRow = leftHandedBottomRow,
                oneHandedMode = oneHandedMode,
                showSuggestionStrip = showSuggestionStrip,
                showAiButtonInStrip = showAiButtonInStrip,
                toolbarFeatureOrder = toolbarFeatureOrder,
                enabledToolbarFeatures = enabledToolbarFeatures
            )
        }
    }

    fun resetSizingAndSpacing() {
        viewModelScope.launch { repository.preferences.resetSizingAndSpacing() }
    }

    fun toggleToolbarFeature(featureId: String) {
        val current = settings.value.enabledToolbarFeatures
        val next = if (featureId in current) {
            if (current.size <= 1) return
            current - featureId
        } else {
            current + featureId
        }
        updateStylePreferences(enabledToolbarFeatures = next)
    }

    fun moveToolbarFeature(featureId: String, direction: Int) {
        val list = settings.value.toolbarFeatureOrder.toMutableList()
        val idx = list.indexOf(featureId)
        val target = idx + direction
        if (idx >= 0 && target in list.indices) {
            val item = list.removeAt(idx)
            list.add(target, item)
            updateStylePreferences(toolbarFeatureOrder = list)
        }
    }

    fun resetToolbarDefaults() {
        updateStylePreferences(
            toolbarFeatureOrder = com.example.data.prefs.ToolbarFeatureIds.defaultOrder,
            enabledToolbarFeatures = com.example.data.prefs.ToolbarFeatureIds.defaultPinned
        )
    }

    fun addPersonalWord(word: String, shortcut: String) {
        viewModelScope.launch { repository.addOrUpdatePersonalWord(word, shortcut) }
    }

    fun deletePersonalWord(id: Long) {
        viewModelScope.launch { repository.deletePersonalWord(id) }
    }

    fun clearBigrams() {
        viewModelScope.launch { repository.clearLearnedBigrams() }
    }

    fun deleteEmojiMix(id: Long) {
        viewModelScope.launch { repository.deleteEmojiMix(id) }
    }

    fun saveOrPinClip(text: String, pinned: Boolean = true) {
        keyboardController.copyTextToClipboard(text, pinImmediately = pinned)
    }

    fun copyCurrentPlaygroundInput(pinImmediately: Boolean = false) {
        keyboardController.copyFromCurrentInput(pinImmediately = pinImmediately)
    }

    fun toggleClipPin(clip: ClipboardClipEntity) {
        keyboardController.toggleClipPin(clip)
    }

    fun deleteClip(id: Long) {
        viewModelScope.launch { repository.deleteClip(id) }
    }

    fun clearUnpinnedClips() {
        keyboardController.clearUnpinnedClips()
    }

    override fun onCleared() {
        keyboardController.dispose()
        super.onCleared()
    }
}
