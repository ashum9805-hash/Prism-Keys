package com.example.keyboard.emoji

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayDeque
import kotlin.math.max
import kotlin.math.roundToInt

enum class EmojiMixStyle(val displayName: String, val badge: String) {
    FUSION("Mashup Fusion", "Fusion"),
    AURA("Aura Burst", "Aura"),
    BADGE("Comic Stamp", "Stamp"),
    NEON("Neon Pop", "Neon"),
    ORBIT("Orbit Twin", "Orbit")
}

object EmojiMixerEngine {

    // Semantic Emoji pairs -> Unicode single/ZWJ text fallback when apps don't accept image stickers
    private val semanticPairs: Map<Set<String>, String> = mapOf(
        setOf("😀", "😭") to "🥲",
        setOf("😂", "💀") to "😹💀",
        setOf("❤️", "🔥") to "❤️‍🔥",
        setOf("❤️", "✨") to "💖",
        setOf("😎", "🥶") to "🥶🕶️",
        setOf("😎", "🔥") to "😎‍🔥",
        setOf("🐱", "👑") to "🦁👑",
        setOf("🐶", "👑") to "🐶👑",
        setOf("🐱", "😂") to "😹",
        setOf("🐱", "😍") to "😻",
        setOf("🐱", "😭") to "😿",
        setOf("🤖", "🧠") to "🤖⚡",
        setOf("🚀", "🔥") to "🚀💥",
        setOf("☕", "❤️") to "☕🫶",
        setOf("🍕", "🔥") to "🍕🌶️",
        setOf("👻", "🥳") to "👻🎉",
        setOf("🦄", "✨") to "🦄🌈",
        setOf("⚡", "🧠") to "💡⚡",
        setOf("💎", "👑") to "👑💎",
        setOf("🌸", "🦋") to "🌸🦋",
        setOf("🌙", "✨") to "🌠",
        setOf("🏆", "🔥") to "🏆💯"
    )

    val vibeCaptions: List<String> = listOf("", "MOOD", "VIP", "LOL", "GG", "LOVE", "VIBE", "FIRE")

    val auraColors: List<Long> = listOf(
        0xFF38BDF8L, // Electric Cyan
        0xFFFF6B6BL, // Coral Spark
        0xFFA855F7L, // Vivid Violet
        0xFF34D399L, // Mint Glow
        0xFFFBBF24L, // Amber Gold
        0xFFEC4899L  // Neon Pink
    )

    fun normalizeEmoji(raw: String): String =
        raw.replace("\uFE0F", "").trim()

    fun pairKey(emojiA: String, emojiB: String): String {
        val a = normalizeEmoji(emojiA)
        val b = normalizeEmoji(emojiB)
        return if (a <= b) "$a|$b" else "$b|$a"
    }

    fun computeMixedEmojiText(
        emojiA: String,
        emojiB: String,
        style: EmojiMixStyle = EmojiMixStyle.FUSION,
        caption: String = ""
    ): String {
        if (emojiA == emojiB) {
            return if (caption.isNotBlank()) "$emojiA✨$emojiA $caption" else "$emojiA✨$emojiA"
        }
        val mapped = semanticPairs[setOf(emojiA, emojiB)]
        val base = mapped ?: when (style) {
            EmojiMixStyle.FUSION -> "$emojiA$emojiB"
            EmojiMixStyle.AURA -> "✨$emojiA$emojiB✨"
            EmojiMixStyle.BADGE -> "[$emojiA+$emojiB]"
            EmojiMixStyle.NEON -> "⚡$emojiA$emojiB⚡"
            EmojiMixStyle.ORBIT -> "$emojiA🪐$emojiB"
        }
        return if (caption.isNotBlank()) "$base $caption" else base
    }

    /**
     * Scales an AI-generated sticker cleanly to <= 512px and removes outer connected white
     * backdrop pixels via edge flood-fill so the fused emoji renders cleanly as a transparent sticker.
     */
    fun extractTransparentSticker(source: Bitmap, maxDimPx: Int = 512): Bitmap {
        if (source.width <= 0 || source.height <= 0) return source
        val ratio = max(source.width, source.height).toFloat() / maxDimPx.toFloat()
        val scaled = if (ratio > 1f) {
            val w = (source.width / ratio).roundToInt().coerceAtLeast(1)
            val h = (source.height / ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val mutable = if (scaled.config != Bitmap.Config.ARGB_8888 || !scaled.isMutable) {
            scaled.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            scaled
        }

        val width = mutable.width
        val height = mutable.height
        val pixels = IntArray(width * height)
        mutable.getPixels(pixels, 0, width, 0, 0, width, height)

        // Only perform flood-fill if corners look like a clean white/near-white studio backdrop
        fun isNearWhite(pixel: Int): Boolean {
            val a = Color.alpha(pixel)
            if (a < 32) return true
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)
            return r >= 242 && g >= 242 && b >= 242
        }

        val cornersLookWhite = isNearWhite(pixels[0]) &&
            isNearWhite(pixels[width - 1]) &&
            isNearWhite(pixels[(height - 1) * width]) &&
            isNearWhite(pixels[width * height - 1])

        if (cornersLookWhite) {
            val visited = BooleanArray(width * height)
            val queue = ArrayDeque<Int>()
            for (x in 0 until width) {
                val top = x
                val bottom = (height - 1) * width + x
                if (isNearWhite(pixels[top])) {
                    visited[top] = true
                    queue.add(top)
                }
                if (!visited[bottom] && isNearWhite(pixels[bottom])) {
                    visited[bottom] = true
                    queue.add(bottom)
                }
            }
            for (y in 1 until height - 1) {
                val left = y * width
                val right = y * width + (width - 1)
                if (!visited[left] && isNearWhite(pixels[left])) {
                    visited[left] = true
                    queue.add(left)
                }
                if (!visited[right] && isNearWhite(pixels[right])) {
                    visited[right] = true
                    queue.add(right)
                }
            }

            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                pixels[idx] = Color.TRANSPARENT
                val x = idx % width
                val y = idx / width

                if (x > 0) {
                    val n = idx - 1
                    if (!visited[n] && isNearWhite(pixels[n])) {
                        visited[n] = true
                        queue.add(n)
                    }
                }
                if (x < width - 1) {
                    val n = idx + 1
                    if (!visited[n] && isNearWhite(pixels[n])) {
                        visited[n] = true
                        queue.add(n)
                    }
                }
                if (y > 0) {
                    val n = idx - width
                    if (!visited[n] && isNearWhite(pixels[n])) {
                        visited[n] = true
                        queue.add(n)
                    }
                }
                if (y < height - 1) {
                    val n = idx + width
                    if (!visited[n] && isNearWhite(pixels[n])) {
                        visited[n] = true
                        queue.add(n)
                    }
                }
            }
            mutable.setPixels(pixels, 0, width, 0, 0, width, height)
        }

        return mutable
    }

    fun saveStickerAndGetUri(
        context: Context,
        bitmap: Bitmap,
        tag: String = "mix"
    ): Uri {
        val dir = File(context.cacheDir, "stickers").apply { mkdirs() }
        val file = File(dir, "prism_sticker_${tag}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
