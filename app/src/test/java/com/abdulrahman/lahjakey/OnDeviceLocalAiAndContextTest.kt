package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.data.local.LearnedWordEntity
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.localai.CandidateFeatures
import com.abdulrahman.lahjakey.domain.localai.LocalAiCoordinator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OnDeviceLocalAiAndContextTest {

    private fun readAsset(relativePath: String): String {
        val direct = File("src/main/assets/$relativePath")
        return if (direct.exists()) direct.readText(Charsets.UTF_8)
        else File("app/src/main/assets/$relativePath").readText(Charsets.UTF_8)
    }

    private fun buildCoordinator(): LocalAiCoordinator {
        val coord = LocalAiCoordinator()
        coord.symSpell.loadFromRawTsv(
            arTsv = readAsset("dictionaries/ar_freq.tsv"),
            enTsv = readAsset("dictionaries/en_freq.tsv")
        )
        coord.contextLm.loadCorporaFromJson(
            arJson = readAsset("dictionaries/context_ngrams_ar.json"),
            enJson = readAsset("dictionaries/context_ngrams_en.json")
        )
        return coord
    }

    @Test
    fun validWordGuardNeverCorrectsAnaToAnti() {
        val coord = buildCoordinator()
        val outAna = coord.suggest("انا", isArabic = true, smartEmojiEnabled = false)
        val suggestedWords = outAna.suggestions.map { it.word }
        assertFalse("Valid word 'انا' must NEVER suggest 'انتي', got $suggestedWords", suggestedWords.any { it.contains("انتي") })
        val topAna = outAna.suggestions.firstOrNull { it.isPrimaryHighlight }
        assertFalse("Valid word 'انا' must NOT be flagged as a correction", topAna?.isCorrection == true)

        val outAni = coord.suggest("اني", isArabic = true, smartEmojiEnabled = false)
        assertFalse("Valid word 'اني' must NEVER suggest 'انت' as correction", outAni.suggestions.any { it.word == "انت" })
    }

    @Test
    fun fullContextPredictsPhrasesAndSpammedUnigramNeverHijacks() {
        val coord = buildCoordinator()
        // Spam unrelated word "الف" 50 times in user's personal learned words
        coord.updateConfirmedWords(
            listOf(
                LearnedWordEntity(
                    word = "الف",
                    normalizedWord = "الف",
                    language = "ar",
                    useCount = 50,
                    pendingCount = 50,
                    isConfirmed = true,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        )

        val tohfaNext = coord.suggest("تحفة ", isArabic = true, smartEmojiEnabled = false).suggestions.map { it.word }
        assertTrue("Expected 'فنية' after 'تحفة ', got $tohfaNext", tohfaNext.any { it.contains("فنية") })
        assertFalse("Spammed unigram 'الف' must NOT hijack 'تحفة '", tohfaNext.any { it == "الف" })

        val salamNext = coord.suggest("السلام ", isArabic = true, smartEmojiEnabled = false).suggestions.map { it.word }
        assertTrue("Expected 'عليكم' after 'السلام ', got $salamNext", salamNext.any { it.contains("عليكم") })
        assertFalse("Spammed unigram 'الف' must NOT hijack 'السلام '", salamNext.any { it == "الف" })

        val anaNext = coord.suggest("انا ", isArabic = true, smartEmojiEnabled = false).suggestions.map { it.word }
        val expectedFirstPerson = setOf("اريد", "جاي", "هسه", "ما", "رايح", "احب", "عندي", "اقول")
        assertTrue(
            "Expected 1st-person continuation after 'انا ', got $anaNext",
            anaNext.any { w -> expectedFirstPerson.any { fp -> w.startsWith(fp) } }
        )
    }

    @Test
    fun dynamicFourWordSentenceLearningPredictsLearnedContinuation() = runBlocking {
        val coord = buildCoordinator()
        repeat(4) {
            coord.contextLm.learnSentence(
                sentenceText = "مشروع لهجة كي ممتاز",
                isSensitiveField = false,
                learningEnabled = true
            )
        }
        val preds = coord.suggest("مشروع لهجة ", isArabic = true, smartEmojiEnabled = false).suggestions.map { it.word }
        assertTrue("Expected learned continuation containing 'كي' after 'مشروع لهجة ', got $preds", preds.any { it.contains("كي") })
    }

    @Test
    fun symSpellAndTouchHeatmapFixAdjacentSlipsAndPerceptronShiftsRank() {
        val coord = buildCoordinator()

        val aqzal = coord.suggest("اقزل", isArabic = true, smartEmojiEnabled = false)
        assertEquals("اقول", aqzal.suggestions.firstOrNull { it.isPrimaryHighlight }?.word)

        val afool = coord.suggest("افول", isArabic = true, smartEmojiEnabled = false)
        assertEquals("اقول", afool.suggestions.firstOrNull { it.isPrimaryHighlight }?.word)

        val awead = coord.suggest("اويد", isArabic = true, smartEmojiEnabled = false)
        assertEquals("اريد", awead.suggestions.firstOrNull { it.isPrimaryHighlight }?.word)

        // Verify online perceptron updates nudge weights toward chosen features
        val beforeWeight = coord.reranker.currentWeights().wContextNgram
        val chosen = CandidateFeatures(spatial = 0.2, contextNgram = 1.4, sentenceTopic = 0.8, learnedCorrection = 0.0, personalFrecency = 0.1, baseFreq = 0.2)
        val runnerUp = CandidateFeatures(spatial = 0.9, contextNgram = 0.1, sentenceTopic = 0.0, learnedCorrection = 0.0, personalFrecency = 0.1, baseFreq = 0.8)
        repeat(5) {
            coord.reranker.updateOnSelection(chosen, runnerUp)
        }
        val afterWeight = coord.reranker.currentWeights().wContextNgram
        assertTrue("Expected context weight to rise ($beforeWeight -> $afterWeight)", afterWeight > beforeWeight)

        assertFalse("Space must NOT auto-overwrite typed text by default", UserPreferences().autoCorrectOnSpace)
    }
}
