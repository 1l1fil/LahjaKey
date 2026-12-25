package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.LanguageDirectionDetector
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.model.TranslationDirection
import com.abdulrahman.lahjakey.domain.prompt.PromptBuilder
import com.abdulrahman.lahjakey.ime.text.ChunkedTextCommitter
import com.abdulrahman.lahjakey.ime.text.ClipboardQuickPastePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardLongTextAndTranslateReplyTest {

    @Test
    fun chunkedTextCommitterPreserves15kCharsAndEmojiSurrogatePairs() {
        val base = "أ".repeat(3999) + "😀" + "Hello World! ".repeat(850)
        assertTrue("Expected >= 15,000 chars, got ${base.length}", base.length >= 15_000)
        assertTrue(base.length <= ChunkedTextCommitter.MAX_CLIPBOARD_LENGTH)

        val chunks = ChunkedTextCommitter.splitIntoChunks(base, 4_000)
        assertTrue(chunks.size >= 4)
        for (chunk in chunks) {
            assertFalse("Chunk must NOT end with dangling high surrogate", Character.isHighSurrogate(chunk.last()))
        }
        assertEquals(base, chunks.joinToString(""))
    }

    @Test
    fun quickPastePolicyHonorsThreeMinuteWindow() {
        val t0 = 1_000_000L
        assertTrue(ClipboardQuickPastePolicy.isFresh(t0, t0 + 30_000L))
        assertTrue(ClipboardQuickPastePolicy.isFresh(t0, t0 + 180_000L))
        assertFalse(ClipboardQuickPastePolicy.isFresh(t0, t0 + 180_001L))
        assertFalse(ClipboardQuickPastePolicy.isFresh(0L, t0))
    }

    @Test
    fun arabiziIsCompletelyRemovedFromSmartActionTypes() {
        val names = SmartActionType.entries.map { it.name.lowercase() }
        val ids = SmartActionType.entries.map { it.id.lowercase() }
        assertTrue(names.none { "arabizi" in it })
        assertTrue(ids.none { "arabizi" in it })
    }

    @Test
    fun bidirectionalLanguageDetectorDetectsEnglishAndArabic() {
        val en = "Hey! Are we still meeting tomorrow afternoon at the coffee shop near campus?"
        assertEquals(TranslationDirection.EN_TO_AR, LanguageDirectionDetector.detectEffectiveDirection(en, TranslationDirection.AUTO))

        val ar = "شلونك حبيبي اليوم؟ ان شاء الله نلتقي باجر العصر بالجامعة"
        assertEquals(TranslationDirection.AR_TO_EN, LanguageDirectionDetector.detectEffectiveDirection(ar, TranslationDirection.AUTO))

        assertEquals(TranslationDirection.EN_TO_AR, LanguageDirectionDetector.detectEffectiveDirection(ar, TranslationDirection.EN_TO_AR))
        assertEquals(TranslationDirection.AR_TO_EN, LanguageDirectionDetector.detectEffectiveDirection(en, TranslationDirection.AR_TO_EN))
    }

    @Test
    fun smartReplyPromptIncludesIncomingInstructionAndIraqiDefault() {
        val payload = PromptBuilder.buildSmartReply(
            incomingMessage = "وينك اليوم ما بينت؟",
            instruction = "امزح وياه وگله باجر",
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.NATURAL,
            unfilteredSlangMode = true
        )
        assertTrue(payload.expectJsonArray)
        assertTrue(payload.systemInstruction.contains("Iraqi"))
        assertTrue(payload.userPrompt.contains("وينك اليوم ما بينت؟"))
        assertTrue(payload.userPrompt.contains("امزح وياه وگله باجر"))
    }
}
