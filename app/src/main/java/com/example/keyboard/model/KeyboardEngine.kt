package com.example.keyboard.model

import com.example.data.db.BigramEntity
import com.example.data.db.PersonalWordEntity
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

data class KeyCenter(
    val char: String,
    val x: Float,
    val y: Float
)

data class SuggestionCandidate(
    val text: String,
    val isAutocorrect: Boolean = false,
    val isPersonal: Boolean = false,
    val isShortcutExpansion: Boolean = false,
    val isAiContext: Boolean = false
)

object KeyboardEngine {

    /**
     * Computes autocorrect & prefix/shortcut predictions for the currently typed word
     * and context-aware next-word predictions when currentWord is empty.
     */
    fun getSuggestions(
        currentWord: String,
        previousWord: String,
        personalWords: List<PersonalWordEntity>,
        userBigrams: List<BigramEntity>,
        keyCenters: Map<String, KeyCenter>,
        autoCorrectEnabled: Boolean
    ): List<SuggestionCandidate> {
        val personalMap = personalWords.associateBy { it.word.lowercase() }
        val shortcutMap = personalWords
            .filter { it.shortcut.isNotBlank() }
            .associateBy { it.shortcut.lowercase() }

        // Case 1: Between words -> context-aware next word predictions
        if (currentWord.isBlank()) {
            val prev = previousWord.trim().lowercase()
            if (prev.isEmpty()) {
                return listOf("Hello", "Hey", "Thanks", "What's").map {
                    SuggestionCandidate(it)
                }
            }
            val learned = userBigrams
                .filter { it.prevWord.equals(prev, ignoreCase = true) }
                .sortedByDescending { it.count }
                .map { SuggestionCandidate(it.nextWord, isPersonal = true) }

            val staticNext = KeyboardDictionary.contextBigrams[prev].orEmpty()
                .map { SuggestionCandidate(it) }

            val fallbackNext = listOf("the", "to", "and", "is", "for")
                .map { SuggestionCandidate(it) }

            return (learned + staticNext + fallbackNext)
                .distinctBy { it.text.lowercase() }
                .take(4)
        }

        val lower = currentWord.lowercase()
        val results = mutableListOf<SuggestionCandidate>()

        // 1. Personal dictionary shortcut expansion (e.g., "omw" -> "On my way!")
        shortcutMap[lower]?.let { entity ->
            results += SuggestionCandidate(
                text = entity.word,
                isPersonal = true,
                isShortcutExpansion = true
            )
        }

        // 2. Prefix matches from personal dictionary
        val personalPrefixes = personalWords
            .filter { it.word.lowercase().startsWith(lower) }
            .sortedByDescending { it.frequency }
            .take(2)
            .map { SuggestionCandidate(it.word, isPersonal = true) }
        results += personalPrefixes

        // 3. Prefix matches from core dictionary (boosted by context bigrams)
        val prevLower = previousWord.trim().lowercase()
        val contextBoostSet = KeyboardDictionary.contextBigrams[prevLower].orEmpty().toSet()

        val corePrefixes = KeyboardDictionary.coreWords
            .asSequence()
            .filter { it.lowercase().startsWith(lower) }
            .sortedByDescending { word ->
                val baseRank = KeyboardDictionary.wordRanks[word.lowercase()] ?: 0
                val ctxBoost = if (word.lowercase() in contextBoostSet) 2000 else 0
                val exactBoost = if (word.equals(currentWord, ignoreCase = true)) 1500 else 0
                baseRank + ctxBoost + exactBoost
            }
            .take(4)
            .map { match ->
                val preserved = if (currentWord.firstOrNull()?.isUpperCase() == true) {
                    match.replaceFirstChar { it.uppercase() }
                } else match
                SuggestionCandidate(preserved)
            }
            .toList()

        // 4. Autocorrect fuzzy typo match when exact word isn't known (or score is poor)
        val exactKnown = personalMap.containsKey(lower) ||
            KeyboardDictionary.wordRanks.containsKey(lower)

        if (!exactKnown && autoCorrectEnabled && lower.length >= 2) {
            val fuzzy = findBestAutocorrect(
                typed = currentWord,
                personalWords = personalWords,
                keyCenters = keyCenters
            )
            if (fuzzy != null && !fuzzy.equals(currentWord, ignoreCase = true)) {
                results += SuggestionCandidate(
                    text = fuzzy,
                    isAutocorrect = true,
                    isPersonal = personalMap.containsKey(fuzzy.lowercase())
                )
            }
        }

        results += corePrefixes

        // Always keep user's exact typed text available as an option
        if (results.none { it.text.equals(currentWord, ignoreCase = true) }) {
            results += SuggestionCandidate(currentWord)
        }

        return results
            .distinctBy { it.text.lowercase() }
            .take(4)
    }

    fun isKnownWord(word: String, personalWords: List<PersonalWordEntity>): Boolean {
        val lower = word.trim().lowercase()
        if (lower.length < 2) return true
        return KeyboardDictionary.wordRanks.containsKey(lower) ||
            personalWords.any { it.word.equals(lower, ignoreCase = true) }
    }

    fun shouldTriggerDoubleSpacePeriod(textBeforeCursor: String): Boolean {
        if (textBeforeCursor.length < 2) return false
        if (!textBeforeCursor.endsWith(" ")) return false
        val charBeforeSpace = textBeforeCursor[textBeforeCursor.length - 2]
        return charBeforeSpace.isLetterOrDigit() || charBeforeSpace in listOf(')', '"', '\'', ']', '%')
    }

    private fun findBestAutocorrect(
        typed: String,
        personalWords: List<PersonalWordEntity>,
        keyCenters: Map<String, KeyCenter>
    ): String? {
        val lower = typed.lowercase()
        val maxDist = if (lower.length <= 4) 1.6f else 2.4f
        var bestWord: String? = null
        var bestScore = Float.MAX_VALUE

        val candidates = personalWords.map { it.word to (1500 + it.frequency * 20) } +
            KeyboardDictionary.coreWords.asSequence()
                .filter { abs(it.length - lower.length) <= 2 }
                .map { it to (KeyboardDictionary.wordRanks[it.lowercase()] ?: 1) }

        for ((candidate, rank) in candidates) {
            val candLower = candidate.lowercase()
            if (candLower == lower) return candidate
            val dist = spatialWeightedDistance(lower, candLower, keyCenters)
            if (dist <= maxDist) {
                // Lower score is better; higher frequency reduces effective distance
                val freqBonus = (rank / 2500f).coerceAtMost(0.55f)
                val firstLetterPenalty = if (candLower.firstOrNull() != lower.firstOrNull()) 0.35f else 0f
                val score = dist - freqBonus + firstLetterPenalty
                if (score < bestScore) {
                    bestScore = score
                    bestWord = candidate
                }
            }
        }

        return bestWord?.let {
            if (typed.firstOrNull()?.isUpperCase() == true) {
                it.replaceFirstChar { c -> c.uppercase() }
            } else it
        }
    }

    private fun spatialWeightedDistance(
        a: String,
        b: String,
        keyCenters: Map<String, KeyCenter>
    ): Float {
        val m = a.length
        val n = b.length
        if (abs(m - n) > 2) return 99f
        val dp = Array(m + 1) { FloatArray(n + 1) }
        for (i in 0..m) dp[i][0] = i.toFloat()
        for (j in 0..n) dp[0][j] = j.toFloat()

        // Estimate typical key spacing
        val keyWidth = 90f
        for (i in 1..m) {
            for (j in 1..n) {
                val c1 = a[i - 1].toString()
                val c2 = b[j - 1].toString()
                val subCost = if (c1 == c2) {
                    0f
                } else {
                    val p1 = keyCenters[c1]
                    val p2 = keyCenters[c2]
                    if (p1 != null && p2 != null) {
                        val d = hypot(p1.x - p2.x, p1.y - p2.y)
                        if (d < keyWidth * 1.4f) 0.55f else 1.0f
                    } else 1.0f
                }
                var best = min(
                    min(dp[i - 1][j] + 1f, dp[i][j - 1] + 1f),
                    dp[i - 1][j - 1] + subCost
                )
                // Damerau transposition (e.g., "teh" -> "the")
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 0.5f)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }

    /**
     * Layout-aware Gesture/Glide Typing Decoder!
     * Matches user touch path points against key centers of the active layout (QWERTY, AZERTY, Dvorak, Custom, etc.).
     */
    fun decodeGesturePath(
        rawPoints: List<Pair<Float, Float>>,
        keyCenters: Map<String, KeyCenter>,
        personalWords: List<PersonalWordEntity>,
        previousWord: String
    ): List<SuggestionCandidate> {
        if (rawPoints.size < 2 || keyCenters.isEmpty()) return emptyList()

        val sampleCount = 20
        val resampled = resamplePath(rawPoints, sampleCount)
        val startPt = resampled.first()
        val endPt = resampled.last()

        val startKeys = nearestKeys(startPt, keyCenters, count = 3)
        val endKeys = nearestKeys(endPt, keyCenters, count = 3)
        if (startKeys.isEmpty() || endKeys.isEmpty()) return emptyList()

        // Estimate key scale from bounding box of keyCenters
        val minX = keyCenters.values.minOf { it.x }
        val maxX = keyCenters.values.maxOf { it.x }
        val scale = (maxX - minX).coerceAtLeast(300f)

        val prevLower = previousWord.trim().lowercase()
        val contextBoostSet = KeyboardDictionary.contextBigrams[prevLower].orEmpty().toSet()

        val allCandidates = (personalWords.map { it.word to (2000 + it.frequency * 30) } +
            KeyboardDictionary.coreWords.map { it to (KeyboardDictionary.wordRanks[it.lowercase()] ?: 1) })
            .distinctBy { it.first.lowercase() }

        val scored = mutableListOf<Pair<String, Float>>()

        for ((word, rank) in allCandidates) {
            val clean = word.lowercase().filter { keyCenters.containsKey(it.toString()) }
            if (clean.length < 2) continue
            val firstChar = clean.first().toString()
            val lastChar = clean.last().toString()
            if (firstChar !in startKeys || lastChar !in endKeys) continue

            val idealPoints = clean.mapNotNull { ch ->
                keyCenters[ch.toString()]?.let { it.x to it.y }
            }
            if (idealPoints.size < 2) continue
            val idealResampled = resamplePath(idealPoints, sampleCount)

            var totalDist = 0f
            for (i in 0 until sampleCount) {
                val dx = resampled[i].first - idealResampled[i].first
                val dy = resampled[i].second - idealResampled[i].second
                totalDist += hypot(dx, dy)
            }
            val normalizedDist = (totalDist / sampleCount) / scale

            val startBonus = if (firstChar == startKeys.first()) -0.025f else 0f
            val endBonus = if (lastChar == endKeys.first()) -0.025f else 0f
            val freqBonus = (rank / 40000f).coerceAtMost(0.04f)
            val ctxBonus = if (word.lowercase() in contextBoostSet) -0.03f else 0f

            val score = normalizedDist + startBonus + endBonus - freqBonus + ctxBonus
            if (normalizedDist < 0.28f) {
                scored += word to score
            }
        }

        val personalSet = personalWords.map { it.word.lowercase() }.toSet()
        return scored
            .sortedBy { it.second }
            .take(4)
            .map { (word, _) ->
                SuggestionCandidate(
                    text = word,
                    isPersonal = word.lowercase() in personalSet
                )
            }
    }

    private fun nearestKeys(
        pt: Pair<Float, Float>,
        keyCenters: Map<String, KeyCenter>,
        count: Int
    ): Set<String> {
        return keyCenters.entries
            .sortedBy { (_, center) -> hypot(pt.first - center.x, pt.second - center.y) }
            .take(count)
            .map { it.key }
            .toSet()
    }

    private fun resamplePath(
        points: List<Pair<Float, Float>>,
        targetCount: Int
    ): List<Pair<Float, Float>> {
        if (points.size <= 1) return List(targetCount) { points.firstOrNull() ?: (0f to 0f) }

        val cumDist = FloatArray(points.size)
        for (i in 1 until points.size) {
            val d = hypot(points[i].first - points[i - 1].first, points[i].second - points[i - 1].second)
            cumDist[i] = cumDist[i - 1] + d
        }
        val totalLength = cumDist.last()
        if (totalLength < 1e-3f) return List(targetCount) { points.first() }

        val result = ArrayList<Pair<Float, Float>>(targetCount)
        for (k in 0 until targetCount) {
            val targetD = (k.toFloat() / (targetCount - 1)) * totalLength
            var seg = 0
            while (seg < cumDist.size - 2 && cumDist[seg + 1] < targetD) {
                seg++
            }
            val segLen = (cumDist[seg + 1] - cumDist[seg]).coerceAtLeast(1e-4f)
            val t = ((targetD - cumDist[seg]) / segLen).coerceIn(0f, 1f)
            val x = points[seg].first + (points[seg + 1].first - points[seg].first) * t
            val y = points[seg].second + (points[seg + 1].second - points[seg].second) * t
            result += x to y
        }
        return result
    }

    private val TRAILING_MATH_REGEX = Regex(
        """((?:\(+\s*)*(?:(?<![A-Za-z0-9_])[+-])?[0-9]+(?:\.[0-9]+)?%?(?:\s*\)+)*(?:\s*[+\-*/×÷]\s*(?:\(+\s*)*[+-]?[0-9]+(?:\.[0-9]+)?%?(?:\s*\)+)*)+)\s*=?\s*$"""
    )

    /**
     * Extracts a trailing arithmetic expression (optionally ending with '=')
     * from text before cursor and returns (expression, evaluatedResult) if valid.
     */
    fun extractTrailingMathResult(textBeforeCursor: String): Pair<String, String>? {
        if (textBeforeCursor.isBlank()) return null
        val match = TRAILING_MATH_REGEX.find(textBeforeCursor) ?: return null
        val exprRaw = match.groupValues[1]
        val hasEquals = textBeforeCursor.trimEnd().endsWith("=")
        if (!hasEquals && exprRaw.none { it in "+-*/×÷%" }) return null
        val result = evaluateMathExpression(exprRaw) ?: return null
        return match.value to result
    }

    /**
     * Evaluates basic arithmetic expressions supporting +, -, *, /, %, and parentheses.
     * Returns null if invalid, divide-by-zero, or non-finite.
     */
    fun evaluateMathExpression(expression: String): String? {
        val normalized = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("=", "")
            .replace(" ", "")
        if (normalized.isEmpty()) return null
        // Require at least one operator so plain numbers aren't shown as "evals"
        if (normalized.drop(1).none { it in "+-*/%" }) return null

        return try {
            val parser = MathParser(normalized)
            val result = parser.parseExpr()
            if (parser.pos != normalized.length || result.isNaN() || result.isInfinite()) return null
            val roundedLong = result.toLong()
            if (abs(result - roundedLong.toDouble()) < 1e-9) {
                roundedLong.toString()
            } else {
                String.format(java.util.Locale.US, "%.4f", result)
                    .trimEnd('0')
                    .trimEnd('.')
            }
        } catch (_: Exception) {
            null
        }
    }

    private class MathParser(private val normalized: String) {
        var pos: Int = 0

        private fun peek(): Char? = if (pos < normalized.length) normalized[pos] else null

        fun parseExpr(): Double {
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        pos++
                        value += parseTerm()
                    }
                    '-' -> {
                        pos++
                        value -= parseTerm()
                    }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> {
                        pos++
                        value *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val denom = parseFactor()
                        if (abs(denom) < 1e-12) throw ArithmeticException("Division by zero")
                        value /= denom
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            val ch = peek() ?: throw IllegalArgumentException("Unexpected end")
            if (ch == '+') {
                pos++
                return parseFactor()
            }
            if (ch == '-') {
                pos++
                return -parseFactor()
            }
            if (ch == '(') {
                pos++
                val v = parseExpr()
                if (peek() == ')') pos++ else throw IllegalArgumentException("Missing )")
                return v
            }
            val start = pos
            var dotSeen = false
            while (pos < normalized.length && (normalized[pos].isDigit() || normalized[pos] == '.')) {
                if (normalized[pos] == '.') {
                    if (dotSeen) throw IllegalArgumentException("Invalid number")
                    dotSeen = true
                }
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number")
            var value = normalized.substring(start, pos).toDouble()
            if (peek() == '%') {
                pos++
                value /= 100.0
            }
            return value
        }
    }
}
