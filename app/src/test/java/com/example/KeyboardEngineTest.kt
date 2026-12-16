package com.example

import com.example.data.db.BigramEntity
import com.example.data.db.ClipboardClipEntity
import com.example.data.db.CustomLayoutEntity
import com.example.data.db.PersonalWordEntity
import com.example.data.prefs.KeyboardSettings
import com.example.data.prefs.OneHandedMode
import com.example.data.prefs.ToolbarFeatureIds
import com.example.keyboard.emoji.EmojiCatalog
import com.example.keyboard.emoji.EmojiCategory
import com.example.keyboard.emoji.EmojiKitchenRepository
import com.example.keyboard.emoji.EmojiMixStyle
import com.example.keyboard.emoji.EmojiMixerEngine
import com.example.keyboard.model.KeyCenter
import com.example.keyboard.model.KeyboardEngine
import com.example.keyboard.model.KeyboardLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEngineTest {

    @Test
    fun layoutsResolveQwertyAzertyAndCustom() {
        val qwerty = KeyboardLayouts.resolveLayout("qwerty", emptyList())
        assertEquals("q", qwerty.rows[0][0])

        val azerty = KeyboardLayouts.resolveLayout("azerty", emptyList())
        assertEquals("a", azerty.rows[0][0])
        assertEquals("z", azerty.rows[0][1])

        val custom = CustomLayoutEntity(
            id = 42L,
            name = "ABC Grid",
            row1 = "a b c d e",
            row2 = "f g h i j",
            row3 = "k l m n o"
        )
        val resolvedCustom = KeyboardLayouts.resolveLayout("custom_42", listOf(custom))
        assertEquals("ABC Grid", resolvedCustom.name)
        assertEquals(listOf("a", "b", "c", "d", "e"), resolvedCustom.rows[0])
    }

    @Test
    fun autocorrectAndShortcutExpansionWork() {
        val personal = listOf(
            PersonalWordEntity(id = 1, word = "On my way!", shortcut = "omw", frequency = 30),
            PersonalWordEntity(id = 2, word = "PrismKeys", shortcut = "", frequency = 40)
        )

        val shortcutSuggestions = KeyboardEngine.getSuggestions(
            currentWord = "omw",
            previousWord = "",
            personalWords = personal,
            userBigrams = emptyList(),
            keyCenters = emptyMap(),
            autoCorrectEnabled = true
        )
        assertEquals("On my way!", shortcutSuggestions.first().text)
        assertTrue(shortcutSuggestions.first().isShortcutExpansion)

        val typoSuggestions = KeyboardEngine.getSuggestions(
            currentWord = "teh",
            previousWord = "",
            personalWords = personal,
            userBigrams = emptyList(),
            keyCenters = emptyMap(),
            autoCorrectEnabled = true
        )
        assertTrue(typoSuggestions.any { it.text == "the" && it.isAutocorrect })
    }

    @Test
    fun contextPredictionsUseLearnedAndBuiltinBigrams() {
        val bigrams = listOf(
            BigramEntity(pairKey = "prismkeys|rocks", prevWord = "prismkeys", nextWord = "rocks", count = 5)
        )
        val suggestions = KeyboardEngine.getSuggestions(
            currentWord = "",
            previousWord = "prismkeys",
            personalWords = emptyList(),
            userBigrams = bigrams,
            keyCenters = emptyMap(),
            autoCorrectEnabled = true
        )
        assertEquals("rocks", suggestions.first().text)
    }

    @Test
    fun gestureDecoderMatchesKeyPath() {
        val centers = mapOf(
            "h" to KeyCenter("h", 500f, 100f),
            "e" to KeyCenter("e", 250f, 0f),
            "l" to KeyCenter("l", 800f, 100f),
            "o" to KeyCenter("o", 800f, 0f)
        )
        val trace = listOf(
            500f to 100f,
            375f to 50f,
            250f to 0f,
            525f to 50f,
            800f to 100f,
            800f to 50f,
            800f to 0f
        )
        val decoded = KeyboardEngine.decodeGesturePath(
            rawPoints = trace,
            keyCenters = centers,
            personalWords = emptyList(),
            previousWord = ""
        )
        assertTrue(decoded.any { it.text == "hello" })
    }

    @Test
    fun emojiMixerProducesSemanticAndCustomMixes() {
        val fieryHeart = EmojiMixerEngine.computeMixedEmojiText("❤️", "🔥", EmojiMixStyle.FUSION, "")
        assertEquals("❤️‍🔥", fieryHeart)

        val tagged = EmojiMixerEngine.computeMixedEmojiText("😎", "🚀", EmojiMixStyle.NEON, "VIP")
        assertTrue(tagged.contains("😎") && tagged.contains("🚀") && tagged.contains("VIP"))
    }

    @Test
    fun customizationDefaultsAreConsistent() {
        val defaults = KeyboardSettings()
        assertEquals(1.0f, defaults.keyboardHeightScale, 0.001f)
        assertEquals(4f, defaults.horizontalKeyGapDp, 0.001f)
        assertEquals(6f, defaults.verticalKeyGapDp, 0.001f)
        assertEquals(4f, defaults.keyboardBottomPaddingDp, 0.001f)
        assertEquals(",", defaults.bottomLeftKey)
        assertEquals(".", defaults.bottomRightKey)
        assertEquals(11, ToolbarFeatureIds.defaultOrder.size)
        assertEquals(8, ToolbarFeatureIds.defaultPinned.size)
        assertEquals(ToolbarFeatureIds.defaultOrder, defaults.toolbarFeatureOrder)
        assertEquals(ToolbarFeatureIds.defaultPinned, defaults.enabledToolbarFeatures)
        assertEquals(OneHandedMode.OFF, defaults.oneHandedMode)
        assertTrue(defaults.popupOnKeypress)
        assertTrue(defaults.doubleSpacePeriod)
        assertTrue(defaults.holdForSymbolsEnabled)
        assertTrue(defaults.backspaceSwipeDeleteEnabled)
        assertEquals(false, defaults.soundOnKeypress)
        assertEquals("Keyboard", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.KEYS))
        assertEquals("Text Edit", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.TEXT_EDIT))
        assertEquals("Translate", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.TRANSLATE))
        assertEquals("Clipboard", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.CLIPBOARD))
        assertEquals("Rewrite", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.REWRITE))
        assertEquals("Num Pad", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.NUMPAD))
        assertEquals("Voice", ToolbarFeatureIds.labelFor(ToolbarFeatureIds.VOICE))
    }

    @Test
    fun clipboardEntityDefaultsAndPinningWork() {
        val unpinned = ClipboardClipEntity(text = "Quick copy")
        assertEquals(0L, unpinned.id)
        assertEquals("Quick copy", unpinned.text)
        assertEquals(false, unpinned.isPinned)
        assertTrue(unpinned.createdAt > 0L)
        assertTrue(unpinned.lastUsedAt > 0L)

        val pinned = ClipboardClipEntity(id = 7L, text = "Saved address", isPinned = true)
        assertEquals(7L, pinned.id)
        assertEquals("Saved address", pinned.text)
        assertTrue(pinned.isPinned)
    }

    @Test
    fun emojiKitchenNormalizationAndStarterIndexWork() {
        assertEquals("❤", EmojiMixerEngine.normalizeEmoji("❤️"))
        assertEquals("❤|🔥", EmojiMixerEngine.pairKey("❤️", "🔥"))
        assertEquals(true, EmojiKitchenRepository.isPairInIndex("😃", "🔥"))
        assertEquals(true, EmojiKitchenRepository.isPairInIndex("🔥", "😃"))
    }

    @Test
    fun expandedEmojiCatalogCoversAllCategoriesAndSearch() {
        assertTrue(EmojiCatalog.allEmojis.size >= 450)
        assertEquals(EmojiCatalog.allEmojis.size, EmojiCatalog.mixablePalette.size)
        EmojiCategory.entries.forEach { category ->
            assertTrue(
                "Category $category should contain emojis",
                EmojiCatalog.allEmojis.any { it.category == category }
            )
        }
        assertTrue(EmojiCatalog.search("pizza").any { it.emoji == "🍕" })
        assertTrue(EmojiCatalog.search("guitar").any { it.emoji == "🎸" })
        assertTrue(EmojiCatalog.search("japan").any { it.emoji == "🇯🇵" })
    }

    @Test
    fun mathEvaluatorAndTrailingExtractorWork() {
        assertEquals("168", KeyboardEngine.evaluateMathExpression("24*7"))
        assertEquals("30", KeyboardEngine.evaluateMathExpression("(10 + 5) * 2"))
        assertEquals("30", KeyboardEngine.evaluateMathExpression("200 * 15%"))
        assertEquals("12.5", KeyboardEngine.evaluateMathExpression("25 / 2"))
        assertEquals(null, KeyboardEngine.evaluateMathExpression("10 / 0"))
        assertEquals(null, KeyboardEngine.evaluateMathExpression("10%3"))
        assertEquals(null, KeyboardEngine.evaluateMathExpression("42"))

        val extracted = KeyboardEngine.extractTrailingMathResult("Total is 12+8=")
        assertEquals("12+8=", extracted?.first)
        assertEquals("20", extracted?.second)

        val parenExtracted = KeyboardEngine.extractTrailingMathResult("Total is (10 + 5) * 2=")
        assertEquals("(10 + 5) * 2=", parenExtracted?.first)
        assertEquals("30", parenExtracted?.second)

        val percentExtracted = KeyboardEngine.extractTrailingMathResult("Sale 200*15%=")
        assertEquals("200*15%=", percentExtracted?.first)
        assertEquals("30", percentExtracted?.second)

        val trailingSpace = KeyboardEngine.extractTrailingMathResult("Total is 12+8 ")
        assertEquals("12+8 ", trailingSpace?.first)
        assertEquals("20", trailingSpace?.second)

        assertEquals(null, KeyboardEngine.extractTrailingMathResult("10%3="))
        assertEquals(null, KeyboardEngine.extractTrailingMathResult("Hello world"))
    }

    @Test
    fun doubleSpacePeriodRuleChecksTrailingCharacters() {
        assertTrue(KeyboardEngine.shouldTriggerDoubleSpacePeriod("hello "))
        assertTrue(KeyboardEngine.shouldTriggerDoubleSpacePeriod("v2 "))
        assertEquals(false, KeyboardEngine.shouldTriggerDoubleSpacePeriod("hello. "))
        assertEquals(false, KeyboardEngine.shouldTriggerDoubleSpacePeriod(" "))
        assertEquals(false, KeyboardEngine.shouldTriggerDoubleSpacePeriod("hello"))
    }

    @Test
    fun holdForSymbolsProvidesHintsAndCombinedOptions() {
        assertEquals("1", KeyboardLayouts.getSecondarySymbolHint("q", includeQuickSymbols = true))
        assertEquals("@", KeyboardLayouts.getSecondarySymbolHint("a", includeQuickSymbols = true))
        assertEquals("•", KeyboardLayouts.getSecondarySymbolHint("a", includeQuickSymbols = false))
        assertEquals(null, KeyboardLayouts.getSecondarySymbolHint("f", includeQuickSymbols = false))

        val aWithSymbols = KeyboardLayouts.getLongPressOptions("a", includeQuickSymbols = true, uppercaseAccents = false)
        assertEquals("@", aWithSymbols.first())
        assertTrue(aWithSymbols.contains("à"))

        val fWithSymbols = KeyboardLayouts.getLongPressOptions("f", includeQuickSymbols = true, uppercaseAccents = false)
        assertEquals(listOf("_"), fWithSymbols)

        val fWithoutSymbols = KeyboardLayouts.getLongPressOptions("f", includeQuickSymbols = false, uppercaseAccents = false)
        assertTrue(fWithoutSymbols.isEmpty())
    }

    @Test
    fun emojiCatalogHasUniqueKeysForLazyGrid() {
        val uniqueCount = EmojiCatalog.allEmojis.map { it.emoji }.toSet().size
        assertEquals(EmojiCatalog.allEmojis.size, uniqueCount)
    }
}
