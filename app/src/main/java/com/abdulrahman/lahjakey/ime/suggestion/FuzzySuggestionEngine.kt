package com.abdulrahman.lahjakey.ime.suggestion

import android.content.Context
import androidx.compose.runtime.Immutable
import com.abdulrahman.lahjakey.data.local.BigramEntity
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionEntity
import com.abdulrahman.lahjakey.data.local.LearnedWordEntity
import com.abdulrahman.lahjakey.domain.localai.ArabicTextNormalizer
import com.abdulrahman.lahjakey.domain.localai.LocalAiCoordinator
import com.abdulrahman.lahjakey.domain.localai.LocalAiOutput
import com.abdulrahman.lahjakey.domain.localai.SymSpellCorrector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Immutable
data class SuggestionItem(
    val word: String,
    val isPrimaryHighlight: Boolean = false,
    val isCorrection: Boolean = false
)

/**
 * Facade delegating cleanly to the v3.0 on-device LocalAiCoordinator
 * (Valid-Word Guard + SymSpell + 2D TouchHeatmap + 4-Level ContextLM + Online Perceptron Reranker).
 */
class FuzzySuggestionEngine(
    private val context: Context? = null,
    val coordinator: LocalAiCoordinator = LocalAiCoordinator()
) {
    private val loadMutex = Mutex()

    @Volatile
    private var isLoaded = false

    suspend fun ensureLoaded() {
        if (isLoaded) return
        loadMutex.withLock {
            if (isLoaded) return@withLock
            withContext(Dispatchers.Default) {
                val arRaw = runCatching {
                    context?.assets?.open(AR_DICT_ASSET)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                val enRaw = runCatching {
                    context?.assets?.open(EN_DICT_ASSET)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                loadFromRawTsv(arRaw, enRaw)
            }
        }
    }

    fun loadFromRawTsv(arTsv: String, enTsv: String) {
        coordinator.symSpell.loadFromRawTsv(arTsv, enTsv)
        isLoaded = true
    }

    fun updateConfirmedWords(words: List<LearnedWordEntity>) = coordinator.updateConfirmedWords(words)

    fun updateCorrections(corrections: List<LearnedCorrectionEntity>) = coordinator.updateCorrections(corrections)

    fun updateBigrams(bigrams: List<BigramEntity>) = coordinator.updateBigrams(bigrams)

    fun updateShortcutTriggers(triggers: List<String>) = coordinator.updateShortcutTriggers(triggers)

    fun isKnownDictionaryWord(word: String, isArabic: Boolean): Boolean =
        coordinator.isKnownBaseWord(word, isArabic)

    fun suggestFull(
        textBeforeCursor: String,
        isArabic: Boolean,
        smartEmojiEnabled: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): LocalAiOutput = coordinator.suggest(textBeforeCursor, isArabic, smartEmojiEnabled, nowMs)

    fun suggest(
        textBeforeCursor: String,
        isArabic: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): List<SuggestionItem> = coordinator.suggest(textBeforeCursor, isArabic, smartEmojiEnabled = false, nowMs = nowMs).suggestions

    companion object {
        const val AR_DICT_ASSET = "dictionaries/ar_freq.tsv"
        const val EN_DICT_ASSET = "dictionaries/en_freq.tsv"
        const val LANG_AR = "ar"
        const val LANG_EN = "en"

        fun isBoundaryChar(ch: Char): Boolean = ArabicTextNormalizer.isBoundaryChar(ch)

        fun extractCurrentToken(textBeforeCursor: String): String =
            ArabicTextNormalizer.extractCurrentToken(textBeforeCursor)

        fun normalize(input: String): String = ArabicTextNormalizer.normalize(input)

        fun plainEditDistance(a: String, b: String): Int = SymSpellCorrector.damerauLevenshtein(a, b)
    }
}
