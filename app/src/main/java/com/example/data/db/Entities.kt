package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "personal_words",
    indices = [Index(value = ["word"], unique = true)]
)
data class PersonalWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val shortcut: String = "",
    val frequency: Int = 10,
    val languageCode: String = "en",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_emoji_mixes")
data class SavedEmojiMixEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emojiA: String,
    val emojiB: String,
    val styleName: String,
    val caption: String = "",
    val auraColorHex: Long = 0xFF38BDF8L,
    val scaleRatio: Float = 1.0f,
    val emojiOutput: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_bigrams")
data class BigramEntity(
    @PrimaryKey val pairKey: String,
    val prevWord: String,
    val nextWord: String,
    val count: Int = 1
)

@Entity(tableName = "custom_layouts")
data class CustomLayoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val row1: String,
    val row2: String,
    val row3: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "clipboard_clips")
data class ClipboardClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = System.currentTimeMillis()
)
