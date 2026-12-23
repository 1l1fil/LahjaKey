package com.abdulrahman.lahjakey.ime.suggestion

import android.content.Context
import androidx.compose.runtime.Immutable
import com.abdulrahman.lahjakey.data.local.BigramEntity
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionEntity
import com.abdulrahman.lahjakey.data.local.LearnedWordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.min

@Immutable
data class SuggestionItem(
    val word: String,
    val isPrimaryHighlight: Boolean = false,
    val isCorrection: Boolean = false
)

@Immutable
data class DictEntry(
    val word: String,
    val normalized: String,
    val baseFreq: Long,
    val charMask: Long
)

/**
 * High-speed, layout-aware fuzzy suggestion & adaptive frecency ranking engine.
 *
 * - Runs completely off the main thread when called from ImeController (<15ms).
 * - Uses bundled frequency dictionaries (12,000 Arabic + 6,000 English words).
 * - Uses an in-memory hot cache mirrored from Room for confirmed words, learned corrections, and bigrams.
 * - Orders 3-slot output as [#2 (left), #1 (center, isPrimaryHighlight = true), #3 (right)].
 */
class FuzzySuggestionEngine(
    private val context: Context? = null
) {
    private val loadMutex = Mutex()

    @Volatile
    private var isLoaded = false

    @Volatile
    private var arAllEntries: List<DictEntry> = emptyList()

    @Volatile
    private var arByLength: Map<Int, List<DictEntry>> = emptyMap()

    @Volatile
    private var arByPrefix1: Map<Char, List<DictEntry>> = emptyMap()

    @Volatile
    private var arKnownNormalized: Set<String> = emptySet()

    @Volatile
    private var enAllEntries: List<DictEntry> = emptyList()

    @Volatile
    private var enByLength: Map<Int, List<DictEntry>> = emptyMap()

    @Volatile
    private var enByPrefix1: Map<Char, List<DictEntry>> = emptyMap()

    @Volatile
    private var enKnownNormalized: Set<String> = emptySet()

    // In-memory hot cache mirrored from Room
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
        val arParsed = parseTsv(arTsv, isArabic = true)
        val enParsed = parseTsv(enTsv, isArabic = false)

        arAllEntries = arParsed
        arByLength = arParsed.groupBy { it.normalized.length }
        arByPrefix1 = arParsed.groupBy { it.normalized.first() }
        arKnownNormalized = arParsed.mapTo(HashSet(arParsed.size * 2)) { it.normalized }

        enAllEntries = enParsed
        enByLength = enParsed.groupBy { it.normalized.length }
        enByPrefix1 = enParsed.groupBy { it.normalized.first() }
        enKnownNormalized = enParsed.mapTo(HashSet(enParsed.size * 2)) { it.normalized }

        isLoaded = true
    }

    fun updateConfirmedWords(words: List<LearnedWordEntity>) {
        val arMap = HashMap<String, LearnedWordEntity>()
        val enMap = HashMap<String, LearnedWordEntity>()
        for (w in words) {
            if (!w.isConfirmed) continue
            val norm = normalize(w.normalizedWord.ifBlank { w.word })
            if (norm.isEmpty()) continue
            if (w.language == LANG_EN) {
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
            val norm = normalize(c.typoNormalized)
            if (norm.isNotEmpty() && c.correctedWord.isNotBlank()) {
                map[norm] = c
            }
        }
        correctionsByTypo = map
    }

    fun updateBigrams(bigrams: List<BigramEntity>) {
        bigramsByPrev = bigrams
            .groupBy { normalize(it.prevWord) }
            .mapValues { (_, list) -> list.sortedByDescending { it.useCount }.take(6) }
    }

    fun updateShortcutTriggers(triggers: List<String>) {
        extraShortcuts = triggers.filter { it.isNotBlank() }
    }

    fun isKnownDictionaryWord(word: String, isArabic: Boolean): Boolean {
        val norm = normalize(word)
        if (norm.isEmpty()) return false
        return if (isArabic) norm in arKnownNormalized else norm in enKnownNormalized
    }

    fun suggest(
        textBeforeCursor: String,
        isArabic: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): List<SuggestionItem> {
        val endsWithBoundary = textBeforeCursor.isEmpty() || isBoundaryChar(textBeforeCursor.last())
        if (endsWithBoundary) {
            val prevWord = extractPreviousWord(textBeforeCursor)
            val predicted = predictNextWords(prevWord, isArabic)
            return formatCenterHighlighted(predicted, topIsCorrection = false)
        }

        val currentToken = extractCurrentToken(textBeforeCursor)
        if (currentToken.isBlank()) {
            return formatCenterHighlighted(defaultStarters(isArabic), topIsCorrection = false)
        }

        if (currentToken.startsWith("/")) {
            val matches = extraShortcuts.filter { it.startsWith(currentToken, ignoreCase = true) }.take(3)
            return if (matches.isNotEmpty()) {
                formatCenterHighlighted(matches, topIsCorrection = false)
            } else {
                emptyList()
            }
        }

        val normQuery = normalize(currentToken)
        if (normQuery.isEmpty()) {
            return formatCenterHighlighted(defaultStarters(isArabic), topIsCorrection = false)
        }

        val isQueryArabic = isArabic || currentToken.any { it in '\u0600'..'\u06FF' }
        val ranked = rankCandidates(
            rawQuery = currentToken,
            normQuery = normQuery,
            prevWord = extractWordBeforeCurrent(textBeforeCursor),
            isArabic = isQueryArabic,
            nowMs = nowMs
        )

        if (ranked.isEmpty()) {
            return emptyList()
        }

        val topWord = ranked.first()
        val topNorm = normalize(topWord)
        val topIsCorrection = topNorm != normQuery && !topNorm.startsWith(normQuery)
        return formatCenterHighlighted(ranked.take(3), topIsCorrection = topIsCorrection)
    }

    private fun rankCandidates(
        rawQuery: String,
        normQuery: String,
        prevWord: String?,
        isArabic: Boolean,
        nowMs: Long
    ): List<String> {
        val candidates = HashMap<String, Double>(64)
        val learnedMap = if (isArabic) confirmedWordsAr else confirmedWordsEn
        val allEntries = if (isArabic) arAllEntries else enAllEntries
        val byLength = if (isArabic) arByLength else enByLength
        val byPrefix1 = if (isArabic) arByPrefix1 else enByPrefix1
        val bigramMap = prevWord?.let { bigramsByPrev[normalize(it)] }
            ?.associate { normalize(it.nextWord) to it.useCount }
            .orEmpty()

        val maxDictFreq = allEntries.firstOrNull()?.baseFreq?.coerceAtLeast(1L) ?: 1L
        val qLen = normQuery.length
        val qMask = charBitMask(normQuery)

        fun addCandidate(word: String, norm: String, baseFreq: Long, editPenalty: Double, exactOrPrefixBonus: Double) {
            if (word.isBlank()) return
            val learned = learnedMap[norm]
            val personalScore = if (learned != null) personalFrecencyScore(learned.useCount, learned.lastUsedAt, nowMs) else 0.0
            val bigramBoost = bigramMap[norm]?.let { ln(1.0 + it.toDouble()) * 6.0 } ?: 0.0
            val dictScore = if (baseFreq > 0L) {
                (ln(1.0 + baseFreq.toDouble()) / ln(1.0 + maxDictFreq.toDouble())) * 10.0
            } else {
                0.0
            }
            val score = exactOrPrefixBonus + personalScore + bigramBoost + dictScore - editPenalty
            val existing = candidates[word]
            if (existing == null || score > existing) {
                candidates[word] = score
            }
        }

        // 1. Direct learned correction gets highest boost!
        val directCorrection = correctionsByTypo[normQuery]
        if (directCorrection != null) {
            val corrNorm = normalize(directCorrection.correctedWord)
            val boost = 50.0 + ln(1.0 + directCorrection.useCount.toDouble()) * 8.0
            addCandidate(directCorrection.correctedWord, corrNorm, 0L, editPenalty = 0.0, exactOrPrefixBonus = boost)
        }

        // 2. Confirmed personal words (prefix + fuzzy edit distance <= 2)
        for (lw in learnedMap.values) {
            val norm = normalize(lw.normalizedWord.ifBlank { lw.word })
            if (norm.isEmpty()) continue
            when {
                norm == normQuery -> {
                    addCandidate(lw.word, norm, 0L, editPenalty = 0.0, exactOrPrefixBonus = 18.0)
                }
                norm.startsWith(normQuery) -> {
                    val lenGap = (norm.length - qLen).coerceAtLeast(0)
                    addCandidate(lw.word, norm, 0L, editPenalty = lenGap * 0.25, exactOrPrefixBonus = 13.5)
                }
                qLen >= 2 && abs(norm.length - qLen) <= 2 -> {
                    val maxDist = if (qLen <= 3) 1 else 2
                    val dist = weightedDamerauLevenshtein(normQuery, norm, isArabic, maxCost = maxDist + 0.5)
                    if (dist <= maxDist + 0.45) {
                        addCandidate(lw.word, norm, 0L, editPenalty = dist * 7.5, exactOrPrefixBonus = 8.0)
                    }
                }
            }
        }

        // 3. Dictionary exact & prefix matches (fast bucket lookup by 1st char)
        val prefixBucket = byPrefix1[normQuery.first()].orEmpty()
        var prefixCount = 0
        for (entry in prefixBucket) {
            val norm = entry.normalized
            if (norm == normQuery) {
                addCandidate(entry.word, norm, entry.baseFreq, editPenalty = 0.0, exactOrPrefixBonus = 12.0)
            } else if (norm.startsWith(normQuery)) {
                val lenGap = (norm.length - qLen).coerceAtLeast(0)
                addCandidate(entry.word, norm, entry.baseFreq, editPenalty = lenGap * 0.35, exactOrPrefixBonus = 9.5)
                prefixCount++
                if (prefixCount >= 180) break
            }
        }

        // 4. Dictionary layout-aware fuzzy typo matches (edit distance 1–2)
        if (qLen >= 2) {
            val maxEdits = if (qLen <= 3) 1 else 2
            val minLen = (qLen - maxEdits).coerceAtLeast(2)
            val maxLen = qLen + maxEdits
            val allowFirstCharTypo = true

            // Keep top candidates per frequency bucket bounded so typing stays <15ms
            for (len in minLen..maxLen) {
                val bucket = byLength[len].orEmpty()
                val limit = min(bucket.size, 3200)
                for (i in 0 until limit) {
                    val entry = bucket[i]
                    val norm = entry.normalized
                    if (norm == normQuery) continue
                    // Fast bitmask overlap pre-filter: Hamming diff must permit <= maxEdits
                    val missing = java.lang.Long.bitCount(qMask and entry.charMask.inv())
                    if (missing > maxEdits) continue
                    if (!allowFirstCharTypo && norm[0] != normQuery[0]) continue

                    val cost = weightedDamerauLevenshtein(normQuery, norm, isArabic, maxCost = maxEdits + 0.1)
                    if (cost <= maxEdits + 0.05) {
                        val isExactPrefix = norm.startsWith(normQuery)
                        val bonus = if (isExactPrefix) 9.5 else if (normQuery !in (if (isArabic) arKnownNormalized else enKnownNormalized)) 14.5 else 6.0
                        addCandidate(
                            word = entry.word,
                            norm = norm,
                            baseFreq = entry.baseFreq,
                            editPenalty = cost * 8.2,
                            exactOrPrefixBonus = bonus
                        )
                    }
                }
            }
        }

        // Deduplicate by normalized key keeping highest scoring display form (unless exact raw matches)
        val bestByNorm = LinkedHashMap<String, Pair<String, Double>>()
        for ((word, score) in candidates.entries.sortedByDescending { it.value }) {
            val norm = normalize(word)
            val existing = bestByNorm[norm]
            if (existing == null) {
                bestByNorm[norm] = word to score
            } else if (word == rawQuery && existing.second <= score + 1.0) {
                bestByNorm[norm] = word to existing.second
            }
            if (bestByNorm.size >= 6) break
        }

        // If user typed a known exact word and there's no learned correction overriding it,
        // keep completion/correction slots balanced with personal words & neighbors.
        return bestByNorm.values.map { it.first }
    }

    private fun predictNextWords(prevWord: String?, isArabic: Boolean): List<String> {
        val result = ArrayList<String>(3)
        val seen = HashSet<String>()
        if (!prevWord.isNullOrBlank()) {
            val normPrev = normalize(prevWord)
            val bg = bigramsByPrev[normPrev].orEmpty()
            for (item in bg) {
                if (seen.add(normalize(item.nextWord))) {
                    result.add(item.nextWord)
                    if (result.size >= 3) return result
                }
            }
            // Context-aware static Arabic/English continuations if no bigram yet
            val staticNext = if (isArabic) {
                arabicStaticNextWords[normPrev].orEmpty()
            } else {
                englishStaticNextWords[normPrev].orEmpty()
            }
            for (w in staticNext) {
                if (seen.add(normalize(w))) {
                    result.add(w)
                    if (result.size >= 3) return result
                }
            }
        }
        // Fallback: user's top confirmed words then defaults
        val learnedTop = (if (isArabic) confirmedWordsAr else confirmedWordsEn).values
            .sortedByDescending { it.useCount }
            .take(3)
        for (lw in learnedTop) {
            if (seen.add(normalize(lw.word))) {
                result.add(lw.word)
                if (result.size >= 3) return result
            }
        }
        for (w in defaultStarters(isArabic)) {
            if (seen.add(normalize(w))) {
                result.add(w)
                if (result.size >= 3) return result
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

    private fun personalFrecencyScore(useCount: Int, lastUsedAtMs: Long, nowMs: Long): Double {
        if (useCount <= 0) return 0.0
        val ageHours = ((nowMs - lastUsedAtMs).coerceAtLeast(0L)) / 3_600_000.0
        val recencyDecay = 1.0 / (1.0 + ageHours / 168.0) // 7-day half-life
        return ln(1.0 + useCount.toDouble()) * recencyDecay * 14.0
    }

    private fun parseTsv(raw: String, isArabic: Boolean): List<DictEntry> {
        if (raw.isBlank()) return emptyList()
        val lines = raw.lineSequence()
        val out = ArrayList<DictEntry>(if (isArabic) 12_500 else 6_500)
        for (line in lines) {
            val tab = line.indexOf('\t')
            if (tab <= 0 || tab >= line.length - 1) continue
            val word = line.substring(0, tab).trim()
            val freq = line.substring(tab + 1).trim().toLongOrNull() ?: continue
            if (word.isEmpty()) continue
            val norm = normalize(word)
            if (norm.isEmpty()) continue
            out.add(DictEntry(word = word, normalized = norm, baseFreq = freq, charMask = charBitMask(norm)))
        }
        return out
    }

    private fun extractPreviousWord(textBeforeCursor: String): String? {
        var end = textBeforeCursor.length
        while (end > 0 && isBoundaryChar(textBeforeCursor[end - 1])) end--
        if (end == 0) return null
        var start = end
        while (start > 0 && !isBoundaryChar(textBeforeCursor[start - 1])) start--
        val word = textBeforeCursor.substring(start, end)
        return word.takeIf { it.isNotBlank() }
    }

    private fun extractWordBeforeCurrent(textBeforeCursor: String): String? {
        var end = textBeforeCursor.length
        while (end > 0 && !isBoundaryChar(textBeforeCursor[end - 1])) end--
        if (end == 0) return null
        return extractPreviousWord(textBeforeCursor.substring(0, end))
    }

    private fun defaultStarters(isArabic: Boolean): List<String> =
        if (isArabic) listOf("السلام", "شلونك", "مرحباً")
        else listOf("Hello", "Thanks", "Good")

    companion object {
        const val AR_DICT_ASSET = "dictionaries/ar_freq.tsv"
        const val EN_DICT_ASSET = "dictionaries/en_freq.tsv"
        const val LANG_AR = "ar"
        const val LANG_EN = "en"

        private val PUNCTUATION_BOUNDARIES = setOf(
            ' ', '\n', '\r', '\t', '،', '.', '؟', '!', ':', '؛', ',', '?', ';', '"', '\'',
            '(', ')', '[', ']', '{', '}', '«', '»', '-', '—', '…'
        )

        // Physical (row, col) coordinates matching KeyboardLayouts.arabicRows (11 aligned columns)
        private val arabicKeyCoords: Map<Char, Pair<Float, Float>> = mapOf(
            // Row 0
            'ض' to (0f to 0f), 'ص' to (0f to 1f), 'ث' to (0f to 2f), 'ق' to (0f to 3f),
            'ف' to (0f to 4f), 'غ' to (0f to 5f), 'ع' to (0f to 6f), 'ه' to (0f to 7f),
            'خ' to (0f to 8f), 'ح' to (0f to 9f), 'ج' to (0f to 10f), 'چ' to (0f to 10f),
            // Row 1
            'ش' to (1f to 0f), 'س' to (1f to 1f), 'ي' to (1f to 2f), 'ب' to (1f to 3f),
            'ل' to (1f to 4f), 'ا' to (1f to 5f), 'ت' to (1f to 6f), 'ن' to (1f to 7f),
            'م' to (1f to 8f), 'ك' to (1f to 9f), 'ط' to (1f to 10f),
            'پ' to (1f to 3f), 'گ' to (1f to 9f), 'ڤ' to (0f to 4f),
            // Row 2
            'ذ' to (2f to 0f), 'ء' to (2f to 1f), 'ؤ' to (2f to 2f), 'ر' to (2f to 3f),
            'ى' to (2f to 4f), 'ة' to (2f to 5f), 'و' to (2f to 6f), 'ز' to (2f to 7f),
            'ظ' to (2f to 8f), 'د' to (2f to 9f), 'ئ' to (1f to 2f)
        )

        // Common real-world Arabic mobile keyboard slip pairs (low substitution penalty)
        private val arabicSlipPairs: Set<Long> = buildSet {
            fun addPair(a: Char, b: Char) {
                add(pairKey(a, b))
                add(pairKey(b, a))
            }
            addPair('و', 'ر') // اويد -> اريد
            addPair('ذ', 'ن') // شلوذك -> شلونك
            addPair('و', 'م') // السلاو -> السلام
            addPair('ت', 'ن')
            addPair('ي', 'ب')
            addPair('ا', 'ل')
            addPair('د', 'ذ')
            addPair('ر', 'ز')
            addPair('ط', 'ظ')
            addPair('ك', 'ق')
            addPair('س', 'ش')
            addPair('ص', 'ض')
            addPair('ح', 'خ')
            addPair('ع', 'غ')
            addPair('ف', 'ق')
        }

        // Physical (row, col) coordinates matching English QWERTY
        private val englishKeyCoords: Map<Char, Pair<Float, Float>> = mapOf(
            'q' to (0f to 0f), 'w' to (0f to 1f), 'e' to (0f to 2f), 'r' to (0f to 3f), 't' to (0f to 4f),
            'y' to (0f to 5f), 'u' to (0f to 6f), 'i' to (0f to 7f), 'o' to (0f to 8f), 'p' to (0f to 9f),
            'a' to (1f to 0.5f), 's' to (1f to 1.5f), 'd' to (1f to 2.5f), 'f' to (1f to 3.5f), 'g' to (1f to 4.5f),
            'h' to (1f to 5.5f), 'j' to (1f to 6.5f), 'k' to (1f to 7.5f), 'l' to (1f to 8.5f),
            'z' to (2f to 1.2f), 'x' to (2f to 2.2f), 'c' to (2f to 3.2f), 'v' to (2f to 4.2f),
            'b' to (2f to 5.2f), 'n' to (2f to 6.2f), 'm' to (2f to 7.2f)
        )

        private val arabicStaticNextWords: Map<String, List<String>> = mapOf(
            "السلام" to listOf("عليكم", "عليك", "ورحمة"),
            "عليكم" to listOf("ورحمة", "السلام", "شلونكم"),
            "صباح" to listOf("الخير", "النور", "الورد"),
            "مساء" to listOf("الخير", "النور", "الورد"),
            "شلونك" to listOf("حبيبي", "اليوم", "شكو"),
            "شكو" to listOf("ماكو", "جديد", "اليوم"),
            "الله" to listOf("يسلمك", "يعافيك", "يبارك"),
            "يعطيك" to listOf("العافية", "الصحة", "ألف"),
            "الحمد" to listOf("لله", "الله", "دايما"),
            "ما" to listOf("اكو", "عندي", "أدري"),
            "اريد" to listOf("اروح", "اكول", "اشوف"),
            "هسه" to listOf("اني", "جاي", "رايح")
        )

        private val englishStaticNextWords: Map<String, List<String>> = mapOf(
            "good" to listOf("morning", "night", "job"),
            "thank" to listOf("you", "god", "so"),
            "how" to listOf("are", "is", "about"),
            "i" to listOf("am", "will", "want"),
            "see" to listOf("you", "later", "soon")
        )

        private fun pairKey(a: Char, b: Char): Long = (a.code.toLong() shl 16) or b.code.toLong()

        fun isBoundaryChar(ch: Char): Boolean = ch.isWhitespace() || ch in PUNCTUATION_BOUNDARIES

        fun extractCurrentToken(textBeforeCursor: String): String {
            var start = textBeforeCursor.length
            while (start > 0 && !isBoundaryChar(textBeforeCursor[start - 1])) {
                start--
            }
            return textBeforeCursor.substring(start)
        }

        fun normalize(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input.lowercase(Locale.ROOT)) {
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ة' -> sb.append('ه')
                    'ى' -> sb.append('ي')
                    '\u0640', in '\u064B'..'\u065F', '\u0670' -> Unit
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun charBitMask(s: String): Long {
            var mask = 0L
            for (ch in s) {
                val bit = (ch.code and 63)
                mask = mask or (1L shl bit)
            }
            return mask
        }

        fun substitutionCost(a: Char, b: Char, isArabic: Boolean): Double {
            if (a == b) return 0.0
            if (isArabic) {
                if (pairKey(a, b) in arabicSlipPairs) return 0.38
                val ca = arabicKeyCoords[a]
                val cb = arabicKeyCoords[b]
                if (ca != null && cb != null) {
                    val dist = hypot((ca.first - cb.first).toDouble(), (ca.second - cb.second).toDouble())
                    if (dist <= 1.45) return 0.45
                    if (dist <= 2.5) return 0.65
                }
                return 0.88
            } else {
                val ca = englishKeyCoords[a]
                val cb = englishKeyCoords[b]
                if (ca != null && cb != null) {
                    val dist = hypot((ca.first - cb.first).toDouble(), (ca.second - cb.second).toDouble())
                    if (dist <= 1.45) return 0.45
                    if (dist <= 2.5) return 0.65
                }
                return 0.90
            }
        }

        /**
         * Layout-aware weighted Damerau-Levenshtein distance with early cutoff.
         */
        fun weightedDamerauLevenshtein(
            a: String,
            b: String,
            isArabic: Boolean,
            maxCost: Double = 2.5
        ): Double {
            val n = a.length
            val m = b.length
            if (a == b) return 0.0
            if (abs(n - m) > 2) return maxCost + 1.0

            val dp = Array(n + 1) { DoubleArray(m + 1) }
            for (i in 1..n) {
                val dupPenalty = if (i >= 2 && a[i - 1] == a[i - 2]) 0.40 else 0.85
                dp[i][0] = dp[i - 1][0] + dupPenalty
            }
            for (j in 1..m) {
                val dupPenalty = if (j >= 2 && b[j - 1] == b[j - 2]) 0.40 else 0.85
                dp[0][j] = dp[0][j - 1] + dupPenalty
            }

            for (i in 1..n) {
                var rowMin = Double.MAX_VALUE
                for (j in 1..m) {
                    val delCost = if (i >= 2 && a[i - 1] == a[i - 2]) 0.40 else 0.85
                    val insCost = if (j >= 2 && b[j - 1] == b[j - 2]) 0.40 else 0.85
                    val subCost = substitutionCost(a[i - 1], b[j - 1], isArabic)

                    var best = minOf(
                        dp[i - 1][j] + delCost,
                        dp[i][j - 1] + insCost,
                        dp[i - 1][j - 1] + subCost
                    )
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        best = min(best, dp[i - 2][j - 2] + 0.55)
                    }
                    dp[i][j] = best
                    if (best < rowMin) rowMin = best
                }
                if (rowMin > maxCost) return maxCost + 1.0
            }
            return dp[n][m]
        }

        /** Simple unweighted edit distance used by PersonalLearningManager manual-edit guard. */
        fun plainEditDistance(a: String, b: String): Int {
            val n = a.length
            val m = b.length
            if (a == b) return 0
            if (abs(n - m) > 2) return abs(n - m)
            val dp = Array(n + 1) { IntArray(m + 1) }
            for (i in 0..n) dp[i][0] = i
            for (j in 0..m) dp[0][j] = j
            for (i in 1..n) {
                for (j in 1..m) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var best = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        best = min(best, dp[i - 2][j - 2] + 1)
                    }
                    dp[i][j] = best
                }
            }
            return dp[n][m]
        }
    }
}
