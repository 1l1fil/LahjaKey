package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.offline.OfflinePhrasebook
import com.abdulrahman.lahjakey.domain.util.CacheKeyNormalizer
import com.abdulrahman.lahjakey.domain.util.ShortcutRule
import com.abdulrahman.lahjakey.domain.util.TextShortcutExpander
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShortcutAndCacheNormalizerTest {

    @Test
    fun expandsShortcutAtStartAndAfterBoundary() {
        val rules = listOf(
            ShortcutRule("/email", "abdulrahman.yaser.cs@gmail.com"),
            ShortcutRule("/salam", "السلام عليكم")
        )
        val matchStart = TextShortcutExpander.findMatchBeforeCursor("/email", rules)
        assertNotNull(matchStart)
        assertEquals("abdulrahman.yaser.cs@gmail.com", matchStart?.expansion)
        assertEquals(6, matchStart?.replaceLength)

        val matchMid = TextShortcutExpander.findMatchBeforeCursor("راسلني على /email", rules)
        assertNotNull(matchMid)
        assertEquals("/email", matchMid?.trigger)

        val noMatchEmbedded = TextShortcutExpander.findMatchBeforeCursor("foo/email", rules)
        assertNull(noMatchEmbedded)
    }

    @Test
    fun cacheKeyNormalizationHandlesWhitespaceAndTatweel() {
        val key1 = CacheKeyNormalizer.buildCacheKey(
            sourceText = "  كيف   حالك  ",
            dialectId = "iraqi",
            toneId = "friendly",
            actionType = SmartActionType.CONVERT_DIALECT,
            autoDiacritics = false
        )
        val key2 = CacheKeyNormalizer.buildCacheKey(
            sourceText = "كيـف حالك",
            dialectId = "IRAQI",
            toneId = "friendly",
            actionType = SmartActionType.CONVERT_DIALECT,
            autoDiacritics = false
        )
        val keyWithDiacritics = CacheKeyNormalizer.buildCacheKey(
            sourceText = "كيف حالك",
            dialectId = "iraqi",
            toneId = "friendly",
            actionType = SmartActionType.CONVERT_DIALECT,
            autoDiacritics = true
        )
        assertEquals(key1, key2)
        assertNotEquals(key1, keyWithDiacritics)
    }

    @Test
    fun offlinePhrasebookResolvesAcrossAllDialects() {
        ArabicDialect.entries.forEach { dialect ->
            val translated = OfflinePhrasebook.lookup("كيف حالك؟", dialect)
            assertNotNull("Missing offline phrase for $dialect", translated)
        }
        assertEquals("شلونك؟ شكو ماكو؟", OfflinePhrasebook.lookup("كيف حالك", ArabicDialect.IRAQI))
    }
}
