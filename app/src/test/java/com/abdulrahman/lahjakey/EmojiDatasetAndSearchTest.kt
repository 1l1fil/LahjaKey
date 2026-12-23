package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.data.local.EmojiUsageEntity
import com.abdulrahman.lahjakey.ime.emoji.EmojiFrecencyManager
import com.abdulrahman.lahjakey.ime.emoji.EmojiRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiDatasetAndSearchTest {

    private fun loadDatasetJson(): String {
        val direct = File("src/main/assets/emojis_full.json")
        return if (direct.exists()) direct.readText(Charsets.UTF_8)
        else File("app/src/main/assets/emojis_full.json").readText(Charsets.UTF_8)
    }

    @Test
    fun datasetContainsHuggingAndEmoji13To16AdditionsAndIraqFlag() {
        val dataset = EmojiRepository.parse(loadDatasetJson())
        val allItems = dataset.categories.flatMap { it.items }
        val unique = allItems.map { it.emoji }.toSet()

        assertTrue("Expected >= 1850 unique emojis, got ${unique.size}", unique.size >= 1850)
        val required = listOf(
            "🫂", "🤗", "🇮🇶", "🥹", "🫠", "🫶", "🩷", "🩵", "🩶",
            "🫨", "🫡", "🫢", "🫣", "🫤", "🫥", "🫦", "🫧", "🪩", "🪪",
            "🪫", "🪬", "🐦‍🔥", "🙂‍↔️", "🙂‍↕️"
        )
        for (emoji in required) {
            assertTrue("Missing expected emoji $emoji", emoji in unique)
        }
    }

    @Test
    fun arabicQueryHugReturnsBothPeopleHuggingAndHuggingFace() {
        val dataset = EmojiRepository.parse(loadDatasetJson())
        val results = EmojiRepository.searchInDataset(dataset, "حضن").map { it.emoji }.toSet()
        assertTrue("Expected 🫂 for query 'حضن', got $results", "🫂" in results)
        assertTrue("Expected 🤗 for query 'حضن', got $results", "🤗" in results)
    }

    @Test
    fun mostUsedFrecencySortingCapsAt48AndIncludesStarterSet() {
        val now = 10_000_000_000L
        val emptyRanked = EmojiFrecencyManager.rankMostUsed(emptyList(), nowMs = now)
        assertEquals(EmojiFrecencyManager.STARTER_EMOJIS, emptyRanked)

        val records = listOf(
            EmojiUsageEntity("🔥", useCount = 3, lastUsedAt = now - 86_400_000L),
            EmojiUsageEntity("🫂", useCount = 12, lastUsedAt = now - 60_000L),
            EmojiUsageEntity("🇮🇶", useCount = 6, lastUsedAt = now - 120_000L)
        )
        val ranked = EmojiFrecencyManager.rankMostUsed(records, nowMs = now)
        assertEquals("🫂", ranked[0])
        assertEquals("🇮🇶", ranked[1])
        assertEquals("most_used", EmojiRepository.MOST_USED_CATEGORY_ID)

        val overflow = (1..60).map { i -> EmojiUsageEntity("e$i", useCount = i, lastUsedAt = now - i * 1000L) }
        assertEquals(48, EmojiFrecencyManager.rankMostUsed(overflow, nowMs = now).size)
    }
}
