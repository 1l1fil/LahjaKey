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
