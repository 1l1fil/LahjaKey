package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.offline.LocalDialectEngine
import com.abdulrahman.lahjakey.domain.offline.model.CustomLexiconRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LocalDialectEngineTest {

    private fun loadRealEngine(): LocalDialectEngine {
        val base = listOf(
            File("src/main/assets/dialect_lexicon"),
            File("app/src/main/assets/dialect_lexicon")
        ).first { it.exists() }
        return LocalDialectEngine.fromJsonStrings(
            coreJson = File(base, "core_concepts.json").readText(Charsets.UTF_8),
            phrasesJson = File(base, "phrases.json").readText(Charsets.UTF_8),
            slangAdultJson = File(base, "slang_adult.json").readText(Charsets.UTF_8)
        )
    }

    @Test
    fun loadsAllThreeLexiconsAcrossAllFifteenDialects() {
        val engine = loadRealEngine()
        assertTrue("Expected >= 350 entries, got ${engine.totalEntriesCount}", engine.totalEntriesCount >= 350)

        ArabicDialect.entries.forEach { dialect ->
            val out = engine.convert("كيف حالك؟", dialect, unfilteredSlangMode = true)
            assertTrue("Empty conversion for $dialect", out.text.isNotBlank())
            assertTrue("Expected phrase match for $dialect", out.matchedPhrase)
        }
    }

    @Test
    fun preservesUrlsEmailsMentionsHashtagsNumbersAndEmojis() {
        val engine = loadRealEngine()
        val input = "أنا أريد https://example.com مع @abdulrahman #لهجة_كي الساعة 10 😂 و +9647701234567"
        val out = engine.convert(input, ArabicDialect.EGYPTIAN, unfilteredSlangMode = true)
        assertTrue(out.text.contains("https://example.com"))
        assertTrue(out.text.contains("@abdulrahman"))
        assertTrue(out.text.contains("#لهجة_كي"))
        assertTrue(out.text.contains("10"))
        assertTrue(out.text.contains("😂"))
        assertTrue(out.text.contains("9647701234567"))
        // Should convert أنا أريد -> Egyptian عايز
        assertTrue("Expected Egyptian lexical conversion in: ${out.text}", out.text.contains("عايز"))
    }

    @Test
    fun convertsMultiWordPhrasesAndCrossDialectTokens() {
        val engine = loadRealEngine()
        val iraqi = engine.convert("أنا مشغول الآن", ArabicDialect.IRAQI)
        assertEquals("آني مشغول هسا", iraqi.text)

        val moroccan = engine.convert("أنا مشغول الآن", ArabicDialect.MOROCCAN_DARIJA)
        assertEquals("أنا مشغول دابا", moroccan.text)

        val cross = engine.convert("آني أريد أروح هسا", ArabicDialect.SYRIAN)
        assertTrue("Expected Syrian particles in: ${cross.text}", cross.text.contains("هلق") && cross.text.contains("بدي"))
    }

    @Test
    fun customUserLexiconOverridesBuiltInEntries() {
        val engine = loadRealEngine()
        val rules = listOf(
            CustomLexiconRule(
                sourceText = "الآن",
                targetDialect = ArabicDialect.IRAQI.id,
                replacement = "بهاللحظة",
                priority = 999,
                isAdultOrSlang = false
            )
        )
        val out = engine.convert("مشغول الآن", ArabicDialect.IRAQI, customRules = rules)
        assertTrue("Expected custom override 'بهاللحظة' in: ${out.text}", out.text.contains("بهاللحظة"))
    }

    @Test
    fun unfilteredToggleControlsSlangAdultMapping() {
        val engine = loadRealEngine()
        val unfilteredOut = engine.convert("اخرس", ArabicDialect.IRAQI, unfilteredSlangMode = true)
        val filteredOut = engine.convert("اخرس", ArabicDialect.IRAQI, unfilteredSlangMode = false)

        assertTrue("Expected blunt Iraqi slang when unfiltered ON: ${unfilteredOut.text}", unfilteredOut.text.contains("انجب"))
        assertNotEquals(unfilteredOut.text, filteredOut.text)
    }
}
