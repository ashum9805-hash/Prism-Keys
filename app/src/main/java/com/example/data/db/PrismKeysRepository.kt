package com.example.data.db

import android.content.Context
import com.example.data.prefs.KeyboardPreferences
import com.example.data.prefs.KeyboardSettings
import kotlinx.coroutines.flow.Flow

class PrismKeysRepository(context: Context) {
    private val dao = PrismKeysDatabase.getInstance(context).prismKeysDao()
    val preferences = KeyboardPreferences(context.applicationContext)

    val settings: Flow<KeyboardSettings> = preferences.settingsFlow
    val personalWords: Flow<List<PersonalWordEntity>> = dao.observePersonalWords()
    val savedEmojiMixes: Flow<List<SavedEmojiMixEntity>> = dao.observeSavedEmojiMixes()
    val userBigrams: Flow<List<BigramEntity>> = dao.observeUserBigrams()
    val customLayouts: Flow<List<CustomLayoutEntity>> = dao.observeCustomLayouts()
    val clipboardClips: Flow<List<ClipboardClipEntity>> = dao.observeClipboardClips()

    suspend fun addOrUpdatePersonalWord(
        word: String,
        shortcut: String = "",
        languageCode: String = "en"
    ) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        dao.upsertPersonalWord(
            PersonalWordEntity(
                word = clean,
                shortcut = shortcut.trim().lowercase(),
                frequency = 25,
                languageCode = languageCode
            )
        )
    }

    suspend fun deletePersonalWord(id: Long) = dao.deletePersonalWordById(id)

    suspend fun boostPersonalWordUsage(word: String) {
        dao.incrementWordFrequency(word)
    }

    suspend fun recordUserBigram(prevWord: String, nextWord: String) {
        val prev = prevWord.trim().lowercase()
        val next = nextWord.trim()
        if (prev.length < 2 || next.length < 2) return
        val key = "$prev|${next.lowercase()}"
        val existing = dao.getBigram(key)
        dao.upsertBigram(
            BigramEntity(
                pairKey = key,
                prevWord = prev,
                nextWord = next,
                count = (existing?.count ?: 0) + 1
            )
        )
    }

    suspend fun clearLearnedBigrams() = dao.clearBigrams()

    suspend fun saveEmojiMix(mix: SavedEmojiMixEntity) = dao.insertEmojiMix(mix)

    suspend fun deleteEmojiMix(id: Long) = dao.deleteEmojiMixById(id)

    suspend fun saveCustomLayout(
        id: Long = 0L,
        name: String,
        row1: String,
        row2: String,
        row3: String
    ): Long {
        return dao.upsertCustomLayout(
            CustomLayoutEntity(
                id = id,
                name = name.trim().ifEmpty { "Custom Order" },
                row1 = row1.trim(),
                row2 = row2.trim(),
                row3 = row3.trim()
            )
        )
    }

    suspend fun deleteCustomLayout(id: Long) = dao.deleteCustomLayoutById(id)

    suspend fun saveOrTouchClip(text: String, pinned: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        val existing = dao.findClipByText(clean)
        if (existing != null) {
            dao.upsertClip(
                existing.copy(
                    isPinned = existing.isPinned || pinned,
                    lastUsedAt = now
                )
            )
        } else {
            dao.upsertClip(
                ClipboardClipEntity(
                    text = clean,
                    isPinned = pinned,
                    createdAt = now,
                    lastUsedAt = now
                )
            )
        }
    }

    suspend fun setClipPinned(id: Long, pinned: Boolean) = dao.setClipPinned(id, pinned)

    suspend fun deleteClip(id: Long) = dao.deleteClipById(id)

    suspend fun clearUnpinnedClips() = dao.clearUnpinnedClips()

    companion object {
        @Volatile
        private var INSTANCE: PrismKeysRepository? = null

        fun getInstance(context: Context): PrismKeysRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PrismKeysRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
