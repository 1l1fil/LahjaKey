package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.prompt.PromptBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialectAndPromptBuilderTest {

    @Test
    fun allFifteenDialectsHaveExactIdsAndGuides() {
        val expectedIds = listOf(
            "msa", "iraqi", "egyptian", "saudi", "kuwaiti",
            "emirati", "qatari", "syrian", "lebanese", "jordanian",
            "palestinian", "yemeni", "sudanese", "moroccan_darija", "algerian"
        )
        assertEquals(15, ArabicDialect.entries.size)
        assertEquals(expectedIds, ArabicDialect.entries.map { it.id })
        ArabicDialect.entries.forEach { dialect ->
            assertTrue("Arabic name blank for ${dialect.id}", dialect.arabicName.isNotBlank())
            assertTrue("Linguistic guide blank for ${dialect.id}", dialect.linguisticGuide.length > 40)
        }
    }

    @Test
    fun allSevenToneModifiersExist() {
        assertEquals(7, ToneModifier.entries.size)
        ToneModifier.entries.forEach { tone ->
            assertTrue(tone.arabicName.isNotBlank())
            assertTrue(tone.promptInstruction.isNotBlank())
        }
    }

    @Test
    fun promptBuilderExtractsAndPreservesVerbatimTokens() {
        val sample = "راجع الرابط https://example.com/a?b=1 مع @abdulrahman #لهجة_كي أو اتصل على +9647701234567 الساعة 10 😂"
        val tokens = PromptBuilder.extractPreservedTokens(sample)
        assertTrue(tokens.contains("https://example.com/a?b=1"))
        assertTrue(tokens.contains("@abdulrahman"))
        assertTrue(tokens.contains("#لهجة_كي"))
        assertTrue(tokens.any { it.contains("9647701234567") })
        assertTrue(tokens.contains("10"))

        val payload = PromptBuilder.build(
            text = sample,
            action = SmartActionType.CONVERT_DIALECT,
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.FRIENDLY,
            autoDiacritics = true
        )
        assertFalse(payload.expectJsonArray)
        assertTrue(payload.systemInstruction.contains("iraqi"))
        assertTrue(payload.systemInstruction.contains("VERBATIM"))
        assertTrue(payload.systemInstruction.contains("تشكيل"))
        assertTrue(payload.userPrompt.contains("https://example.com/a?b=1"))
        assertTrue(payload.userPrompt.contains("@abdulrahman"))
        assertTrue(payload.userPrompt.contains("#لهجة_كي"))
        assertTrue(payload.userPrompt.contains("😂"))
    }

    @Test
    fun quickRepliesPromptRequestsJsonArray() {
        val payload = PromptBuilder.build(
            text = "شلونك باجر نطلع؟",
            action = SmartActionType.QUICK_REPLIES,
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.NATURAL,
            autoDiacritics = false
        )
        assertTrue(payload.expectJsonArray)
        assertTrue(payload.systemInstruction.contains("JSON array"))
    }

    @Test
    fun defaultModelIsFlashLiteAndNotDeprecated() {
        assertEquals("gemini-3.5-flash-lite", ModelPreset.DEFAULT_MODEL_ID)
        assertEquals(
            "gemini-3.5-flash-lite",
            ModelPreset.resolveModelId(ModelPreset.GEMINI_3_5_FLASH_LITE, "")
        )
        assertEquals(
            "gemini-helium",
            ModelPreset.resolveModelId(ModelPreset.GEMINI_HELIUM, "")
        )
        assertEquals(
            "my-custom-model",
            ModelPreset.resolveModelId(ModelPreset.CUSTOM, " my-custom-model ")
        )
    }

    @Test
    fun spellingTranslationSmartReplyAndCompletionPromptsWorkWithoutArabizi() {
        val spelling = PromptBuilder.build(
            text = "آني هسا رايح للجامعه",
            action = SmartActionType.FIX_SPELLING_GRAMMAR,
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.NATURAL,
            autoDiacritics = false
        )
        assertTrue(spelling.systemInstruction.contains("do NOT convert it to MSA"))

        val autoTranslate = PromptBuilder.buildTranslation(
            text = "Hello my friend, how are you doing today?",
            direction = com.abdulrahman.lahjakey.domain.model.TranslationDirection.AUTO,
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.NATURAL,
            autoDiacritics = false,
            unfilteredSlangMode = true
        )
        assertTrue(autoTranslate.systemInstruction.contains("Arabic"))

        val smartReply = PromptBuilder.buildSmartReply(
            incomingMessage = "تجي اليوم نطلع؟",
            instruction = "اعتذر منه بأدب",
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.NATURAL,
            unfilteredSlangMode = true
        )
        assertTrue(smartReply.expectJsonArray)
        assertTrue(smartReply.systemInstruction.contains("Iraqi"))
        assertTrue(smartReply.userPrompt.contains("اعتذر منه بأدب"))

        val completion = PromptBuilder.build(
            text = "اليوم الجو حلو كلش وأحب",
            action = SmartActionType.COMPLETE_SENTENCE,
            dialect = ArabicDialect.IRAQI,
            tone = ToneModifier.NATURAL,
            autoDiacritics = false
        )
        assertTrue(completion.systemInstruction.contains("continuation"))
    }
}
