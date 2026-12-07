package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "prismkeys_prefs"
)

enum class OneHandedMode {
    OFF,
    LEFT,
    RIGHT
}

object ToolbarFeatureIds {
    const val KEYS = "KEYS"
    const val TEXT_EDIT = "TEXT_EDIT"
    const val TRANSLATE = "TRANSLATE"
    const val EMOJI = "EMOJI"
    const val MIXER = "MIXER"
    const val CLIPBOARD = "CLIPBOARD"
    const val REWRITE = "REWRITE"
    const val NUMPAD = "NUMPAD"
    const val LAYOUTS = "LAYOUTS"
    const val THEMES = "THEMES"
    const val VOICE = "VOICE"

    val defaultOrder: List<String> = listOf(
        KEYS,
        TEXT_EDIT,
        TRANSLATE,
        EMOJI,
        MIXER,
        CLIPBOARD,
        REWRITE,
        NUMPAD,
        LAYOUTS,
        THEMES,
        VOICE
    )

    val defaultPinned: Set<String> = setOf(
        KEYS,
        TEXT_EDIT,
        TRANSLATE,
        EMOJI,
        MIXER,
        CLIPBOARD,
        REWRITE,
        VOICE
    )

    fun labelFor(id: String): String = when (id) {
        KEYS -> "Keyboard"
        TEXT_EDIT -> "Text Edit"
        TRANSLATE -> "Translate"
        EMOJI -> "Emojis"
        MIXER -> "Emoji Mixer"
        CLIPBOARD -> "Clipboard"
        REWRITE -> "Rewrite"
        NUMPAD -> "Num Pad"
        LAYOUTS -> "Layouts"
        THEMES -> "Themes"
        VOICE -> "Voice"
        else -> id
    }
}

data class KeyboardSettings(
    val activeLayoutId: String = "qwerty",
    val activeThemeId: String = "prism_midnight",
    val customBgHex: Long = 0xFF101322L,
    val customKeyHex: Long = 0xFF1E243BL,
    val customAccentHex: Long = 0xFF38BDF8L,
    val customTextHex: Long = 0xFFF1F5F9L,
    val keyCornerRadiusDp: Float = 10f,
    val showKeyBorders: Boolean = true,
    val showNumberRow: Boolean = true,
    val hapticFeedback: Boolean = true,
    val soundOnKeypress: Boolean = false,
    val popupOnKeypress: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val autoCapitalize: Boolean = true,
    val autoCorrectEnabled: Boolean = true,
    val gestureTypingEnabled: Boolean = true,
    val holdForSymbolsEnabled: Boolean = true,
    val backspaceSwipeDeleteEnabled: Boolean = true,
    val keyboardHeightScale: Float = 1.0f,
    val horizontalKeyGapDp: Float = 4f,
    val verticalKeyGapDp: Float = 6f,
    val keyboardBottomPaddingDp: Float = 4f,
    val keyFontSizeSp: Float = 19f,
    val spacebarWidthWeight: Float = 3.8f,
    val bottomLeftKey: String = ",",
    val bottomRightKey: String = ".",
    val showEmojiKeyOnBottomRow: Boolean = true,
    val leftHandedBottomRow: Boolean = false,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val showSuggestionStrip: Boolean = true,
    val showAiButtonInStrip: Boolean = true,
    val toolbarFeatureOrder: List<String> = ToolbarFeatureIds.defaultOrder,
    val enabledToolbarFeatures: Set<String> = ToolbarFeatureIds.defaultPinned,
    val translateSourceLang: String = "Auto-detect",
    val translateTargetLang: String = "Spanish",
    val recentEmojis: List<String> = listOf("😂", "🔥", "❤️", "✨", "😎", "🚀", "🙌", "🥳", "💡", "🫶")
)

class KeyboardPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_LAYOUT_ID = stringPreferencesKey("active_layout_id")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val CUSTOM_BG_HEX = longPreferencesKey("custom_bg_hex")
        val CUSTOM_KEY_HEX = longPreferencesKey("custom_key_hex")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val CUSTOM_TEXT_HEX = longPreferencesKey("custom_text_hex")
        val KEY_CORNER_RADIUS = floatPreferencesKey("key_corner_radius")
        val SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SOUND_ON_KEYPRESS = booleanPreferencesKey("sound_on_keypress")
        val POPUP_ON_KEYPRESS = booleanPreferencesKey("popup_on_keypress")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val AUTO_CORRECT = booleanPreferencesKey("auto_correct")
        val GESTURE_TYPING = booleanPreferencesKey("gesture_typing")
        val HOLD_FOR_SYMBOLS = booleanPreferencesKey("hold_for_symbols")
        val BACKSPACE_SWIPE_DELETE = booleanPreferencesKey("backspace_swipe_delete")
        val KEYBOARD_HEIGHT_SCALE = floatPreferencesKey("keyboard_height_scale")
        val HORIZONTAL_KEY_GAP = floatPreferencesKey("horizontal_key_gap")
        val VERTICAL_KEY_GAP = floatPreferencesKey("vertical_key_gap")
        val BOTTOM_PADDING = floatPreferencesKey("keyboard_bottom_padding")
        val KEY_FONT_SIZE = floatPreferencesKey("key_font_size")
        val SPACEBAR_WEIGHT = floatPreferencesKey("spacebar_weight")
        val BOTTOM_LEFT_KEY = stringPreferencesKey("bottom_left_key")
        val BOTTOM_RIGHT_KEY = stringPreferencesKey("bottom_right_key")
        val SHOW_EMOJI_BOTTOM = booleanPreferencesKey("show_emoji_bottom")
        val LEFT_HANDED_BOTTOM = booleanPreferencesKey("left_handed_bottom")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val SHOW_SUGGESTION_STRIP = booleanPreferencesKey("show_suggestion_strip")
        val SHOW_AI_BUTTON = booleanPreferencesKey("show_ai_button")
        val TOOLBAR_FEATURE_ORDER = stringPreferencesKey("toolbar_feature_order")
        val ENABLED_TOOLBAR_FEATURES = stringPreferencesKey("enabled_toolbar_features")
        val TRANSLATE_SOURCE = stringPreferencesKey("translate_source")
        val TRANSLATE_TARGET = stringPreferencesKey("translate_target")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { prefs ->
        val recentsRaw = prefs[Keys.RECENT_EMOJIS]
        val recents = if (recentsRaw.isNullOrBlank()) {
            KeyboardSettings().recentEmojis
        } else {
            recentsRaw.split("|").filter { it.isNotBlank() }
        }
        val orderRaw = prefs[Keys.TOOLBAR_FEATURE_ORDER]
        val order = if (orderRaw.isNullOrBlank()) {
            ToolbarFeatureIds.defaultOrder
        } else {
            val parsed = orderRaw.split("|").filter { it in ToolbarFeatureIds.defaultOrder }
            (parsed + ToolbarFeatureIds.defaultOrder.filterNot { it in parsed }).distinct()
        }
        val enabledRaw = prefs[Keys.ENABLED_TOOLBAR_FEATURES]
        val enabled = if (enabledRaw == null) {
            ToolbarFeatureIds.defaultPinned
        } else {
            enabledRaw.split("|").filter { it in ToolbarFeatureIds.defaultOrder }.toSet()
                .ifEmpty { ToolbarFeatureIds.defaultPinned }
        }
        val oneHanded = prefs[Keys.ONE_HANDED_MODE]?.let { raw ->
            OneHandedMode.entries.firstOrNull { it.name == raw }
        } ?: OneHandedMode.OFF

        KeyboardSettings(
            activeLayoutId = prefs[Keys.ACTIVE_LAYOUT_ID] ?: "qwerty",
            activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: "prism_midnight",
            customBgHex = prefs[Keys.CUSTOM_BG_HEX] ?: 0xFF101322L,
            customKeyHex = prefs[Keys.CUSTOM_KEY_HEX] ?: 0xFF1E243BL,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: 0xFF38BDF8L,
            customTextHex = prefs[Keys.CUSTOM_TEXT_HEX] ?: 0xFFF1F5F9L,
            keyCornerRadiusDp = prefs[Keys.KEY_CORNER_RADIUS] ?: 10f,
            showKeyBorders = prefs[Keys.SHOW_KEY_BORDERS] ?: true,
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            soundOnKeypress = prefs[Keys.SOUND_ON_KEYPRESS] ?: false,
            popupOnKeypress = prefs[Keys.POPUP_ON_KEYPRESS] ?: true,
            doubleSpacePeriod = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
            autoCapitalize = prefs[Keys.AUTO_CAPITALIZE] ?: true,
            autoCorrectEnabled = prefs[Keys.AUTO_CORRECT] ?: true,
            gestureTypingEnabled = prefs[Keys.GESTURE_TYPING] ?: true,
            holdForSymbolsEnabled = prefs[Keys.HOLD_FOR_SYMBOLS] ?: true,
            backspaceSwipeDeleteEnabled = prefs[Keys.BACKSPACE_SWIPE_DELETE] ?: true,
            keyboardHeightScale = prefs[Keys.KEYBOARD_HEIGHT_SCALE] ?: 1.0f,
            horizontalKeyGapDp = prefs[Keys.HORIZONTAL_KEY_GAP] ?: 4f,
            verticalKeyGapDp = prefs[Keys.VERTICAL_KEY_GAP] ?: 6f,
            keyboardBottomPaddingDp = prefs[Keys.BOTTOM_PADDING] ?: 4f,
            keyFontSizeSp = prefs[Keys.KEY_FONT_SIZE] ?: 19f,
            spacebarWidthWeight = prefs[Keys.SPACEBAR_WEIGHT] ?: 3.8f,
            bottomLeftKey = prefs[Keys.BOTTOM_LEFT_KEY] ?: ",",
            bottomRightKey = prefs[Keys.BOTTOM_RIGHT_KEY] ?: ".",
            showEmojiKeyOnBottomRow = prefs[Keys.SHOW_EMOJI_BOTTOM] ?: true,
            leftHandedBottomRow = prefs[Keys.LEFT_HANDED_BOTTOM] ?: false,
            oneHandedMode = oneHanded,
            showSuggestionStrip = prefs[Keys.SHOW_SUGGESTION_STRIP] ?: true,
            showAiButtonInStrip = prefs[Keys.SHOW_AI_BUTTON] ?: true,
            toolbarFeatureOrder = order,
            enabledToolbarFeatures = enabled,
            translateSourceLang = prefs[Keys.TRANSLATE_SOURCE] ?: "Auto-detect",
            translateTargetLang = prefs[Keys.TRANSLATE_TARGET] ?: "Spanish",
            recentEmojis = recents
        )
    }

    suspend fun setActiveLayout(layoutId: String) {
        context.keyboardDataStore.edit { it[Keys.ACTIVE_LAYOUT_ID] = layoutId }
    }

    suspend fun setActiveTheme(themeId: String) {
        context.keyboardDataStore.edit { it[Keys.ACTIVE_THEME_ID] = themeId }
    }

    suspend fun updateCustomColors(
        bgHex: Long? = null,
        keyHex: Long? = null,
        accentHex: Long? = null,
        textHex: Long? = null
    ) {
        context.keyboardDataStore.edit { prefs ->
            bgHex?.let { prefs[Keys.CUSTOM_BG_HEX] = it }
            keyHex?.let { prefs[Keys.CUSTOM_KEY_HEX] = it }
            accentHex?.let { prefs[Keys.CUSTOM_ACCENT_HEX] = it }
            textHex?.let { prefs[Keys.CUSTOM_TEXT_HEX] = it }
            prefs[Keys.ACTIVE_THEME_ID] = "custom"
        }
    }

    suspend fun updateStylePreferences(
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
        oneHandedMode: OneHandedMode? = null,
        showSuggestionStrip: Boolean? = null,
        showAiButtonInStrip: Boolean? = null,
        toolbarFeatureOrder: List<String>? = null,
        enabledToolbarFeatures: Set<String>? = null
    ) {
        context.keyboardDataStore.edit { prefs ->
            keyCornerRadiusDp?.let { prefs[Keys.KEY_CORNER_RADIUS] = it }
            showKeyBorders?.let { prefs[Keys.SHOW_KEY_BORDERS] = it }
            showNumberRow?.let { prefs[Keys.SHOW_NUMBER_ROW] = it }
            hapticFeedback?.let { prefs[Keys.HAPTIC_FEEDBACK] = it }
            soundOnKeypress?.let { prefs[Keys.SOUND_ON_KEYPRESS] = it }
            popupOnKeypress?.let { prefs[Keys.POPUP_ON_KEYPRESS] = it }
            doubleSpacePeriod?.let { prefs[Keys.DOUBLE_SPACE_PERIOD] = it }
            autoCapitalize?.let { prefs[Keys.AUTO_CAPITALIZE] = it }
            autoCorrectEnabled?.let { prefs[Keys.AUTO_CORRECT] = it }
            gestureTypingEnabled?.let { prefs[Keys.GESTURE_TYPING] = it }
            holdForSymbolsEnabled?.let { prefs[Keys.HOLD_FOR_SYMBOLS] = it }
            backspaceSwipeDeleteEnabled?.let { prefs[Keys.BACKSPACE_SWIPE_DELETE] = it }
            keyboardHeightScale?.let { prefs[Keys.KEYBOARD_HEIGHT_SCALE] = it }
            horizontalKeyGapDp?.let { prefs[Keys.HORIZONTAL_KEY_GAP] = it }
            verticalKeyGapDp?.let { prefs[Keys.VERTICAL_KEY_GAP] = it }
            keyboardBottomPaddingDp?.let { prefs[Keys.BOTTOM_PADDING] = it }
            keyFontSizeSp?.let { prefs[Keys.KEY_FONT_SIZE] = it }
            spacebarWidthWeight?.let { prefs[Keys.SPACEBAR_WEIGHT] = it }
            bottomLeftKey?.let { prefs[Keys.BOTTOM_LEFT_KEY] = it }
            bottomRightKey?.let { prefs[Keys.BOTTOM_RIGHT_KEY] = it }
            showEmojiKeyOnBottomRow?.let { prefs[Keys.SHOW_EMOJI_BOTTOM] = it }
            leftHandedBottomRow?.let { prefs[Keys.LEFT_HANDED_BOTTOM] = it }
            oneHandedMode?.let { prefs[Keys.ONE_HANDED_MODE] = it.name }
            showSuggestionStrip?.let { prefs[Keys.SHOW_SUGGESTION_STRIP] = it }
            showAiButtonInStrip?.let { prefs[Keys.SHOW_AI_BUTTON] = it }
            toolbarFeatureOrder?.let { prefs[Keys.TOOLBAR_FEATURE_ORDER] = it.joinToString("|") }
            enabledToolbarFeatures?.let { prefs[Keys.ENABLED_TOOLBAR_FEATURES] = it.joinToString("|") }
        }
    }

    suspend fun resetSizingAndSpacing() {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.KEY_CORNER_RADIUS] = 10f
            prefs[Keys.KEYBOARD_HEIGHT_SCALE] = 1.0f
            prefs[Keys.HORIZONTAL_KEY_GAP] = 4f
            prefs[Keys.VERTICAL_KEY_GAP] = 6f
            prefs[Keys.BOTTOM_PADDING] = 4f
            prefs[Keys.KEY_FONT_SIZE] = 19f
            prefs[Keys.SPACEBAR_WEIGHT] = 3.8f
        }
    }

    suspend fun setTranslationLanguages(source: String, target: String) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.TRANSLATE_SOURCE] = source
            prefs[Keys.TRANSLATE_TARGET] = target
        }
    }

    suspend fun recordRecentEmoji(emoji: String) {
        context.keyboardDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJIS]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: KeyboardSettings().recentEmojis
            val updated = (listOf(emoji) + current.filterNot { it == emoji }).take(24)
            prefs[Keys.RECENT_EMOJIS] = updated.joinToString("|")
        }
    }
}
