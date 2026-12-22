package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.ime.emoji.EmojiRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiDatasetTest {

    @Test
    fun bundledUnicodeDatasetHasFullCategoriesAndMetadata() {
        val file = listOf(
            File("src/main/assets/emojis_full.json"),
            File("app/src/main/assets/emojis_full.json")
        ).first { it.exists() }

        val dataset = EmojiRepository.parse(file.readText(Charsets.UTF_8))
        assertEquals(9, dataset.categories.size)
        dataset.categories.forEach { cat ->
            assertTrue("Category ${cat.id} should not be empty", cat.items.isNotEmpty())
        }

        val allItems = dataset.categories.flatMap { it.items }
        val uniqueEmojis = allItems.map { it.emoji }.toSet()
        assertTrue("Expected >= 1800 unique emojis, got ${uniqueEmojis.size}", uniqueEmojis.size >= 1800)
        assertTrue("Iraq flag 🇮🇶 must be included", "🇮🇶" in uniqueEmojis)

        val hasZwj = allItems.any { it.emoji.contains('\u200D') }
        assertTrue("Dataset must contain ZWJ emojis", hasZwj)

        val hasSkinTones = allItems.any { it.skinTones.isNotEmpty() }
        assertTrue("Dataset must contain Fitzpatrick skin-tone metadata", hasSkinTones)

        val hasArabicAliases = allItems.any { it.keywordsAr.contains("العراق") || it.keywordsAr.contains("قلب") }
        assertTrue("Dataset must contain Arabic search aliases", hasArabicAliases)
    }
}
