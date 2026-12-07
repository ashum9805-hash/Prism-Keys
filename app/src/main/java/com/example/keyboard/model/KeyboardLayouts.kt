package com.example.keyboard.model

import com.example.data.db.CustomLayoutEntity

data class KeyboardLayoutSpec(
    val id: String,
    val name: String,
    val badge: String,
    val description: String,
    val regionTag: String,
    val rows: List<List<String>>,
    val isCustom: Boolean = false
)

object KeyboardLayouts {
    val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    val symbolsPage1: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?")
    )

    val symbolsPage2: List<List<String>> = listOf(
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ"),
        listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\"),
        listOf("%", "©", "®", "™", "✓", "[", "]")
    )

    val accentsMap: Map<String, List<String>> = mapOf(
        "a" to listOf("à", "á", "â", "ä", "æ", "ã", "å", "ā"),
        "c" to listOf("ç", "ć", "č"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ė", "ę"),
        "i" to listOf("ì", "í", "î", "ï", "ī", "į"),
        "n" to listOf("ñ", "ń"),
        "o" to listOf("ò", "ó", "ô", "ö", "œ", "ø", "õ", "ō"),
        "s" to listOf("ß", "ś", "š"),
        "u" to listOf("ù", "ú", "û", "ü", "ū"),
        "y" to listOf("ÿ", "ý"),
        "z" to listOf("ž", "ź", "ż"),
        "0" to listOf("°", "∅"),
        "1" to listOf("¹", "½", "⅓", "¼"),
        "2" to listOf("²", "⅔"),
        "3" to listOf("³", "¾"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "$" to listOf("€", "£", "¥", "₹", "¢"),
        "-" to listOf("–", "—", "•")
    )

    val quickSymbolsMap: Map<String, List<String>> = mapOf(
        "q" to listOf("1", "%"),
        "w" to listOf("2", "\\"),
        "e" to listOf("3", "€"),
        "r" to listOf("4", "®"),
        "t" to listOf("5", "™"),
        "y" to listOf("6", "¥"),
        "u" to listOf("7"),
        "i" to listOf("8"),
        "o" to listOf("9"),
        "p" to listOf("0", "¶"),
        "a" to listOf("@"),
        "s" to listOf("#", "§"),
        "d" to listOf("$", "¢", "£"),
        "f" to listOf("_"),
        "g" to listOf("&"),
        "h" to listOf("-"),
        "j" to listOf("+"),
        "k" to listOf("("),
        "l" to listOf(")"),
        "z" to listOf("*"),
        "x" to listOf("\""),
        "c" to listOf("'", "©"),
        "v" to listOf(":"),
        "b" to listOf(";"),
        "n" to listOf("!"),
        "m" to listOf("?"),
        "." to listOf(",", "!", "?", "...", "-", ":", ";", "/", "@"),
        "," to listOf("'", "\"", ";", ":")
    )

    fun getSecondarySymbolHint(key: String, includeQuickSymbols: Boolean): String? {
        val lower = key.lowercase()
        if (includeQuickSymbols) {
            val primary = quickSymbolsMap[lower]?.firstOrNull()
            if (primary != null) return primary
        }
        return if (accentsMap.containsKey(lower)) "•" else null
    }

    fun getLongPressOptions(
        key: String,
        includeQuickSymbols: Boolean,
        uppercaseAccents: Boolean
    ): List<String> {
        val lower = key.lowercase()
        val quick = if (includeQuickSymbols) quickSymbolsMap[lower].orEmpty() else emptyList()
        val accents = accentsMap[lower].orEmpty().let { list ->
            if (uppercaseAccents && lower.length == 1 && lower[0].isLetter()) {
                list.map { it.uppercase() }
            } else list
        }
        return (quick + accents).distinct()
    }

    val presets: List<KeyboardLayoutSpec> = listOf(
        KeyboardLayoutSpec(
            id = "qwerty",
            name = "QWERTY",
            badge = "QWERTY",
            description = "Classic international layout for fast bilingual & English typing",
            regionTag = "Global / US",
            rows = listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("z", "x", "c", "v", "b", "n", "m")
            )
        ),
        KeyboardLayoutSpec(
            id = "azerty",
            name = "AZERTY",
            badge = "AZERTY",
            description = "French & Belgian standard order with quick accent popups",
            regionTag = "FR / BE",
            rows = listOf(
                listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
                listOf("w", "x", "c", "v", "b", "n", "'")
            )
        ),
        KeyboardLayoutSpec(
            id = "qwertz",
            name = "QWERTZ",
            badge = "QWERTZ",
            description = "Central European & German layout with Z/Y swap and umlauts",
            regionTag = "DE / AT / CH",
            rows = listOf(
                listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("y", "x", "c", "v", "b", "n", "m")
            )
        ),
        KeyboardLayoutSpec(
            id = "dvorak",
            name = "Dvorak",
            badge = "DVORAK",
            description = "Ergonomic home-row vowel design reducing finger travel",
            regionTag = "Ergonomic",
            rows = listOf(
                listOf("'", ",", ".", "p", "y", "f", "g", "c", "r", "l"),
                listOf("a", "o", "e", "u", "i", "d", "h", "t", "n", "s"),
                listOf(";", "q", "j", "k", "x", "b", "m", "w", "v", "z")
            )
        ),
        KeyboardLayoutSpec(
            id = "colemak",
            name = "Colemak",
            badge = "COLEMAK",
            description = "Modern ergonomic order keeping familiar Ctrl+Z/X/C/V positions",
            regionTag = "Ergonomic",
            rows = listOf(
                listOf("q", "w", "f", "p", "g", "j", "l", "u", "y", ";"),
                listOf("a", "r", "s", "t", "d", "h", "n", "e", "i", "o"),
                listOf("z", "x", "c", "v", "b", "k", "m")
            )
        ),
        KeyboardLayoutSpec(
            id = "workman",
            name = "Workman",
            badge = "WORKMAN",
            description = "Low lateral-stretch ergonomic arrangement for high-speed typing",
            regionTag = "Ergonomic",
            rows = listOf(
                listOf("q", "d", "r", "w", "b", "j", "f", "u", "p", ";"),
                listOf("a", "s", "h", "t", "g", "y", "n", "e", "o", "i"),
                listOf("z", "x", "m", "c", "v", "k", "l")
            )
        ),
        KeyboardLayoutSpec(
            id = "bepo",
            name = "BÉPO",
            badge = "BÉPO",
            description = "Ergonomic French layout with native accented vowel keys",
            regionTag = "FR Ergonomic",
            rows = listOf(
                listOf("b", "é", "p", "o", "è", "v", "d", "l", "j", "z"),
                listOf("a", "u", "i", "e", ",", "c", "t", "s", "r", "n"),
                listOf("à", "y", "x", ".", "k", "q", "g", "h", "f", "m")
            )
        )
    )

    fun fromCustomEntity(entity: CustomLayoutEntity): KeyboardLayoutSpec {
        fun parseRow(raw: String): List<String> =
            raw.trim()
                .let { if (it.contains(" ")) it.split(Regex("\\s+")) else it.map { c -> c.toString() } }
                .filter { it.isNotBlank() }

        return KeyboardLayoutSpec(
            id = "custom_${entity.id}",
            name = entity.name,
            badge = entity.name.take(8).uppercase(),
            description = "User-designed custom key arrangement",
            regionTag = "Custom",
            rows = listOf(parseRow(entity.row1), parseRow(entity.row2), parseRow(entity.row3))
                .filter { it.isNotEmpty() },
            isCustom = true
        )
    }

    fun resolveLayout(
        activeLayoutId: String,
        customLayouts: List<CustomLayoutEntity>
    ): KeyboardLayoutSpec {
        if (activeLayoutId.startsWith("custom_")) {
            val id = activeLayoutId.removePrefix("custom_").toLongOrNull()
            val match = customLayouts.firstOrNull { it.id == id }
            if (match != null) return fromCustomEntity(match)
        }
        return presets.firstOrNull { it.id == activeLayoutId } ?: presets.first()
    }
}
