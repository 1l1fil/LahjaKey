package com.abdulrahman.lahjakey.ime.emoji

import com.abdulrahman.lahjakey.data.local.EmojiUsageDao
import com.abdulrahman.lahjakey.data.local.EmojiUsageEntity
import kotlin.math.ln

/**
 * Ranks Most-Used emojis by frecency (frequency + recency decay), capped at 48 slots,
 * pre-populated with a curated starter set until naturally replaced by user selections.
 */
object EmojiFrecencyManager {

    const val MAX_MOST_USED = 48

    val STARTER_EMOJIS: List<String> = listOf(
        "😂", "❤️", "😭", "🫂", "🤗", "🔥", "😍", "👍", "🙏", "✨", "🥺", "😊"
    )

    fun frecencyScore(useCount: Int, lastUsedAtMs: Long, nowMs: Long): Double {
        if (useCount <= 0) return 0.0
        val ageHours = ((nowMs - lastUsedAtMs).coerceAtLeast(0L)) / 3_600_000.0
        val recencyWeight = 1.0 / (1.0 + ageHours / 72.0)
        val immediateBoost = if (ageHours < 1.0) 0.35 else 0.0
        return (ln(1.0 + useCount.toDouble()) * recencyWeight) + immediateBoost
    }

    fun rankMostUsed(
        records: List<EmojiUsageEntity>,
        nowMs: Long = System.currentTimeMillis(),
        limit: Int = MAX_MOST_USED
    ): List<String> {
        val ranked = records
            .sortedWith(
                compareByDescending<EmojiUsageEntity> { frecencyScore(it.useCount, it.lastUsedAt, nowMs) }
                    .thenByDescending { it.lastUsedAt }
                    .thenByDescending { it.useCount }
            )
            .map { it.emoji }

        val result = ArrayList<String>(minOf(limit, ranked.size + STARTER_EMOJIS.size))
        val seen = HashSet<String>(result.size + 16)
        for (e in ranked) {
            if (e.isNotEmpty() && seen.add(e)) {
                result.add(e)
                if (result.size >= limit) return result
            }
        }
        for (e in STARTER_EMOJIS) {
            if (seen.add(e)) {
                result.add(e)
                if (result.size >= limit) return result
            }
        }
        return result
    }

    suspend fun recordUsage(
        dao: EmojiUsageDao,
        emoji: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val clean = emoji.trim()
        if (clean.isEmpty()) return
        val existing = dao.find(clean)
        val updated = if (existing == null) {
            EmojiUsageEntity(emoji = clean, useCount = 1, lastUsedAt = nowMs)
        } else {
            existing.copy(useCount = existing.useCount + 1, lastUsedAt = nowMs)
        }
        dao.upsert(updated)
    }
}
