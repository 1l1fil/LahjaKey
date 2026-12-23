package com.abdulrahman.lahjakey.ime.suggestion

import com.abdulrahman.lahjakey.data.local.BigramDao
import com.abdulrahman.lahjakey.data.local.BigramEntity
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionDao
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionEntity
import com.abdulrahman.lahjakey.data.local.LearnedWordDao
import com.abdulrahman.lahjakey.data.local.LearnedWordEntity

/**
 * Storage abstraction so PersonalLearningManager works seamlessly against Room in production
 * and lightweight in-memory stores in JVM unit tests.
 */
interface PersonalLearningStore {
    suspend fun getAllWords(): List<LearnedWordEntity>
    suspend fun findWord(normalized: String, language: String): LearnedWordEntity?
    suspend fun upsertWord(entity: LearnedWordEntity)
    suspend fun deleteWordByNormalized(normalized: String)

    suspend fun getAllCorrections(): List<LearnedCorrectionEntity>
    suspend fun findCorrection(typoNormalized: String): LearnedCorrectionEntity?
    suspend fun upsertCorrection(entity: LearnedCorrectionEntity)
    suspend fun deleteCorrectionByTypo(typoNormalized: String)

    suspend fun getAllBigrams(): List<BigramEntity>
    suspend fun findBigram(prevWord: String, nextWord: String): BigramEntity?
    suspend fun upsertBigram(entity: BigramEntity)

    suspend fun clearAll()
}

class RoomPersonalLearningStore(
    private val learnedWordDao: LearnedWordDao,
    private val learnedCorrectionDao: LearnedCorrectionDao,
    private val bigramDao: BigramDao
) : PersonalLearningStore {
    override suspend fun getAllWords(): List<LearnedWordEntity> = learnedWordDao.getAll()
    override suspend fun findWord(normalized: String, language: String): LearnedWordEntity? =
        learnedWordDao.findByNormalized(normalized, language)
    override suspend fun upsertWord(entity: LearnedWordEntity) = learnedWordDao.upsert(entity)
    override suspend fun deleteWordByNormalized(normalized: String) =
        learnedWordDao.deleteByNormalized(normalized)

    override suspend fun getAllCorrections(): List<LearnedCorrectionEntity> = learnedCorrectionDao.getAll()
    override suspend fun findCorrection(typoNormalized: String): LearnedCorrectionEntity? =
        learnedCorrectionDao.findByTypo(typoNormalized)
    override suspend fun upsertCorrection(entity: LearnedCorrectionEntity) = learnedCorrectionDao.upsert(entity)
    override suspend fun deleteCorrectionByTypo(typoNormalized: String) =
        learnedCorrectionDao.deleteByTypo(typoNormalized)

    override suspend fun getAllBigrams(): List<BigramEntity> = bigramDao.getAll()
    override suspend fun findBigram(prevWord: String, nextWord: String): BigramEntity? =
        bigramDao.find(prevWord, nextWord)
    override suspend fun upsertBigram(entity: BigramEntity) = bigramDao.upsert(entity)

    override suspend fun clearAll() {
        learnedWordDao.deleteAll()
        learnedCorrectionDao.deleteAll()
        bigramDao.deleteAll()
    }
}

private data class CommittedWordRecord(
    val word: String,
    val normalized: String,
    val language: String,
    val startOffset: Int,
    val endOffset: Int,
    val committedAtMs: Long
)

/**
 * Anti-typo personal vocabulary, correction learning (tap-to-correct + manual-edit detection),
 * and bigram prediction manager with strict privacy guards.
 */
class PersonalLearningManager(
    private val store: PersonalLearningStore,
    private val suggestionEngine: FuzzySuggestionEngine
) {
    private val recentCommitted = ArrayDeque<CommittedWordRecord>(2)
    private var activeManualEditTarget: CommittedWordRecord? = null

    suspend fun refreshEngineCache() {
        suggestionEngine.updateConfirmedWords(store.getAllWords().filter { it.isConfirmed })
        suggestionEngine.updateCorrections(store.getAllCorrections())
        suggestionEngine.updateBigrams(store.getAllBigrams())
    }

    /** Called when user presses Space/punctuation/Enter to commit a word. */
    suspend fun onWordCommitted(
        word: String,
        wordStartOffset: Int,
        isArabic: Boolean,
        isSensitiveField: Boolean,
        learningEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (isSensitiveField || !learningEnabled) return
        val clean = word.trim()
        if (clean.length < 2 || clean.startsWith("/") || clean.any { it.isDigit() }) return
        val lang = if (isArabic) FuzzySuggestionEngine.LANG_AR else FuzzySuggestionEngine.LANG_EN
        val norm = FuzzySuggestionEngine.normalize(clean)
        if (norm.isEmpty()) return

        // Check manual-edit detection state machine (typo + Space -> backspace & fix within 15s)
        val editTarget = activeManualEditTarget
        activeManualEditTarget = null
        if (editTarget != null &&
            (nowMs - editTarget.committedAtMs) <= MANUAL_EDIT_WINDOW_MS &&
            editTarget.normalized != norm &&
            FuzzySuggestionEngine.plainEditDistance(editTarget.normalized, norm) in 1..2
        ) {
            recordLearnedCorrection(
                typoWord = editTarget.word,
                correctedWord = clean,
                isArabic = isArabic,
                nowMs = nowMs
            )
            // Replace record in recent history with corrected word
            if (recentCommitted.isNotEmpty() && recentCommitted.last().normalized == editTarget.normalized) {
                recentCommitted.removeLast()
            }
            pushCommitted(CommittedWordRecord(clean, norm, lang, wordStartOffset, wordStartOffset + clean.length, nowMs))
            return
        }

        // Update bigram from previous committed word -> current word
        val prev = recentCommitted.lastOrNull()
        if (prev != null && prev.language == lang && prev.normalized != norm && (nowMs - prev.committedAtMs) <= 60_000L) {
            incrementBigram(prev.normalized, clean)
        }

        // Staged Anti-Typo Guard
        val inBaseDict = suggestionEngine.isKnownDictionaryWord(clean, isArabic)
        val existing = store.findWord(norm, lang)
        if (inBaseDict) {
            val updated = if (existing == null) {
                LearnedWordEntity(
                    word = clean,
                    normalizedWord = norm,
                    language = lang,
                    useCount = 1,
                    pendingCount = 0,
                    isConfirmed = true,
                    lastUsedAt = nowMs
                )
            } else {
                existing.copy(
                    word = clean,
                    useCount = existing.useCount + 1,
                    isConfirmed = true,
                    lastUsedAt = nowMs
                )
            }
            store.upsertWord(updated)
        } else {
            val updated = when {
                existing == null -> LearnedWordEntity(
                    word = clean,
                    normalizedWord = norm,
                    language = lang,
                    useCount = 0,
                    pendingCount = 1,
                    isConfirmed = false,
                    lastUsedAt = nowMs
                )
                existing.isConfirmed -> existing.copy(
                    word = clean,
                    useCount = existing.useCount + 1,
                    lastUsedAt = nowMs
                )
                else -> {
                    val newPending = existing.pendingCount + 1
                    // Promote unknown word ONLY when typed >= 2 separate times without editing/deleting
                    val confirmNow = newPending >= 2
                    existing.copy(
                        word = clean,
                        pendingCount = if (confirmNow) 0 else newPending,
                        useCount = if (confirmNow) 2 else existing.useCount,
                        isConfirmed = confirmNow,
                        lastUsedAt = nowMs
                    )
                }
            }
            store.upsertWord(updated)
        }

        pushCommitted(CommittedWordRecord(clean, norm, lang, wordStartOffset, wordStartOffset + clean.length, nowMs))
        refreshEngineCache()
    }

    /** Trigger 1: User tapped a suggestion chip to complete or correct the typed word. */
    suspend fun onSuggestionTapped(
        originalToken: String,
        chosenWord: String,
        wordStartOffset: Int,
        isArabic: Boolean,
        isSensitiveField: Boolean,
        learningEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (isSensitiveField || !learningEnabled) return
        val cleanChosen = chosenWord.trim()
        if (cleanChosen.isEmpty()) return
        val lang = if (isArabic) FuzzySuggestionEngine.LANG_AR else FuzzySuggestionEngine.LANG_EN
        val chosenNorm = FuzzySuggestionEngine.normalize(cleanChosen)
        val origNorm = FuzzySuggestionEngine.normalize(originalToken.trim())

        activeManualEditTarget = null

        val isTypoCorrection = origNorm.length >= 2 &&
            origNorm != chosenNorm &&
            !chosenNorm.startsWith(origNorm)

        if (isTypoCorrection) {
            recordLearnedCorrection(
                typoWord = originalToken.trim(),
                correctedWord = cleanChosen,
                isArabic = isArabic,
                nowMs = nowMs
            )
        } else {
            confirmAndIncrementWord(cleanChosen, lang, nowMs)
            val prev = recentCommitted.lastOrNull()
            if (prev != null && prev.language == lang && prev.normalized != chosenNorm && (nowMs - prev.committedAtMs) <= 60_000L) {
                incrementBigram(prev.normalized, cleanChosen)
            }
            refreshEngineCache()
        }
        pushCommitted(CommittedWordRecord(cleanChosen, chosenNorm, lang, wordStartOffset, wordStartOffset + cleanChosen.length, nowMs))
    }

    /** Called on Backspace to detect manual edit into one of the last 2 committed words. */
    fun onBackspacePressed(cursorPositionAfterDelete: Int, nowMs: Long = System.currentTimeMillis()) {
        if (activeManualEditTarget != null) return
        val target = recentCommitted.lastOrNull { rec ->
            (nowMs - rec.committedAtMs) <= MANUAL_EDIT_WINDOW_MS &&
                cursorPositionAfterDelete >= rec.startOffset &&
                cursorPositionAfterDelete <= rec.endOffset + 1
        }
        if (target != null) {
            activeManualEditTarget = target
        }
    }

    /** Clears pending edit target on cursor jump away from the edited word. */
    fun resetManualEditState() {
        activeManualEditTarget = null
    }

    suspend fun clearAllPersonalData() {
        recentCommitted.clear()
        activeManualEditTarget = null
        store.clearAll()
        refreshEngineCache()
    }

    suspend fun addManualWord(word: String, isArabic: Boolean, nowMs: Long = System.currentTimeMillis()) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        val lang = if (isArabic) FuzzySuggestionEngine.LANG_AR else FuzzySuggestionEngine.LANG_EN
        confirmAndIncrementWord(clean, lang, nowMs)
        refreshEngineCache()
    }

    suspend fun addManualCorrection(typo: String, correctedWord: String, isArabic: Boolean, nowMs: Long = System.currentTimeMillis()) {
        val t = typo.trim()
        val c = correctedWord.trim()
        if (t.isEmpty() || c.isEmpty()) return
        recordLearnedCorrection(t, c, isArabic, nowMs)
    }

    private suspend fun recordLearnedCorrection(
        typoWord: String,
        correctedWord: String,
        isArabic: Boolean,
        nowMs: Long
    ) {
        val typoNorm = FuzzySuggestionEngine.normalize(typoWord)
        val lang = if (isArabic) FuzzySuggestionEngine.LANG_AR else FuzzySuggestionEngine.LANG_EN
        if (typoNorm.isNotEmpty() && typoNorm != FuzzySuggestionEngine.normalize(correctedWord)) {
            val existingCorr = store.findCorrection(typoNorm)
            val updatedCorr = if (existingCorr == null) {
                LearnedCorrectionEntity(
                    typoNormalized = typoNorm,
                    correctedWord = correctedWord,
                    useCount = 1,
                    lastUsedAt = nowMs
                )
            } else {
                existingCorr.copy(
                    correctedWord = correctedWord,
                    useCount = existingCorr.useCount + 1,
                    lastUsedAt = nowMs
                )
            }
            store.upsertCorrection(updatedCorr)
            // Remove/demote typo from learned words so it never pollutes suggestions
            store.deleteWordByNormalized(typoNorm)
        }
        confirmAndIncrementWord(correctedWord, lang, nowMs)
        refreshEngineCache()
    }

    private suspend fun confirmAndIncrementWord(word: String, lang: String, nowMs: Long) {
        val norm = FuzzySuggestionEngine.normalize(word)
        if (norm.isEmpty()) return
        val existing = store.findWord(norm, lang)
        val updated = if (existing == null) {
            LearnedWordEntity(
                word = word,
                normalizedWord = norm,
                language = lang,
                useCount = 1,
                pendingCount = 0,
                isConfirmed = true,
                lastUsedAt = nowMs
            )
        } else {
            existing.copy(
                word = word,
                useCount = existing.useCount + 1,
                pendingCount = 0,
                isConfirmed = true,
                lastUsedAt = nowMs
            )
        }
        store.upsertWord(updated)
    }

    private suspend fun incrementBigram(prevNorm: String, nextWord: String) {
        val existing = store.findBigram(prevNorm, nextWord)
        val updated = if (existing == null) {
            BigramEntity(prevWord = prevNorm, nextWord = nextWord, useCount = 1)
        } else {
            existing.copy(useCount = existing.useCount + 1)
        }
        store.upsertBigram(updated)
    }

    private fun pushCommitted(record: CommittedWordRecord) {
        if (recentCommitted.size >= 2) {
            recentCommitted.removeFirst()
        }
        recentCommitted.addLast(record)
    }

    companion object {
        const val MANUAL_EDIT_WINDOW_MS = 15_000L
    }
}
