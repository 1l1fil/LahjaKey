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
        return withContext(Dispatchers.Default) {
            searchInDataset(dataset, query, cachedFlat)
        }
    }

    companion object {
        const val ASSET_PATH = "emojis_full.json"
        const val MOST_USED_CATEGORY_ID = "most_used"

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun parse(jsonString: String): EmojiDataset =
            json.decodeFromString(EmojiDataset.serializer(), jsonString)

        fun normalizeArabic(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input.lowercase(Locale.ROOT)) {
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ة' -> sb.append('ه')
                    'ى' -> sb.append('ي')
                    '\u0640', in '\u064B'..'\u065F', '\u0670' -> Unit
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        fun searchInDataset(
            dataset: EmojiDataset,
            query: String,
            flatCache: List<EmojiItem>? = null
        ): List<EmojiItem> {
            val flat = if (!flatCache.isNullOrEmpty()) flatCache else dataset.categories.flatMap { it.items }
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return flat
            val normQuery = normalizeArabic(trimmed)
            val lowQuery = trimmed.lowercase(Locale.ROOT)
            return flat.filter { item ->
                item.emoji.contains(trimmed) ||
                    item.name.lowercase(Locale.ROOT).contains(lowQuery) ||
                    normalizeArabic(item.keywordsAr).contains(normQuery)
            }
        }
    }
}

