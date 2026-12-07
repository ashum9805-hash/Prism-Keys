package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PrismKeysDao {
    // Personal Dictionary
    @Query("SELECT * FROM personal_words ORDER BY frequency DESC, word ASC")
    fun observePersonalWords(): Flow<List<PersonalWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalWord(word: PersonalWordEntity)

    @Query("DELETE FROM personal_words WHERE id = :id")
    suspend fun deletePersonalWordById(id: Long)

    @Query("UPDATE personal_words SET frequency = frequency + 1 WHERE LOWER(word) = LOWER(:word)")
    suspend fun incrementWordFrequency(word: String)

    // Saved Emoji Mixes
    @Query("SELECT * FROM saved_emoji_mixes ORDER BY createdAt DESC")
    fun observeSavedEmojiMixes(): Flow<List<SavedEmojiMixEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmojiMix(mix: SavedEmojiMixEntity)

    @Query("DELETE FROM saved_emoji_mixes WHERE id = :id")
    suspend fun deleteEmojiMixById(id: Long)

    // User Bigrams (Context Predictions)
    @Query("SELECT * FROM user_bigrams ORDER BY count DESC")
    fun observeUserBigrams(): Flow<List<BigramEntity>>

    @Query("SELECT * FROM user_bigrams WHERE pairKey = :key LIMIT 1")
    suspend fun getBigram(key: String): BigramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBigram(bigram: BigramEntity)

    @Query("DELETE FROM user_bigrams")
    suspend fun clearBigrams()

    // Custom Layouts
    @Query("SELECT * FROM custom_layouts ORDER BY createdAt DESC")
    fun observeCustomLayouts(): Flow<List<CustomLayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomLayout(layout: CustomLayoutEntity): Long

    @Query("DELETE FROM custom_layouts WHERE id = :id")
    suspend fun deleteCustomLayoutById(id: Long)

    // Clipboard & Long-Term Pinned Snippets
    @Query("SELECT * FROM clipboard_clips ORDER BY isPinned DESC, lastUsedAt DESC")
    fun observeClipboardClips(): Flow<List<ClipboardClipEntity>>

    @Query("SELECT * FROM clipboard_clips WHERE text = :text LIMIT 1")
    suspend fun findClipByText(text: String): ClipboardClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(clip: ClipboardClipEntity): Long

    @Query("UPDATE clipboard_clips SET isPinned = :pinned WHERE id = :id")
    suspend fun setClipPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_clips WHERE id = :id")
    suspend fun deleteClipById(id: Long)

    @Query("DELETE FROM clipboard_clips WHERE isPinned = 0")
    suspend fun clearUnpinnedClips()
}
