package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.keyboard.emoji.EmojiMixerEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PrismAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface TranslationUiState {
    data object Idle : TranslationUiState
    data object Loading : TranslationUiState
    data class Streaming(val text: String) : TranslationUiState
    data class Success(val text: String) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}

sealed interface ContextAiState {
    data object Idle : ContextAiState
    data object Loading : ContextAiState
    data class Ready(val suggestions: List<String>) : ContextAiState
    data class Error(val message: String) : ContextAiState
}

sealed interface AiEmojiMixResult {
    data class Success(val bitmap: Bitmap) : AiEmojiMixResult
    data class Error(val message: String) : AiEmojiMixResult
}

enum class RewriteTone(val label: String, val instruction: String) {
    PROOFREAD("Proofread", "Fix grammar, spelling, and punctuation while keeping the original meaning and voice."),
    FORMAL("Formal", "Rewrite in a clear, polished, professional tone."),
    CASUAL("Casual", "Rewrite in a friendly, natural, conversational tone."),
    CONCISE("Concise", "Shorten and tighten the wording while preserving key details."),
    PUNCHY("Punchy ✨", "Make the wording lively, engaging, and add 1-2 fitting emojis.")
}

sealed interface RewriteUiState {
    data object Idle : RewriteUiState
    data object Loading : RewriteUiState
    data class Streaming(val text: String) : RewriteUiState
    data class Success(val text: String) : RewriteUiState
    data class Error(val message: String) : RewriteUiState
}

object PrismAiRepository {

    val supportedLanguages: List<String> = listOf(
        "Auto-detect", "English", "Spanish", "French", "German", "Italian",
        "Portuguese", "Japanese", "Korean", "Mandarin Chinese", "Arabic",
        "Hindi", "Dutch", "Turkish", "Polish", "Vietnamese", "Russian"
    )

    private fun createTranslationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a fast, idiomatic keyboard translator. " +
                        "Return ONLY the translated text with natural tone, punctuation, and emojis preserved. " +
                        "Never add explanations, quotes, or markdown formatting."
                )
            }
        )

    private val primaryTranslationModel by lazy {
        createTranslationModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTranslationModel by lazy {
        createTranslationModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val predictionSchema = Schema.obj(
        properties = mapOf(
            "predictions" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 natural context-aware next words or short phrase completions"
            )
        )
    )

    private fun createPredictionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = predictionSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "Predict the next 3 most natural words or short 2-3 word continuations for what the user is typing. " +
                        "Keep suggestions concise so they fit on keyboard suggestion chips."
                )
            }
        )

    private val primaryPredictionModel by lazy {
        createPredictionModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackPredictionModel by lazy {
        createPredictionModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun translateStream(
        text: String,
        sourceLang: String,
        targetLang: String
    ): Flow<TranslationUiState> = flow {
        val cleanInput = text.trim()
        if (cleanInput.isEmpty()) {
            emit(TranslationUiState.Idle)
            return@flow
        }
        emit(TranslationUiState.Loading)
        val prompt = if (sourceLang == "Auto-detect") {
            "Translate the following text into $targetLang:\n$cleanInput"
        } else {
            "Translate the following $sourceLang text into $targetLang:\n$cleanInput"
        }

        try {
            val fullText = runWithFallback(
                primary = primaryTranslationModel,
                fallback = fallbackTranslationModel
            ) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(TranslationUiState.Streaming(accumulated.toString().trim()))
                    }
                }
                accumulated.toString().trim()
            }
            if (fullText.isNotBlank()) {
                emit(TranslationUiState.Success(fullText))
            } else {
                emit(TranslationUiState.Error("Translation returned empty output."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out after fallback", e)
            emit(TranslationUiState.Error("Translation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            emit(TranslationUiState.Error(e.localizedMessage ?: "Translation failed."))
        }
    }

    suspend fun predictContextCompletions(
        contextBeforeCursor: String,
        currentWord: String
    ): ContextAiState {
        val prompt = buildString {
            append("Text before cursor: \"")
            append(contextBeforeCursor.takeLast(180))
            append("\"")
            if (currentWord.isNotBlank()) {
                append("\nCurrently typing word prefix: \"")
                append(currentWord)
                append("\"")
            }
        }
        return try {
            val jsonString = runWithFallback(
                primary = primaryPredictionModel,
                fallback = fallbackPredictionModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return ContextAiState.Error("No predictions returned.")
            }
            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("predictions")
            val list = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.take(3)
            if (list.isEmpty()) {
                ContextAiState.Error("No context suggestions available.")
            } else {
                ContextAiState.Ready(list)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Context prediction timed out", e)
            ContextAiState.Error("Context prediction timed out.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Context prediction failed", e)
            ContextAiState.Error(e.localizedMessage ?: "AI prediction failed.")
        }
    }

    private val emojiFusionImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    suspend fun generateEmojiFusionBitmap(
        emojiA: String,
        emojiB: String
    ): AiEmojiMixResult {
        val prompt = """
            Design a single, cohesive Google Gboard Emoji Kitchen style sticker on a pure solid white (#FFFFFF) background.
            Creatively morph and fuse $emojiA and $emojiB into ONE brand-new unified character or object — combine their face expression, anatomy, colors, textures, and defining traits into one single creature or icon.
            CRITICAL: Do NOT draw two separate emojis side-by-side, floating apart, or stamped/overlaid on top of each other.
            Clean bold vector-emoji shading matching Google Noto Color Emoji style, centered with generous padding, no text, no drop shadow, no frame.
        """.trimIndent()

        return try {
            val rawBitmap = withTimeout(60_000L) {
                val response = emojiFusionImageModel.generateContent(prompt)
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }
            if (rawBitmap != null) {
                AiEmojiMixResult.Success(EmojiMixerEngine.extractTransparentSticker(rawBitmap))
            } else {
                AiEmojiMixResult.Error("No fused emoji image was returned.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI emoji fusion timed out", e)
            AiEmojiMixResult.Error("AI emoji fusion timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI emoji fusion failed", e)
            AiEmojiMixResult.Error(e.localizedMessage ?: "AI emoji fusion failed.")
        }
    }

    private fun createRewriteModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are an expert mobile keyboard writing assistant. " +
                        "Return ONLY the rewritten text without quotes, explanations, or markdown wrappers."
                )
            }
        )

    private val primaryRewriteModel by lazy {
        createRewriteModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackRewriteModel by lazy {
        createRewriteModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun rewriteTextStream(
        text: String,
        tone: RewriteTone
    ): Flow<RewriteUiState> = flow {
        val cleanInput = text.trim()
        if (cleanInput.isEmpty()) {
            emit(RewriteUiState.Idle)
            return@flow
        }
        emit(RewriteUiState.Loading)
        val prompt = "${tone.instruction}\n\nText:\n$cleanInput"

        try {
            val fullText = runWithFallback(
                primary = primaryRewriteModel,
                fallback = fallbackRewriteModel
            ) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(RewriteUiState.Streaming(accumulated.toString().trim()))
                    }
                }
                accumulated.toString().trim()
            }
            if (fullText.isNotBlank()) {
                emit(RewriteUiState.Success(fullText))
            } else {
                emit(RewriteUiState.Error("Rewrite returned empty output."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Rewrite timed out after fallback", e)
            emit(RewriteUiState.Error("Rewrite timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Rewrite failed", e)
            emit(RewriteUiState.Error(e.localizedMessage ?: "Rewrite failed."))
        }
    }
}
