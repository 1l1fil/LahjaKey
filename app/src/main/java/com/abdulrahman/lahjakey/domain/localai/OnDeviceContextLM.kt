package com.abdulrahman.lahjakey.domain.localai

import com.abdulrahman.lahjakey.data.local.ContextNgramDao
import com.abdulrahman.lahjakey.data.local.ContextNgramEntity
import com.abdulrahman.lahjakey.data.local.TopicContextDao
import com.abdulrahman.lahjakey.data.local.TopicContextEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ln

@Serializable
data class CorpusEdge(
    val t: String,
    val c: Int,
    val p: Boolean = false
)

@Serializable
data class ContextCorpusFile(
    val version: String = "3.0",
    val entries: Map<String, List<CorpusEdge>> = emptyMap()
)

data class ContextPrediction(
    val token: String,
    val isPhrase: Boolean,
    val ngramScore: Double,
    val topicScore: Double
)

interface ContextLmStore {
    suspend fun getAllNgrams(): List<ContextNgramEntity>
    suspend fun findNgram(contextKey: String, nextToken: String): ContextNgramEntity?
    suspend fun upsertNgram(entity: ContextNgramEntity)

    suspend fun getAllTopics(): List<TopicContextEntity>
    suspend fun findTopic(topicWord: String, targetWord: String): TopicContextEntity?
    suspend fun upsertTopic(entity: TopicContextEntity)

    suspend fun clearAll()
}

class RoomContextLmStore(
    private val ngramDao: ContextNgramDao,
    private val topicDao: TopicContextDao
) : ContextLmStore {
    override suspend fun getAllNgrams(): List<ContextNgramEntity> = ngramDao.getAll()
    override suspend fun findNgram(contextKey: String, nextToken: String): ContextNgramEntity? =
        ngramDao.find(contextKey, nextToken)
    override suspend fun upsertNgram(entity: ContextNgramEntity) = ngramDao.upsert(entity)

    override suspend fun getAllTopics(): List<TopicContextEntity> = topicDao.getAll()
    override suspend fun findTopic(topicWord: String, targetWord: String): TopicContextEntity? =
        topicDao.find(topicWord, targetWord)
    override suspend fun upsertTopic(entity: TopicContextEntity) = topicDao.upsert(entity)

    override suspend fun clearAll() {
        ngramDao.deleteAll()
        topicDao.deleteAll()
    }
}

/**
 * 4-Level Interpolated Backoff On-Device Language Model:
 *   Level 4: User 4-gram (prev3 + prev2 + prev1 -> next / phrase)
 *   Level 3: User & corpus 3-gram (prev2 + prev1 -> next / phrase)
 *   Level 2: User & corpus 2-gram (prev1 -> next / phrase)
 *   Level 1: Sentence topic co-occurrence vector across the whole sentence (up to 250 chars)
 *
 * Includes lightweight Arabic pronoun/gender agreement scoring (انا/اني -> 1st person,
 * انتي -> feminine, هو -> masculine) and strictly never dumps unrelated spammed unigrams.
 */
class OnDeviceContextLM(
    private val store: ContextLmStore? = null
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var corpusAr: Map<String, List<CorpusEdge>> = emptyMap()

    @Volatile
    private var corpusEn: Map<String, List<CorpusEdge>> = emptyMap()

    // In-memory hot caches updated live as the user writes
    private val learnedNgrams = ConcurrentHashMap<String, ConcurrentHashMap<String, ContextNgramEntity>>()
    private val learnedTopics = ConcurrentHashMap<String, ConcurrentHashMap<String, TopicContextEntity>>()

    fun loadCorporaFromJson(arJson: String, enJson: String) {
        if (arJson.isNotBlank()) {
            runCatching {
                val file = json.decodeFromString<ContextCorpusFile>(arJson)
                val normalized = HashMap<String, List<CorpusEdge>>(file.entries.size)
                for ((ctx, edges) in file.entries) {
                    val key = normalizeContextKey(ctx)
                    val existing = normalized[key].orEmpty()
                    normalized[key] = (existing + edges)
                        .distinctBy { ArabicTextNormalizer.normalize(it.t) }
                        .sortedByDescending { it.c }
                }
                corpusAr = normalized
            }
        }
        if (enJson.isNotBlank()) {
            runCatching {
                val file = json.decodeFromString<ContextCorpusFile>(enJson)
                val normalized = HashMap<String, List<CorpusEdge>>(file.entries.size)
                for ((ctx, edges) in file.entries) {
                    val key = normalizeContextKey(ctx)
                    normalized[key] = edges.sortedByDescending { it.c }
                }
                corpusEn = normalized
            }
        }
    }

    suspend fun refreshFromStore() {
        val s = store ?: return
        val ngrams = s.getAllNgrams()
        learnedNgrams.clear()
        for (item in ngrams) {
            learnedNgrams.getOrPut(item.contextKey) { ConcurrentHashMap() }[item.nextToken] = item
        }
        val topics = s.getAllTopics()
        learnedTopics.clear()
        for (item in topics) {
            learnedTopics.getOrPut(item.topicWord) { ConcurrentHashMap() }[item.targetWord] = item
        }
    }

    /**
     * Predicts contextually fitting next words AND useful 2-word phrases from up to 250 chars of sentence context.
     * NEVER injects unrelated globally frequent unigrams like "الف".
     */
    fun predictNext(
        sentenceTokensBefore: List<String>,
        isArabic: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        limit: Int = 6
    ): List<ContextPrediction> {
        if (sentenceTokensBefore.isEmpty()) return emptyList()
        val corpus = if (isArabic) corpusAr else corpusEn
        val normTokens = sentenceTokensBefore.map { ArabicTextNormalizer.normalize(it) }.filter { it.isNotEmpty() }
        if (normTokens.isEmpty()) return emptyList()

        val w1 = normTokens.last()
        val w2 = if (normTokens.size >= 2) normTokens[normTokens.size - 2] else null
        val w3 = if (normTokens.size >= 3) normTokens[normTokens.size - 3] else null

        val key2 = w1
        val key3 = w2?.let { "$it $w1" }
        val key4 = if (w3 != null && w2 != null) "$w3 $w2 $w1" else null

        data class Acc(var token: String, var isPhrase: Boolean, var ngram: Double, var topic: Double)
        val candidates = HashMap<String, Acc>(32)

        fun add(tok: String, isPhrase: Boolean, ngramDelta: Double, topicDelta: Double) {
            val clean = tok.trim()
            if (clean.isEmpty()) return
            val norm = ArabicTextNormalizer.normalize(clean)
            if (norm == w1) return
            val acc = candidates.getOrPut(norm) { Acc(clean, isPhrase, 0.0, 0.0) }
            if (isPhrase && !acc.isPhrase) acc.isPhrase = true
            acc.ngram += ngramDelta
            acc.topic += topicDelta
        }

        // Level 4: User-learned 4-gram (highest precision)
        if (key4 != null) {
            learnedNgrams[key4]?.values?.forEach { e ->
                val recency = recencyDecay(e.lastUsedAt, nowMs)
                add(e.nextToken, e.isPhrase, (4.2 + ln(1.0 + e.count) * 2.2) * recency, 0.0)
            }
        }

        // Level 3: User-learned & corpus 3-gram
        if (key3 != null) {
            learnedNgrams[key3]?.values?.forEach { e ->
                val recency = recencyDecay(e.lastUsedAt, nowMs)
                add(e.nextToken, e.isPhrase, (3.2 + ln(1.0 + e.count) * 1.9) * recency, 0.0)
            }
            corpus[key3]?.forEach { edge ->
                val phraseBonus = if (edge.p) 0.45 else 0.0
                add(edge.t, edge.p, ln(1.0 + edge.c) * 0.62 + phraseBonus, 0.0)
            }
        }

        // Level 2: User-learned & corpus 2-gram
        learnedNgrams[key2]?.values?.forEach { e ->
            val recency = recencyDecay(e.lastUsedAt, nowMs)
            add(e.nextToken, e.isPhrase, (1.8 + ln(1.0 + e.count) * 1.5) * recency, 0.0)
        }
        corpus[key2]?.forEach { edge ->
            val phraseBonus = if (edge.p) 0.30 else 0.0
            add(edge.t, edge.p, ln(1.0 + edge.c) * 0.42 + phraseBonus, 0.0)
        }

        // Level 1: Whole-sentence Topic / Bag-of-Words co-occurrence scoring (last 8 content words)
        val contentWords = normTokens
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()
            .takeLast(8)
        for (topic in contentWords) {
            learnedTopics[topic]?.values?.forEach { tc ->
                if (tc.targetWord != w1) {
                    val recency = recencyDecay(tc.lastUsedAt, nowMs)
                    add(tc.targetWord, false, 0.0, ln(1.0 + tc.count) * 0.45 * recency)
                }
            }
            // Boost candidates supported by earlier words in the sentence via corpus collocations
            if (topic != w1) {
                corpus[topic]?.take(5)?.forEach { edge ->
                    val edgeNorm = ArabicTextNormalizer.normalize(edge.t)
                    if (edgeNorm in candidates) {
                        candidates[edgeNorm]!!.topic += ln(1.0 + edge.c) * 0.14
                    }
                }
            }
        }

        // Lightweight Arabic pronoun/gender agreement multiplier
        if (isArabic) {
            applyArabicAgreementBoosts(normTokens, candidates) { k, bonus ->
                candidates[k]?.let { it.ngram += bonus }
            }
        }

        return candidates.values
            .sortedByDescending { it.ngram + it.topic }
            .take(limit)
            .map { ContextPrediction(it.token, it.isPhrase, it.ngram, it.topic) }
    }

    /** Returns contextual score boost map (normalized candidate -> (ngramBoost, topicBoost)) for word completion/typo reranking. */
    fun scoreMapForContext(
        sentenceTokensBefore: List<String>,
        isArabic: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, Pair<Double, Double>> {
        val preds = predictNext(sentenceTokensBefore, isArabic, nowMs, limit = 24)
        val map = HashMap<String, Pair<Double, Double>>(preds.size * 2)
        for (p in preds) {
            val norm = ArabicTextNormalizer.normalize(p.token)
            map[norm] = p.ngramScore to p.topicScore
            // Also expose first word of a 2-word phrase for prefix/typo scoring
            val first = p.token.substringBefore(' ')
            if (first != p.token) {
                val fn = ArabicTextNormalizer.normalize(first)
                if (fn !in map) {
                    map[fn] = (p.ngramScore * 0.75) to (p.topicScore * 0.75)
                }
            }
        }
        return map
    }

    /**
     * Incrementally learns 2-grams, 3-grams, 4-grams, 2-word phrases, and sentence topic vectors
     * from a committed sentence segment (NEVER called on sensitive password/OTP fields).
     */
    suspend fun learnSentence(
        sentenceText: String,
        isSensitiveField: Boolean,
        learningEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (isSensitiveField || !learningEnabled) return
        val tokens = ArabicTextNormalizer.tokenizeSentence(sentenceText)
            .filter { it.length >= 2 && !it.startsWith("/") && it.none { c -> c.isDigit() } }
            .takeLast(12)
        if (tokens.size < 2) return

        val norms = tokens.map { ArabicTextNormalizer.normalize(it) }
        val lastIdx = tokens.lastIndex
        val lastWord = tokens[lastIdx]

        // 2-gram: prev1 -> last
        upsertNgram(norms[lastIdx - 1], lastWord, isPhrase = false, nowMs = nowMs)

        // 3-gram: prev2 prev1 -> last  AND  2-word phrase: prev2 -> "prev1 last"
        if (lastIdx >= 2) {
            val key3 = "${norms[lastIdx - 2]} ${norms[lastIdx - 1]}"
            upsertNgram(key3, lastWord, isPhrase = false, nowMs = nowMs)
            upsertNgram(norms[lastIdx - 2], "${tokens[lastIdx - 1]} $lastWord", isPhrase = true, nowMs = nowMs)
        }

        // 4-gram: prev3 prev2 prev1 -> last  AND  3-gram -> 2-word phrase
        if (lastIdx >= 3) {
            val key4 = "${norms[lastIdx - 3]} ${norms[lastIdx - 2]} ${norms[lastIdx - 1]}"
            upsertNgram(key4, lastWord, isPhrase = false, nowMs = nowMs)
            val key3Prev = "${norms[lastIdx - 3]} ${norms[lastIdx - 2]}"
            upsertNgram(key3Prev, "${tokens[lastIdx - 1]} $lastWord", isPhrase = true, nowMs = nowMs)
        }

        // Sentence topic co-occurrence: link earlier content words -> last content word
        val lastNorm = norms[lastIdx]
        if (lastNorm.length >= 3 && lastNorm !in STOP_WORDS) {
            val earlierTopics = norms.subList(0, lastIdx)
                .filter { it.length >= 3 && it !in STOP_WORDS && it != lastNorm }
                .distinct()
                .takeLast(5)
            for (topic in earlierTopics) {
                upsertTopic(topic, lastWord, nowMs)
            }
        }
    }

    suspend fun clearAll() {
        learnedNgrams.clear()
        learnedTopics.clear()
        store?.clearAll()
    }

    private suspend fun upsertNgram(contextKey: String, nextToken: String, isPhrase: Boolean, nowMs: Long) {
        val bucket = learnedNgrams.getOrPut(contextKey) { ConcurrentHashMap() }
        val prev = bucket[nextToken] ?: store?.findNgram(contextKey, nextToken)
        val updated = if (prev == null) {
            ContextNgramEntity(contextKey = contextKey, nextToken = nextToken, isPhrase = isPhrase, count = 1, lastUsedAt = nowMs)
        } else {
            prev.copy(count = prev.count + 1, lastUsedAt = nowMs, isPhrase = prev.isPhrase || isPhrase)
        }
        bucket[nextToken] = updated
        store?.upsertNgram(updated)
    }

    private suspend fun upsertTopic(topicWord: String, targetWord: String, nowMs: Long) {
        val bucket = learnedTopics.getOrPut(topicWord) { ConcurrentHashMap() }
        val prev = bucket[targetWord] ?: store?.findTopic(topicWord, targetWord)
        val updated = if (prev == null) {
            TopicContextEntity(topicWord = topicWord, targetWord = targetWord, count = 1, lastUsedAt = nowMs)
        } else {
            prev.copy(count = prev.count + 1, lastUsedAt = nowMs)
        }
        bucket[targetWord] = updated
        store?.upsertTopic(updated)
    }

    private fun applyArabicAgreementBoosts(
        normTokens: List<String>,
        candidates: Map<String, *>,
        addBonus: (String, Double) -> Unit
    ) {
        val lastPronoun = normTokens.takeLast(3).lastOrNull {
            it in FIRST_PERSON_PRONOUNS || it in FEM_SECOND_PRONOUNS || it in MASC_THIRD_PRONOUNS
        } ?: return

        when {
            lastPronoun in FIRST_PERSON_PRONOUNS -> {
                for (key in candidates.keys) {
                    val first = key.substringBefore(' ')
                    if (first.startsWith("ا") && first.length >= 3 && first !in setOf("انت", "انتي", "انتم")) {
                        addBonus(key, 0.55)
                    } else if (first in FIRST_PERSON_FOLLOWUPS) {
                        addBonus(key, 0.85)
                    }
                }
            }
            lastPronoun in FEM_SECOND_PRONOUNS -> {
                for (key in candidates.keys) {
                    val first = key.substringBefore(' ')
                    if (first.endsWith("ين") || first.endsWith("ج") || first.endsWith("ه")) {
                        addBonus(key, 0.65)
                    }
                }
            }
            lastPronoun in MASC_THIRD_PRONOUNS -> {
                for (key in candidates.keys) {
                    val first = key.substringBefore(' ')
                    if (first.startsWith("ي") && first.length >= 3) {
                        addBonus(key, 0.45)
                    }
                }
            }
        }
    }

    private fun normalizeContextKey(raw: String): String =
        raw.trim().split(Regex("""\s+"""))
            .joinToString(" ") { ArabicTextNormalizer.normalize(it) }

    private fun recencyDecay(lastUsedAtMs: Long, nowMs: Long): Double {
        val ageHours = ((nowMs - lastUsedAtMs).coerceAtLeast(0L)) / 3_600_000.0
        return 1.0 / (1.0 + ageHours / 336.0) // gentle 14-day decay
    }

    companion object {
        private val FIRST_PERSON_PRONOUNS = setOf("انا", "اني")
        private val FEM_SECOND_PRONOUNS = setOf("انتي")
        private val MASC_THIRD_PRONOUNS = setOf("هو")
        private val FIRST_PERSON_FOLLOWUPS = setOf("اريد", "احب", "جاي", "رايح", "اقول", "اكول", "عندي", "هسه", "ما", "بخير", "موجود", "تعبان")
        private val STOP_WORDS = setOf(
            "في", "من", "على", "الي", "الى", "عن", "مع", "بس", "او", "لو", "ما", "مو", "لا", "ان", "يا",
            "the", "and", "for", "with", "that", "this", "from", "are", "was", "have"
        )
    }
}
