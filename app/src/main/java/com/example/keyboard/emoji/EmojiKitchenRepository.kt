package com.example.keyboard.emoji

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.JsonReader
import android.util.JsonToken
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val TAG = "EmojiKitchenRepo"
private const val GSTATIC_PREFIX = "https://www.gstatic.com/android/keyboard/emojikitchen/"
private const val METADATA_URL_PRIMARY =
    "https://raw.githubusercontent.com/xsalazar/emoji-kitchen-backend/main/app/metadata.json"
private const val METADATA_URL_FALLBACK = "https://emojikitchen.dev/metadata.json"
private const val LEGACY_INDEX_FILE = "emoji_kitchen_index_v1.tsv"
private const val INDEX_CACHE_FILE = "emoji_kitchen_index_v2.tsv"

enum class EmojiMixSource(val badge: String) {
    GOOGLE_KITCHEN("Emoji Kitchen"),
    GEMINI_AI("AI Fusion")
}

sealed interface EmojiKitchenLookupResult {
    data class Found(val bitmap: Bitmap, val gStaticUrl: String) : EmojiKitchenLookupResult
    data object NotSupported : EmojiKitchenLookupResult
    data class NetworkError(val message: String) : EmojiKitchenLookupResult
}

object EmojiKitchenRepository {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val indexMutex = Mutex()
    private val bitmapCache = LruCache<String, Bitmap>(32)

    @Volatile
    private var indexLoaded = false

    @Volatile
    private var indexFailedReason: String? = null

    private data class KitchenIndexSnapshot(
        val pairToRelativePath: Map<String, String> = emptyMap(),
        val partnersByEmoji: Map<String, Set<String>> = emptyMap(),
        val curatedPairList: List<Pair<String, String>> = emptyList(),
        val discoveredKitchenEmojis: List<String> = emptyList()
    )

    private class IndexBuilder {
        val pairToRelativePath = HashMap<String, String>(32768)
        val partnersByEmoji = HashMap<String, MutableSet<String>>(512)
        val curatedPairList = ArrayList<Pair<String, String>>(4096)
        val discoveredKitchenEmojis = LinkedHashSet<String>(512)

        fun registerPair(leftNorm: String, rightNorm: String, relPath: String): Boolean {
            val key = EmojiMixerEngine.pairKey(leftNorm, rightNorm)
            if (pairToRelativePath.containsKey(key)) return false
            pairToRelativePath[key] = relPath
            discoveredKitchenEmojis.add(leftNorm)
            discoveredKitchenEmojis.add(rightNorm)
            partnersByEmoji.getOrPut(leftNorm) { HashSet() }.add(rightNorm)
            partnersByEmoji.getOrPut(rightNorm) { HashSet() }.add(leftNorm)
            if (leftNorm != rightNorm && leftNorm in catalogEmojiSet && rightNorm in catalogEmojiSet) {
                curatedPairList.add(leftNorm to rightNorm)
            }
            return true
        }

        fun build(): KitchenIndexSnapshot = KitchenIndexSnapshot(
            pairToRelativePath = pairToRelativePath,
            partnersByEmoji = partnersByEmoji.mapValues { (_, v) -> v.toSet() },
            curatedPairList = curatedPairList.toList(),
            discoveredKitchenEmojis = discoveredKitchenEmojis.toList()
        )
    }

    @Volatile
    private var snapshot = KitchenIndexSnapshot()

    // Catalog emojis normalized (variation selector stripped)
    private val catalogEmojiSet: Set<String> by lazy {
        EmojiCatalog.allEmojis
            .map { EmojiMixerEngine.normalizeEmoji(it.emoji) }
            .toSet()
    }

    // Verified starter URLs from Google Emoji Kitchen CDN for immediate cold-start resolution
    private val starterRelativePaths: Map<String, String> = mapOf(
        EmojiMixerEngine.pairKey("😃", "🔥") to "20201001/u1f603/u1f603_u1f525.png",
        EmojiMixerEngine.pairKey("😀", "🔥") to "20201001/u1f600/u1f600_u1f525.png",
        EmojiMixerEngine.pairKey("☕", "♈") to "20260128/u2615/u2615_u2648.png"
    )

    suspend fun ensureIndexLoaded(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (indexLoaded && snapshot.pairToRelativePath.isNotEmpty()) return@withContext true

        indexMutex.withLock {
            if (indexLoaded && snapshot.pairToRelativePath.isNotEmpty()) return@withLock true

            val appCtx = context.applicationContext
            val legacyFile = File(appCtx.filesDir, LEGACY_INDEX_FILE)
            if (legacyFile.exists()) {
                legacyFile.delete()
            }

            val cacheFile = File(appCtx.filesDir, INDEX_CACHE_FILE)
            if (cacheFile.exists() && cacheFile.length() > 128L) {
                val loadedSnap = loadIndexFromDisk(cacheFile)
                if (loadedSnap != null) {
                    snapshot = loadedSnap
                    indexLoaded = true
                    indexFailedReason = null
                    return@withLock true
                }
            }

            // Stream full Emoji Kitchen metadata JSON from remote and cache compact TSV locally
            val downloadedSnap = downloadAndStreamParseMetadata(cacheFile)
            if (downloadedSnap != null) {
                snapshot = downloadedSnap
                indexLoaded = true
                indexFailedReason = null
                return@withLock true
            }
            false
        }
    }

    fun getValidPartners(emoji: String): Set<String> {
        val norm = EmojiMixerEngine.normalizeEmoji(emoji)
        return snapshot.partnersByEmoji[norm] ?: emptySet()
    }

    fun getExtraKitchenEmojis(): List<String> {
        val extras = snapshot.discoveredKitchenEmojis
        if (extras.isEmpty()) return emptyList()
        return extras.filter { it !in catalogEmojiSet }
    }

    fun hasIndexedPairs(): Boolean {
        val snap = snapshot
        return snap.curatedPairList.isNotEmpty() || snap.pairToRelativePath.isNotEmpty()
    }

    fun pickRandomSupportedPair(): Pair<String, String>? {
        val snap = snapshot
        if (snap.curatedPairList.isNotEmpty()) return snap.curatedPairList.random()
        if (snap.partnersByEmoji.isNotEmpty()) {
            val left = snap.partnersByEmoji.keys.random()
            val right = snap.partnersByEmoji[left]?.randomOrNull() ?: return null
            return left to right
        }
        return null
    }

    fun isPairInIndex(emojiA: String, emojiB: String): Boolean? {
        val key = EmojiMixerEngine.pairKey(emojiA, emojiB)
        if (snapshot.pairToRelativePath.containsKey(key) || starterRelativePaths.containsKey(key)) return true
        return if (indexLoaded) false else null
    }

    suspend fun loadKitchenSticker(
        context: Context,
        emojiA: String,
        emojiB: String
    ): EmojiKitchenLookupResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val key = EmojiMixerEngine.pairKey(emojiA, emojiB)
        var relPath = snapshot.pairToRelativePath[key] ?: starterRelativePaths[key]

        if (relPath == null) {
            val ok = ensureIndexLoaded(appCtx)
            relPath = snapshot.pairToRelativePath[key] ?: starterRelativePaths[key]
            if (relPath == null) {
                return@withContext if (ok) {
                    EmojiKitchenLookupResult.NotSupported
                } else {
                    EmojiKitchenLookupResult.NetworkError(
                        indexFailedReason ?: "Could not load Emoji Kitchen catalog."
                    )
                }
            }
        }

        val fullUrl = GSTATIC_PREFIX + relPath
        val cachedInMem = bitmapCache.get(fullUrl)
        if (cachedInMem != null && !cachedInMem.isRecycled) {
            return@withContext EmojiKitchenLookupResult.Found(cachedInMem, fullUrl)
        }

        val pngCacheDir = File(context.cacheDir, "emoji_kitchen_pngs").apply { mkdirs() }
        val fileHash = sha256Short(fullUrl)
        val cachedFile = File(pngCacheDir, "$fileHash.png")
        if (cachedFile.exists() && cachedFile.length() > 100L) {
            val decoded = BitmapFactory.decodeFile(cachedFile.absolutePath)
            if (decoded != null) {
                bitmapCache.put(fullUrl, decoded)
                return@withContext EmojiKitchenLookupResult.Found(decoded, fullUrl)
            }
        }

        try {
            val req = Request.Builder().url(fullUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext if (resp.code == 404) {
                        EmojiKitchenLookupResult.NotSupported
                    } else {
                        EmojiKitchenLookupResult.NetworkError("CDN returned HTTP ${resp.code}")
                    }
                }
                val bytes = resp.body?.bytes()
                    ?: return@withContext EmojiKitchenLookupResult.NetworkError("Empty image payload.")
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: return@withContext EmojiKitchenLookupResult.NetworkError("Failed to decode sticker PNG.")

                FileOutputStream(cachedFile).use { it.write(bytes) }
                bitmapCache.put(fullUrl, decoded)
                EmojiKitchenLookupResult.Found(decoded, fullUrl)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed downloading Emoji Kitchen sticker $fullUrl", e)
            EmojiKitchenLookupResult.NetworkError(e.localizedMessage ?: "Network error loading sticker.")
        }
    }

    fun getCachedAiSticker(context: Context, emojiA: String, emojiB: String): Bitmap? {
        val key = EmojiMixerEngine.pairKey(emojiA, emojiB)
        val aiFile = File(
            File(context.cacheDir, "emoji_kitchen_pngs"),
            "ai_${sha256Short(key)}.png"
        )
        if (!aiFile.exists() || aiFile.length() <= 100L) return null
        return BitmapFactory.decodeFile(aiFile.absolutePath)
    }

    fun saveAiStickerToCache(context: Context, emojiA: String, emojiB: String, bitmap: Bitmap) {
        val dir = File(context.cacheDir, "emoji_kitchen_pngs").apply { mkdirs() }
        val key = EmojiMixerEngine.pairKey(emojiA, emojiB)
        val aiFile = File(dir, "ai_${sha256Short(key)}.png")
        FileOutputStream(aiFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun loadIndexFromDisk(cacheFile: File): KitchenIndexSnapshot? {
        return try {
            val builder = IndexBuilder()
            BufferedReader(InputStreamReader(FileInputStream(cacheFile), Charsets.UTF_8)).use { br ->
                br.forEachLine { line ->
                    val parts = line.split('\t')
                    if (parts.size == 3) {
                        builder.registerPair(parts[0], parts[1], parts[2])
                    }
                }
            }
            if (builder.pairToRelativePath.isNotEmpty()) builder.build() else null
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading disk Emoji Kitchen index", e)
            null
        }
    }

    private fun downloadAndStreamParseMetadata(cacheFile: File): KitchenIndexSnapshot? {
        val urls = listOf(METADATA_URL_PRIMARY, METADATA_URL_FALLBACK)
        for (url in urls) {
            try {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        indexFailedReason = "Catalog HTTP ${response.code}"
                        return@use
                    }
                    val bodyStream = response.body?.byteStream() ?: return@use
                    val builder = IndexBuilder()

                    val tempFile = File(cacheFile.parentFile, "$INDEX_CACHE_FILE.tmp")
                    tempFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                        JsonReader(InputStreamReader(bodyStream, Charsets.UTF_8)).use { reader ->
                            parseMetadataRoot(reader) { leftNorm, rightNorm, relPath ->
                                if (builder.registerPair(leftNorm, rightNorm, relPath)) {
                                    writer.write("$leftNorm\t$rightNorm\t$relPath\n")
                                }
                            }
                        }
                    }

                    if (builder.pairToRelativePath.isNotEmpty()) {
                        tempFile.renameTo(cacheFile)
                        return builder.build()
                    } else {
                        tempFile.delete()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed fetching Emoji Kitchen metadata from $url", e)
                indexFailedReason = e.localizedMessage ?: "Failed fetching Emoji Kitchen catalog."
            }
        }
        return null
    }

    private fun parseMetadataRoot(
        reader: JsonReader,
        onPair: (leftNorm: String, rightNorm: String, relPath: String) -> Unit
    ) {
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "data" -> parseDataObject(reader, onPair)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
    }

    private fun parseDataObject(
        reader: JsonReader,
        onPair: (leftNorm: String, rightNorm: String, relPath: String) -> Unit
    ) {
        reader.beginObject()
        while (reader.hasNext()) {
            reader.nextName() // emoji codepoint key
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                reader.skipValue()
                continue
            }
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "combinations" -> parseCombinationsObject(reader, onPair)
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }
        reader.endObject()
    }

    private fun parseCombinationsObject(
        reader: JsonReader,
        onPair: (leftNorm: String, rightNorm: String, relPath: String) -> Unit
    ) {
        reader.beginObject()
        while (reader.hasNext()) {
            reader.nextName() // partner codepoint key
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                reader.skipValue()
                continue
            }
            var chosenUrl: String? = null
            var chosenLeft: String? = null
            var chosenRight: String? = null
            var foundLatest = false

            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var url: String? = null
                var left: String? = null
                var right: String? = null
                var isLatest = false

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "gStaticUrl" -> url = nextStringOrNull(reader)
                        "leftEmoji" -> left = nextStringOrNull(reader)
                        "rightEmoji" -> right = nextStringOrNull(reader)
                        "isLatest" -> isLatest = if (reader.peek() == JsonToken.BOOLEAN) reader.nextBoolean() else {
                            reader.skipValue(); false
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (!url.isNullOrBlank() && !left.isNullOrBlank() && !right.isNullOrBlank()) {
                    if (isLatest || !foundLatest) {
                        chosenUrl = url
                        chosenLeft = left
                        chosenRight = right
                        if (isLatest) foundLatest = true
                    }
                }
            }
            reader.endArray()

            if (chosenUrl != null && chosenLeft != null && chosenRight != null) {
                val lNorm = EmojiMixerEngine.normalizeEmoji(chosenLeft)
                val rNorm = EmojiMixerEngine.normalizeEmoji(chosenRight)
                if (lNorm.isNotEmpty() && rNorm.isNotEmpty() && chosenUrl.startsWith(GSTATIC_PREFIX)) {
                    onPair(lNorm, rNorm, chosenUrl.removePrefix(GSTATIC_PREFIX))
                }
            }
        }
        reader.endObject()
    }

    private fun nextStringOrNull(reader: JsonReader): String? {
        return if (reader.peek() == JsonToken.STRING) {
            reader.nextString()
        } else {
            reader.skipValue()
            null
        }
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
