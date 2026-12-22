package com.abdulrahman.lahjakey.ime.emoji

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class EmojiDataset(
    val version: String,
    val categories: List<EmojiCategoryData>
)

@Serializable
@Immutable
data class EmojiCategoryData(
    val id: String,
    val icon: String,
    val arabicLabel: String,
    val englishLabel: String,
    val items: List<EmojiItem>
)

@Serializable
@Immutable
data class EmojiItem(
    val emoji: String,
    val name: String,
    val keywordsAr: String = "",
    val skinTones: List<String> = emptyList()
)
