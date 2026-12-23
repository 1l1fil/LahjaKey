package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.data.local.BigramEntity
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionEntity
import com.abdulrahman.lahjakey.data.local.LearnedWordEntity
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ime.suggestion.FuzzySuggestionEngine
import com.abdulrahman.lahjakey.ime.suggestion.PersonalLearningManager
import com.abdulrahman.lahjakey.ime.suggestion.PersonalLearningStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private class InMemoryLearningStore : PersonalLearningStore {
    val words = linkedMapOf<Pair<String, String>, LearnedWordEntity>()
    val corrections = linkedMapOf<String, LearnedCorrectionEntity>()
    val bigrams = linkedMapOf<Pair<String, String>, BigramEntity>()

    override suspend fun getAllWords(): List<LearnedWordEntity> = words.values.toList()
    override suspend fun findWord(normalized: String, language: String): LearnedWordEntity? =
        words[normalized to language]
    override suspend fun upsertWord(entity: LearnedWordEntity) {
        words[entity.normalizedWord to entity.language] = entity
    }
    override suspend fun deleteWordByNormalized(normalized: String) {
        words.keys.filter { it.first == normalized }.forEach { words.remove(it) }
    }

    override suspend fun getAllCorrections(): List<LearnedCorrectionEntity> = corrections.values.toList()
    override suspend fun findCorrection(typoNormalized: String): LearnedCorrectionEntity? = corrections[typoNormalized]
    override suspend fun upsertCorrection(entity: LearnedCorrectionEntity) {
        corrections[entity.typoNormalized] = entity
    }
    override suspend fun deleteCorrectionByTypo(typoNormalized: String) {
        corrections.remove(typoNormalized)
    }

    override suspend fun getAllBigrams(): List<BigramEntity> = bigrams.values.toList()
    override suspend fun findBigram(prevWord: String, nextWord: String): BigramEntity? =
        bigrams[prevWord to nextWord]
    override suspend fun upsertBigram(entity: BigramEntity) {
        bigrams[entity.prevWord to entity.nextWord] = entity
    }

    override suspend fun clearAll() {
        words.clear()
        corrections.clear()
        bigrams.clear()
    }
}

class AdaptiveSuggestionsTest {

    private fun resolveAsset(relativePath: String): File {
        val direct = File("src/main/assets/$relativePath")
        if (direct.exists()) return direct
        return File("app/src/main/assets/$relativePath")
    }

    private fun loadRealEngine(): FuzzySuggestionEngine {
        val ar = resolveAsset("dictionaries/ar_freq.tsv").readText(Charsets.UTF_8)
        val en = resolveAsset("dictionaries/en_freq.tsv").readText(Charsets.UTF_8)
        val engine = FuzzySuggestionEngine()
        engine.loadFromRawTsv(ar, en)
        return engine
    }

    @Test
    fun bundledDictionariesHaveRequiredSize() {
        val arLines = resolveAsset("dictionaries/ar_freq.tsv").readLines().filter { it.isNotBlank() }
        val enLines = resolveAsset("dictionaries/en_freq.tsv").readLines().filter { it.isNotBlank() }
        assertTrue("Expected >= 8000 Arabic words, got ${arLines.size}", arLines.size >= 8000)
        assertTrue("Expected >= 5000 English words, got ${enLines.size}", enLines.size >= 5000)
    }

    @Test
    fun commonArabicTyposSuggestExpectedCorrectionInHighlightedCenterSlot() {
        val engine = loadRealEngine()
        val cases = listOf(
            "اويد" to "اريد",
            "شلوذك" to "شلونك",
            "السلاو" to "السلام",
            "حبيبب" to "حبيبي",
            "اليومم" to "اليوم"
        )
        for ((typo, expected) in cases) {
            val suggestions = engine.suggest(typo, isArabic = true)
            val primary = suggestions.firstOrNull { it.isPrimaryHighlight }
            assertNotNull("Expected primary suggestion for '$typo', got $suggestions", primary)
            assertEquals(
                "For typo '$typo', expected '$expected' in highlighted slot, got $suggestions",
                FuzzySuggestionEngine.normalize(expected),
                FuzzySuggestionEngine.normalize(primary!!.word)
            )
        }
    }

    @Test
    fun autoCorrectOnSpaceDefaultsToOff() {
        assertFalse(UserPreferences().autoCorrectOnSpace)
    }

    @Test
    fun tapToCorrectSavesCorrectionAndDemotesTypo() = runTest {
        val engine = loadRealEngine()
        val store = InMemoryLearningStore()
        val learning = PersonalLearningManager(store, engine)

        learning.onSuggestionTapped(
            originalToken = "اويد",
            chosenWord = "اريد",
            wordStartOffset = 0,
            isArabic = true,
            isSensitiveField = false,
            learningEnabled = true,
            nowMs = 1_000_000L
        )

        val savedCorr = store.findCorrection(FuzzySuggestionEngine.normalize("اويد"))
        assertNotNull(savedCorr)
        assertEquals("اريد", savedCorr?.correctedWord)
        assertNull(store.findWord(FuzzySuggestionEngine.normalize("اويد"), FuzzySuggestionEngine.LANG_AR))

        val savedGood = store.findWord(FuzzySuggestionEngine.normalize("اريد"), FuzzySuggestionEngine.LANG_AR)
        assertTrue(savedGood?.isConfirmed == true)
        assertEquals(1, savedGood?.useCount)
    }

    @Test
    fun stagedAntiTypoGuardIgnoresSingleUnknownWordButConfirmsOnSecondType() = runTest {
        val engine = loadRealEngine()
        val store = InMemoryLearningStore()
        val learning = PersonalLearningManager(store, engine)
        val unknownSlang = "خوشگال"

        // First blind commit: must NOT be confirmed yet!
        learning.onWordCommitted(
            word = unknownSlang,
            wordStartOffset = 0,
            isArabic = true,
            isSensitiveField = false,
            learningEnabled = true,
            nowMs = 1_000L
        )
        val afterFirst = store.findWord(FuzzySuggestionEngine.normalize(unknownSlang), FuzzySuggestionEngine.LANG_AR)
        assertNotNull(afterFirst)
        assertFalse("Unknown word typed once must NOT be confirmed", afterFirst!!.isConfirmed)

        // Second deliberate commit: now confirmed!
        learning.onWordCommitted(
            word = unknownSlang,
            wordStartOffset = 0,
            isArabic = true,
            isSensitiveField = false,
            learningEnabled = true,
            nowMs = 5_000L
        )
        val afterSecond = store.findWord(FuzzySuggestionEngine.normalize(unknownSlang), FuzzySuggestionEngine.LANG_AR)
        assertTrue("Unknown word typed twice must become confirmed", afterSecond?.isConfirmed == true)
    }

    @Test
    fun manualEditDetectionLearnsCorrectionAndRanksItFirstNextTime() = runTest {
        val engine = loadRealEngine()
        val store = InMemoryLearningStore()
        val learning = PersonalLearningManager(store, engine)

        // 1. User types "اويد" + Space
        learning.onWordCommitted("اويد", 0, isArabic = true, isSensitiveField = false, learningEnabled = true, nowMs = 10_000L)
        // 2. User backspaces into "اويد" within 15s and fixes to "اريد"
        learning.onBackspacePressed(cursorPositionAfterDelete = 3, nowMs = 12_000L)
        learning.onWordCommitted("اريد", 0, isArabic = true, isSensitiveField = false, learningEnabled = true, nowMs = 14_000L)

        val corr = store.findCorrection(FuzzySuggestionEngine.normalize("اويد"))
        assertNotNull(corr)
        assertEquals("اريد", corr?.correctedWord)
        assertNull(store.findWord(FuzzySuggestionEngine.normalize("اويد"), FuzzySuggestionEngine.LANG_AR))

        val next = engine.suggest("اويد", isArabic = true, nowMs = 20_000L)
        assertEquals("اريد", next.firstOrNull { it.isPrimaryHighlight }?.word)
    }

    @Test
    fun frequentPersonalWordOutranksGenericWordAndTrainsBigrams() = runTest {
        val engine = loadRealEngine()
        val store = InMemoryLearningStore()
        val learning = PersonalLearningManager(store, engine)

        // Confirm a custom personal word "كربلائي" and use it many times
        learning.addManualWord("كربلائي", isArabic = true, nowMs = 100_000L)
        repeat(15) {
            learning.onWordCommitted("كربلائي", 0, isArabic = true, isSensitiveField = false, learningEnabled = true, nowMs = 100_000L + it)
        }
        val prefixSuggestions = engine.suggest("كرب", isArabic = true, nowMs = 101_000L)
        assertEquals("كربلائي", prefixSuggestions.firstOrNull { it.isPrimaryHighlight }?.word)

        // Train bigram: "شلونك" -> "خوي"
        learning.onWordCommitted("شلونك", 0, isArabic = true, isSensitiveField = false, learningEnabled = true, nowMs = 200_000L)
        learning.onWordCommitted("خوي", 6, isArabic = true, isSensitiveField = false, learningEnabled = true, nowMs = 201_000L)
        val nextWord = engine.suggest("شلونك ", isArabic = true, nowMs = 202_000L)
        assertTrue("Expected bigram 'خوي' in post-space predictions: $nextWord", nextWord.any { it.word == "خوي" })
    }

    @Test
    fun sensitiveFieldBlocksPersonalLearning() = runTest {
        val engine = loadRealEngine()
        val store = InMemoryLearningStore()
        val learning = PersonalLearningManager(store, engine)

        learning.onWordCommitted("SecretPass", 0, isArabic = false, isSensitiveField = true, learningEnabled = true)
        learning.onSuggestionTapped("teh", "the", 0, isArabic = false, isSensitiveField = true, learningEnabled = true)
        assertTrue(store.words.isEmpty())
        assertTrue(store.corrections.isEmpty())
        assertTrue(store.bigrams.isEmpty())
    }
}
