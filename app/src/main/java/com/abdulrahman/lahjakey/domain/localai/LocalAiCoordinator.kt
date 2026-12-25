package com.abdulrahman.lahjakey.domain.localai

import com.abdulrahman.lahjakey.data.local.BigramEntity
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionEntity
import com.abdulrahman.lahjakey.data.local.LearnedWordEntity
import com.abdulrahman.lahjakey.ime.suggestion.SuggestionItem
import kotlin.math.ln

data class LocalAiOutput(
    val suggestions: List<SuggestionItem>,
    val smartEmoji: String? = null,
    val wordCountInSentence: Int = 0,
    val isAtWordBoundary: Boolean = true
)

/**
 * Coordinates LahjaKey v3.0's on-device local AI stack (<10ms off main thread):
 *   1. O(1) Valid-Word & Arabic Grammar Guard (IRONCLAD: valid "انا" NEVER corrects to "انتي")
 *   2. 4-Level Interpolated Backoff OnDeviceContextLM (4-gram / 3-gram / 2-gram / sentence topic)
 *   3. SymSpell Fast Fuzzy Index (12k+ AR / 6k+ EN)
 *   4. Personal 2D Touch-Offset Heatmap (Gaussian spatial proximity)
 *   5. Online Perceptron Style Reranker
 *   6. Universal 5-Layer SemanticEmojiEngine
 */
class LocalAiCoordinator(
    val symSpell: SymSpellCorrector = SymSpellCorrector(),
    val touchHeatmap: TouchHeatmapModel = TouchHeatmapModel(),
    val contextLm: OnDeviceContextLM = OnDeviceContextLM(),
    val reranker: OnlineStyleReranker = OnlineStyleReranker(),
    val emojiEngine: SemanticEmojiEngine = SemanticEmojiEngine()
) {
    @Volatile
    private var confirmedWordsAr: Map<String, LearnedWordEntity> = emptyMap()

    @Volatile
    private var confirmedWordsEn: Map<String, LearnedWordEntity> = emptyMap()

    @Volatile
    private var correctionsByTypo: Map<String, LearnedCorrectionEntity> = emptyMap()

    @Volatile
    private var bigramsByPrev: Map<String, List<BigramEntity>> = emptyMap()

    @Volatile
    private var extraShortcuts: List<String> = emptyList()

    // Snapshot of last candidate features for online perceptron updates when user taps a suggestion
    @Volatile
    private var lastFeatureMap: Map<String, CandidateFeatures> = emptyMap()

    @Volatile
    private var lastOrderedCandidates: List<String> = emptyList()

    fun updateConfirmedWords(words: List<LearnedWordEntity>) {
        val arMap = HashMap<String, LearnedWordEntity>()
        val enMap = HashMap<String, LearnedWordEntity>()
        for (w in words) {
            if (!w.isConfirmed) continue
            val norm = ArabicTextNormalizer.normalize(w.normalizedWord.ifBlank { w.word })
            if (norm.isEmpty()) continue
            if (w.language == "en") {
                val prev = enMap[norm]
                if (prev == null || w.useCount > prev.useCount) enMap[norm] = w
            } else {
                val prev = arMap[norm]
                if (prev == null || w.useCount > prev.useCount) arMap[norm] = w
            }
        }
        confirmedWordsAr = arMap
        confirmedWordsEn = enMap
    }

    fun updateCorrections(corrections: List<LearnedCorrectionEntity>) {
        val map = HashMap<String, LearnedCorrectionEntity>(corrections.size * 2)
        for (c in corrections) {
            val norm = ArabicTextNormalizer.normalize(c.typoNormalized)
            if (norm.isNotEmpty() && c.correctedWord.isNotBlank()) map[norm] = c
        }
        correctionsByTypo = map
    }

    fun updateBigrams(bigrams: List<BigramEntity>) {
        bigramsByPrev = bigrams
            .groupBy { ArabicTextNormalizer.normalize(it.prevWord) }
            .mapValues { (_, list) -> list.sortedByDescending { it.useCount }.take(8) }
    }

    fun updateShortcutTriggers(triggers: List<String>) {
        extraShortcuts = triggers.filter { it.isNotBlank() }
    }

    fun isKnownBaseWord(word: String, isArabic: Boolean): Boolean =
        symSpell.isInBaseDictionary(word, isArabic)

    fun isValidWord(word: String, isArabic: Boolean): Boolean {
        val confirmed = if (isArabic) confirmedWordsAr.keys else confirmedWordsEn.keys
        return symSpell.isValidWord(word, isArabic, confirmed)
    }

    fun suggest(
        textBeforeCursor: String,
        isArabic: Boolean,
        smartEmojiEnabled: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): LocalAiOutput {
        val sentenceSlice = ArabicTextNormalizer.currentSentenceSlice(textBeforeCursor, maxChars = 250)
        val allSentenceTokens = ArabicTextNormalizer.tokenizeSentence(sentenceSlice)
        val isBoundary = textBeforeCursor.isEmpty() || ArabicTextNormalizer.isBoundaryChar(textBeforeCursor.last())

        val smartEmoji = if (smartEmojiEnabled && textBeforeCursor.isNotBlank()) {
            emojiEngine.recommend(textBeforeCursor, limit = 1).firstOrNull()
        } else {
            null
        }

        // Case 1: Post-Space / boundary -> FULL-SENTENCE CONTEXT next-word & 2-word phrase predictions!
        if (isBoundary) {
            val preds = predictContextualNext(allSentenceTokens, isArabic, nowMs)
            lastFeatureMap = emptyMap()
            lastOrderedCandidates = preds
            return LocalAiOutput(
                suggestions = formatCenterHighlighted(preds, topIsCorrection = false),
                smartEmoji = smartEmoji,
                wordCountInSentence = allSentenceTokens.size,
                isAtWordBoundary = true
            )
        }

        val currentToken = ArabicTextNormalizer.extractCurrentToken(textBeforeCursor)
        if (currentToken.startsWith("/")) {
            val matches = extraShortcuts.filter { it.startsWith(currentToken, ignoreCase = true) }.take(3)
            return LocalAiOutput(
                suggestions = formatCenterHighlighted(matches, topIsCorrection = false),
                smartEmoji = null,
                wordCountInSentence = allSentenceTokens.size,
                isAtWordBoundary = false
            )
        }

        val normQuery = ArabicTextNormalizer.normalize(currentToken)
        if (normQuery.isEmpty()) {
            return LocalAiOutput(
                suggestions = formatCenterHighlighted(defaultStarters(isArabic), topIsCorrection = false),
                smartEmoji = smartEmoji,
                wordCountInSentence = allSentenceTokens.size,
                isAtWordBoundary = true
            )
        }

        val tokensBeforeCurrent = if (allSentenceTokens.isNotEmpty()) {
            allSentenceTokens.dropLast(1)
        } else {
            emptyList()
        }
        val isQueryArabic = isArabic || ArabicTextNormalizer.isMostlyArabic(currentToken)
        val learnedMap = if (isQueryArabic) confirmedWordsAr else confirmedWordsEn
        val maxDictFreq = symSpell.maxFrequency(isQueryArabic).coerceAtLeast(1L)
        val contextScores = contextLm.scoreMapForContext(tokensBeforeCurrent, isQueryArabic, nowMs)
        val prevWordNorm = tokensBeforeCurrent.lastOrNull()?.let { ArabicTextNormalizer.normalize(it) }
        val bigramBoosts = prevWordNorm?.let { bigramsByPrev[it] }
            ?.associate { ArabicTextNormalizer.normalize(it.nextWord) to it.useCount }
            .orEmpty()

        val scoredFeatures = HashMap<String, CandidateFeatures>(48)
        val scoredValues = HashMap<String, Double>(48)

        fun consider(
            word: String,
            norm: String,
            baseFreq: Long,
            spatialScore: Double,
            learnedCorrFeature: Double,
            exactPrefixBonus: Double
        ) {
            if (word.isBlank()) return
            val learned = learnedMap[norm]
            val personalFreq = if (learned != null) personalFrecencyNormalized(learned.useCount, learned.lastUsedAt, nowMs) else 0.0
            val ctxPair = contextScores[norm]
            val bigramScore = bigramBoosts[norm]?.let { ln(1.0 + it).coerceAtMost(3.5) / 3.5 } ?: 0.0
            val ctxNgramFeat = ((ctxPair?.first ?: 0.0) / 5.0).coerceIn(0.0, 1.5) + bigramScore * 0.75
            val topicFeat = ((ctxPair?.second ?: 0.0) / 3.0).coerceIn(0.0, 1.5)
            val baseFreqFeat = if (baseFreq > 0L) (ln(1.0 + baseFreq.toDouble()) / ln(1.0 + maxDictFreq.toDouble())) else 0.0

            val features = CandidateFeatures(
                spatial = spatialScore,
                contextNgram = ctxNgramFeat,
                sentenceTopic = topicFeat,
                learnedCorrection = learnedCorrFeature,
                personalFrecency = personalFreq,
                baseFreq = baseFreqFeat
            )
            val score = reranker.score(features) + exactPrefixBonus
            val prev = scoredValues[word]
            if (prev == null || score > prev) {
                scoredValues[word] = score
                scoredFeatures[word] = features
            }
        }

        // 1. Direct user-learned correction (always highest priority if user explicitly corrected this token)
        val directCorrection = correctionsByTypo[normQuery]
        if (directCorrection != null) {
            val corrNorm = ArabicTextNormalizer.normalize(directCorrection.correctedWord)
            val corrStrength = (1.0 + ln(1.0 + directCorrection.useCount) * 0.2).coerceAtMost(1.8)
            consider(
                word = directCorrection.correctedWord,
                norm = corrNorm,
                baseFreq = 0L,
                spatialScore = 1.0,
                learnedCorrFeature = corrStrength,
                exactPrefixBonus = 20.0
            )
        }

        // 2. IRONCLAD VALID-WORD GUARD:
        // If currentWord is ALREADY a valid word (e.g. "انا", "انت", "اني", "هسه", "شنو"),
        // NEVER suggest a different-meaning edit-distance-1 word (like "انتي" for "انا") as a correction!
        val currentIsValid = symSpell.isValidWord(currentToken, isQueryArabic, learnedMap.keys)

        if (currentIsValid && directCorrection == null) {
            // Keep orthographic exact form as primary (e.g. "أنا" or "انا")
            val exactDict = symSpell.exactEntry(currentToken, isQueryArabic)
            val displayExact = if (exactDict != null && exactDict.word != currentToken) exactDict.word else currentToken
            consider(
                word = displayExact,
                norm = normQuery,
                baseFreq = exactDict?.baseFreq ?: 50_000L,
                spatialScore = 1.0,
                learnedCorrFeature = 0.0,
                exactPrefixBonus = 18.0
            )
            // Legitimate longer prefix completions matching sentence context
            for (lw in learnedMap.values) {
                val lnw = ArabicTextNormalizer.normalize(lw.word)
                if (lnw != normQuery && lnw.startsWith(normQuery)) {
                    consider(lw.word, lnw, 0L, spatialScore = 0.85, learnedCorrFeature = 0.0, exactPrefixBonus = 8.0)
                }
            }
            for (entry in symSpell.prefixMatches(normQuery, isQueryArabic, limit = 16)) {
                if (entry.normalized != normQuery) {
                    val lenGap = (entry.normalized.length - normQuery.length).coerceAtLeast(1)
                    consider(entry.word, entry.normalized, entry.baseFreq, spatialScore = 0.78, learnedCorrFeature = 0.0, exactPrefixBonus = (5.0 - lenGap * 0.4).coerceAtLeast(1.0))
                }
            }
            // If few prefix completions exist, offer strong contextual next-word phrases combining currentToken so tapping expands cleanly!
            if (scoredValues.size < 3) {
                val nextCtx = predictContextualNext(allSentenceTokens, isQueryArabic, nowMs)
                for (nxt in nextCtx) {
                    val firstWord = nxt.substringBefore(' ')
                    val combined = "$currentToken $firstWord"
                    if (firstWord != currentToken && combined !in scoredValues) {
                        consider(
                            word = combined,
                            norm = ArabicTextNormalizer.normalize(combined),
                            baseFreq = 0L,
                            spatialScore = 0.0,
                            learnedCorrFeature = 0.0,
                            exactPrefixBonus = 2.5
                        )
                    }
                    if (scoredValues.size >= 4) break
                }
            }
        } else {
            // 3. Unknown / misspelled token -> SymSpell + Personal 2D Touch-Offset Heatmap + Prefix completions!
            // Confirmed personal words (prefix + fuzzy)
            for (lw in learnedMap.values) {
                val lnw = ArabicTextNormalizer.normalize(lw.word)
                if (lnw == normQuery) {
                    consider(lw.word, lnw, 0L, spatialScore = 1.0, learnedCorrFeature = 0.0, exactPrefixBonus = 15.0)
                } else if (lnw.startsWith(normQuery)) {
                    val gap = (lnw.length - normQuery.length).coerceAtLeast(1)
                    consider(lw.word, lnw, 0L, spatialScore = 0.90, learnedCorrFeature = 0.0, exactPrefixBonus = (10.5 - gap * 0.35).coerceAtLeast(4.0))
                } else if (normQuery.length >= 2 && SymSpellCorrector.damerauLevenshtein(normQuery, lnw) <= 2) {
                    val spatial = touchHeatmap.spatialSimilarity(normQuery, lnw, isQueryArabic)
                    consider(lw.word, lnw, 0L, spatialScore = spatial, learnedCorrFeature = 0.0, exactPrefixBonus = 6.0)
                }
            }

            // Prefix matches from bundled frequency dict
            for (entry in symSpell.prefixMatches(normQuery, isQueryArabic, limit = 20)) {
                val gap = (entry.normalized.length - normQuery.length).coerceAtLeast(0)
                consider(entry.word, entry.normalized, entry.baseFreq, spatialScore = 0.88, learnedCorrFeature = 0.0, exactPrefixBonus = (9.0 - gap * 0.4).coerceAtLeast(3.0))
            }

            // Fast SymSpell fuzzy matches scored by Personal 2D Touch-Offset Heatmap + Context!
            val fuzzy = symSpell.lookupFuzzy(normQuery, isQueryArabic, maxResults = 45)
            for ((entry, plainDist) in fuzzy) {
                val spatial = touchHeatmap.spatialSimilarity(normQuery, entry.normalized, isQueryArabic)
                val distBonus = if (plainDist == 1) 8.5 else 2.0
                consider(
                    word = entry.word,
                    norm = entry.normalized,
                    baseFreq = entry.baseFreq,
                    spatialScore = spatial,
                    learnedCorrFeature = 0.0,
                    exactPrefixBonus = distBonus
                )
            }
        }

        // Deduplicate by normalized form keeping highest scoring display variant
        val bestByNorm = LinkedHashMap<String, String>()
        val rankedAll = scoredValues.entries.sortedByDescending { it.value }
        for ((word, _) in rankedAll) {
            val norm = ArabicTextNormalizer.normalize(word)
            if (norm !in bestByNorm) {
                bestByNorm[norm] = word
                if (bestByNorm.size >= 3) break
            }
        }
        val ordered = bestByNorm.values.toList()
        lastFeatureMap = scoredFeatures
        lastOrderedCandidates = ordered

        val topWord = ordered.firstOrNull()
        val topNorm = topWord?.let { ArabicTextNormalizer.normalize(it) }
        val topIsCorrection = topNorm != null &&
            topNorm != normQuery &&
            !topNorm.startsWith(normQuery) &&
            (!currentIsValid || directCorrection != null)

        return LocalAiOutput(
            suggestions = formatCenterHighlighted(ordered, topIsCorrection = topIsCorrection),
            smartEmoji = smartEmoji,
            wordCountInSentence = allSentenceTokens.size,
            isAtWordBoundary = false
        )
    }

    /** Online perceptron weight update whenever user selects a suggestion chip. */
    fun notifySuggestionChosen(chosenWord: String) {
        val chosenFeats = lastFeatureMap[chosenWord] ?: return
        val runnerUpWord = lastOrderedCandidates.firstOrNull { it != chosenWord }
        val runnerUpFeats = runnerUpWord?.let { lastFeatureMap[it] }
        reranker.updateOnSelection(chosenFeats, runnerUpFeats)
    }

    private fun predictContextualNext(
        sentenceTokens: List<String>,
        isArabic: Boolean,
        nowMs: Long
    ): List<String> {
        val result = ArrayList<String>(3)
        val seen = HashSet<String>()

        if (sentenceTokens.isNotEmpty()) {
            // 1. Learned user bigrams (only for the actual immediately preceding word)
            val prevNorm = ArabicTextNormalizer.normalize(sentenceTokens.last())
            bigramsByPrev[prevNorm]?.forEach { bg ->
                if (seen.add(ArabicTextNormalizer.normalize(bg.nextWord))) {
                    result.add(bg.nextWord)
                    if (result.size >= 3) return result
                }
            }

            // 2. 4-level OnDeviceContextLM (4-gram / 3-gram / 2-gram / phrase / topic vectors)
            val ctxPreds = contextLm.predictNext(sentenceTokens, isArabic, nowMs, limit = 6)
            for (pred in ctxPreds) {
                if (seen.add(ArabicTextNormalizer.normalize(pred.token))) {
                    result.add(pred.token)
                    if (result.size >= 3) return result
                }
            }
        }

        // 3. Only at true start of sentence (empty context) fall back to starters — NEVER hijack mid-sentence!
        if (sentenceTokens.isEmpty()) {
            for (w in defaultStarters(isArabic)) {
                if (seen.add(ArabicTextNormalizer.normalize(w))) {
                    result.add(w)
                    if (result.size >= 3) return result
                }
            }
        }
        return result
    }

    private fun formatCenterHighlighted(ordered: List<String>, topIsCorrection: Boolean): List<SuggestionItem> {
        val distinct = ordered.distinct().take(3)
        return when (distinct.size) {
            0 -> emptyList()
            1 -> listOf(SuggestionItem(distinct[0], isPrimaryHighlight = true, isCorrection = topIsCorrection))
            2 -> listOf(
                SuggestionItem(distinct[1], isPrimaryHighlight = false, isCorrection = false),
                SuggestionItem(distinct[0], isPrimaryHighlight = true, isCorrection = topIsCorrection)
            )
            else -> listOf(
                SuggestionItem(distinct[1], isPrimaryHighlight = false, isCorrection = false),
                SuggestionItem(distinct[0], isPrimaryHighlight = true, isCorrection = topIsCorrection),
                SuggestionItem(distinct[2], isPrimaryHighlight = false, isCorrection = false)
            )
        }
    }

    private fun personalFrecencyNormalized(useCount: Int, lastUsedAtMs: Long, nowMs: Long): Double {
        if (useCount <= 0) return 0.0
        val ageHours = ((nowMs - lastUsedAtMs).coerceAtLeast(0L)) / 3_600_000.0
        val decay = 1.0 / (1.0 + ageHours / 168.0)
        return ((ln(1.0 + useCount) / 3.5) * decay).coerceIn(0.0, 1.5)
    }

    private fun defaultStarters(isArabic: Boolean): List<String> =
        if (isArabic) listOf("السلام", "شلونك", "مرحباً")
        else listOf("Hello", "Thanks", "Good")
}
