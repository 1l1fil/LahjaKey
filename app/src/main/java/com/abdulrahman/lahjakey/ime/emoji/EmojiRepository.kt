package com.abdulrahman.lahjakey.ime.emoji

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.Locale

class EmojiRepository(
    private val context: Context? = null
) {
    private val mutex = Mutex()

    @Volatile
    private var cachedDataset: EmojiDataset? = null

    @Volatile
    private var cachedFlat: List<EmojiItem> = emptyList()

    suspend fun getDataset(): EmojiDataset {
        cachedDataset?.let { return it }
        return mutex.withLock {
            cachedDataset?.let { return@withLock it }
            withContext(Dispatchers.Default) {
                val raw = runCatching {
                    context?.assets?.open(ASSET_PATH)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()

                val parsed = if (raw.isNotBlank()) {
                    runCatching { parse(raw) }.getOrNull()
                } else {
                    null
                } ?: EmojiDataset(version = "empty", categories = emptyList())

                cachedDataset = parsed
                cachedFlat = parsed.categories.flatMap { it.items }
                parsed
            }
        }
    }

    suspend fun search(query: String): List<EmojiItem> {
        val dataset = getDataset()
        val trimmed = query.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return cachedFlat.ifEmpty { dataset.categories.flatMap { it.items } }
        return withContext(Dispatchers.Default) {
            cachedFlat.filter { item ->
                item.emoji.contains(trimmed) ||
                    item.name.lowercase(Locale.ROOT).contains(trimmed) ||
                    item.keywordsAr.contains(trimmed)
            }
        }
    }

    companion object {
        const val ASSET_PATH = "emojis_full.json"

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun parse(jsonString: String): EmojiDataset =
            json.decodeFromString(EmojiDataset.serializer(), jsonString)
    }
}
