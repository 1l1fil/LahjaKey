package com.abdulrahman.lahjakey.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversion_cache",
    indices = [
        Index(value = ["updatedAtMs"]),
        Index(value = ["isFavorite"])
    ]
)
data class ConversionCacheEntity(
    @PrimaryKey val cacheKey: String,
    val sourceText: String,
    val convertedText: String,
    val dialectId: String,
    val toneId: String,
    val actionType: String,
    val autoDiacritics: Boolean,
    val isFavorite: Boolean = false,
    val hitCount: Int = 0,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(
    tableName = "clipboard_items",
    indices = [
        Index(value = ["text"], unique = true),
        Index(value = ["isPinned", "createdAtMs"])
    ]
)
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isPinned: Boolean = false,
    val createdAtMs: Long
)

@Entity(
    tableName = "text_shortcuts",
    indices = [Index(value = ["trigger"], unique = true)]
)
data class TextShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trigger: String,
    val expansion: String,
    val label: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_lexicon",
    indices = [
        Index(value = ["targetDialect"]),
        Index(value = ["sourceText", "targetDialect"], unique = true)
    ]
)
data class CustomLexiconEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conceptKey: String = "",
    val sourceText: String,
    val targetDialect: String,
    val replacement: String,
    val category: String = "custom",
    val priority: Int = 100,
    val isAdultOrSlang: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "learned_words",
    indices = [
        Index(value = ["normalizedWord", "language"], unique = true),
        Index(value = ["isConfirmed", "useCount"])
    ]
)
data class LearnedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val normalizedWord: String,
    val language: String,
    val useCount: Int = 0,
    val pendingCount: Int = 0,
    val isConfirmed: Boolean = false,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "learned_corrections",
    indices = [
        Index(value = ["typoNormalized"], unique = true),
        Index(value = ["useCount"])
    ]
)
data class LearnedCorrectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val typoNormalized: String,
    val correctedWord: String,
    val useCount: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bigrams",
    primaryKeys = ["prevWord", "nextWord"],
    indices = [
        Index(value = ["prevWord", "useCount"])
    ]
)
data class BigramEntity(
    val prevWord: String,
    val nextWord: String,
    val useCount: Int = 1
)

@Entity(
    tableName = "emoji_usage",
    indices = [
        Index(value = ["useCount", "lastUsedAt"])
    ]
)
data class EmojiUsageEntity(
    @PrimaryKey val emoji: String,
    val useCount: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "context_ngrams",
    primaryKeys = ["contextKey", "nextToken"],
    indices = [
        Index(value = ["contextKey", "count"])
    ]
)
data class ContextNgramEntity(
    val contextKey: String,
    val nextToken: String,
    val isPhrase: Boolean = false,
    val count: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "topic_contexts",
    primaryKeys = ["topicWord", "targetWord"],
    indices = [
        Index(value = ["topicWord", "count"])
    ]
)
data class TopicContextEntity(
    val topicWord: String,
    val targetWord: String,
    val count: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "learned_emoji_associations",
    primaryKeys = ["triggerNorm", "emoji"],
    indices = [
        Index(value = ["triggerNorm", "count"])
    ]
)
data class LearnedEmojiAssociationEntity(
    val triggerNorm: String,
    val emoji: String,
    val count: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)


