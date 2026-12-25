package com.abdulrahman.lahjakey.domain.localai

import com.abdulrahman.lahjakey.data.local.LearnedEmojiAssociationDao
import com.abdulrahman.lahjakey.data.local.LearnedEmojiAssociationEntity
import com.abdulrahman.lahjakey.ime.emoji.EmojiDataset
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ln

@Serializable
data class EmojiConcept(
    val id: String,
    val emojis: List<String>,
    val keywords: List<String> = emptyList(),
    val phrases: List<String> = emptyList()
)

@Serializable
data class EmojiConceptsFile(
    val version: String = "3.0",
    val concepts: List<EmojiConcept> = emptyList()
)

interface EmojiAssociationStore {
    suspend fun getAll(): List<LearnedEmojiAssociationEntity>
    suspend fun find(triggerNorm: String, emoji: String): LearnedEmojiAssociationEntity?
    suspend fun upsert(entity: LearnedEmojiAssociationEntity)
    suspend fun clearAll()
}

class RoomEmojiAssociationStore(
    private val dao: LearnedEmojiAssociationDao
) : EmojiAssociationStore {
    override suspend fun getAll(): List<LearnedEmojiAssociationEntity> = dao.getAll()
    override suspend fun find(triggerNorm: String, emoji: String): LearnedEmojiAssociationEntity? =
        dao.find(triggerNorm, emoji)
    override suspend fun upsert(entity: LearnedEmojiAssociationEntity) = dao.upsert(entity)
    override suspend fun clearAll() = dao.deleteAll()
}

/**
 * Universal 100% Offline 5-Layer Semantic Emoji Recommendation Engine:
 *   Layer 1: Automatic inverted index over ALL 1,906+ emojis in emojis_full.json + 134+ concept clusters
 *   Layer 2: Elongation, noise & Arabic colloquial normalizer ("جوعاااان" -> "جوعان", "مبرووووك" -> "مبروك")
 *   Layer 3: Arabic/Iraqi morphological stemmer + phonetic consonant skeleton matcher ("امواح"/"امح"/"امواهه" -> "مح")
 *   Layer 4: Full-sentence emotional vibe & multi-word phrase scorer (last 3–5 words)
 *   Layer 5: On-device personal word/phrase -> emoji learner (Room-backed)
 */
class SemanticEmojiEngine(
    private val store: EmojiAssociationStore? = null
) {
    private val json = Json { ignoreUnknownKeys = true }

    private data class WeightedEmoji(val emoji: String, val score: Double)

    @Volatile
    private var exactKeywordIndex: Map<String, List<WeightedEmoji>> = emptyMap()

    @Volatile
    private var skeletonIndex: Map<String, List<WeightedEmoji>> = emptyMap()

    @Volatile
    private var phraseIndex: List<Pair<String, List<String>>> = emptyList()

    @Volatile
    private var allConceptKeywords: List<Pair<String, List<WeightedEmoji>>> = emptyList()

    private val learnedAssociations = ConcurrentHashMap<String, ConcurrentHashMap<String, LearnedEmojiAssociationEntity>>()

    fun load(dataset: EmojiDataset, conceptsJson: String) {
        val kwMap = HashMap<String, ArrayList<WeightedEmoji>>(2048)
        val skelMap = HashMap<String, ArrayList<WeightedEmoji>>(1024)
        val phrases = ArrayList<Pair<String, List<String>>>()
        val conceptKws = ArrayList<Pair<String, List<WeightedEmoji>>>()

        fun addKw(rawKw: String, emoji: String, weight: Double, includeSkeleton: Boolean) {
            val clean = ArabicTextNormalizer.collapseElongation(ArabicTextNormalizer.normalize(rawKw.trim()))
            if (clean.length < 2) return
            kwMap.getOrPut(clean) { ArrayList(2) }.add(WeightedEmoji(emoji, weight))
            if (includeSkeleton && clean.length >= 2) {
                val skel = ArabicTextNormalizer.phoneticSkeleton(clean)
                if (skel.length >= 2) {
                    skelMap.getOrPut(skel) { ArrayList(2) }.add(WeightedEmoji(emoji, weight * 0.72))
                }
            }
        }

        // Layer 1A: Rich curated universal concept clusters (134+ spanning ALL 9 categories)
        if (conceptsJson.isNotBlank()) {
            runCatching {
                val file = json.decodeFromString<EmojiConceptsFile>(conceptsJson)
                for (concept in file.concepts) {
                    val primaryEmojis = concept.emojis.mapIndexed { idx, e ->
                        WeightedEmoji(e, (10.0 - idx * 0.9).coerceAtLeast(3.0))
                    }
                    for (kw in concept.keywords) {
                        val normKw = ArabicTextNormalizer.collapseElongation(ArabicTextNormalizer.normalize(kw))
                        if (normKw.length >= 2) {
                            conceptKws.add(normKw to primaryEmojis)
                        }
                        for (we in primaryEmojis) {
                            addKw(kw, we.emoji, we.score, includeSkeleton = true)
                        }
                    }
                    for (phrase in concept.phrases) {
                        val normPhrase = phrase.trim().split(Regex("""\s+"""))
                            .joinToString(" ") { ArabicTextNormalizer.collapseElongation(ArabicTextNormalizer.normalize(it)) }
                        if (normPhrase.contains(' ')) {
                            phrases.add(normPhrase to concept.emojis)
                        }
                    }
                }
            }
        }

        // Layer 1B: Automatic inverted index over ALL 1,906+ emojis from emojis_full.json
        for (cat in dataset.categories) {
            for (item in cat.items) {
                item.keywordsAr.split(' ').forEach { kw ->
                    if (kw.length >= 2) addKw(kw, item.emoji, weight = 4.5, includeSkeleton = true)
                }
                item.name.split(Regex("""[\s:,\-()]+""")).forEach { tok ->
                    if (tok.length >= 3) addKw(tok, item.emoji, weight = 3.2, includeSkeleton = false)
                }
            }
        }

        exactKeywordIndex = kwMap.mapValues { (_, list) ->
            list.groupBy { it.emoji }.map { (e, g) -> WeightedEmoji(e, g.maxOf { it.score }) }
                .sortedByDescending { it.score }.take(6)
        }
        skeletonIndex = skelMap.mapValues { (_, list) ->
            list.groupBy { it.emoji }.map { (e, g) -> WeightedEmoji(e, g.maxOf { it.score }) }
                .sortedByDescending { it.score }.take(5)
        }
        phraseIndex = phrases
        allConceptKeywords = conceptKws
    }

    suspend fun refreshFromStore() {
        val s = store ?: return
        val rows = s.getAll()
        learnedAssociations.clear()
        for (r in rows) {
            learnedAssociations.getOrPut(r.triggerNorm) { ConcurrentHashMap() }[r.emoji] = r
        }
    }

    /** Recommends top matching emojis for the current sentence/word (empty if no confident match). */
    fun recommend(textBeforeCursor: String, limit: Int = 3): List<String> {
        val slice = ArabicTextNormalizer.currentSentenceSlice(textBeforeCursor, maxChars = 120)
        val tokens = ArabicTextNormalizer.tokenizeSentence(slice).takeLast(5)
        if (tokens.isEmpty()) return emptyList()

        val scores = HashMap<String, Double>(16)
        fun bump(emoji: String, delta: Double) {
            if (emoji.isNotEmpty() && delta > 0.0) {
                scores[emoji] = (scores[emoji] ?: 0.0) + delta
            }
        }

        val normTokens = tokens.map { ArabicTextNormalizer.collapseElongation(ArabicTextNormalizer.normalize(it)) }
        val sentenceNorm = normTokens.joinToString(" ")

        // Layer 5: Personal learned word/phrase -> emoji associations (highest user preference)
        for (t in normTokens.takeLast(3)) {
            learnedAssociations[t]?.values?.forEach { assoc ->
                bump(assoc.emoji, 14.0 + ln(1.0 + assoc.count) * 4.0)
            }
        }
        if (normTokens.size >= 2) {
            val lastTwo = "${normTokens[normTokens.size - 2]} ${normTokens.last()}"
            learnedAssociations[lastTwo]?.values?.forEach { assoc ->
                bump(assoc.emoji, 18.0 + ln(1.0 + assoc.count) * 5.0)
            }
        }

        // Layer 4: Multi-word sentence vibe / phrase match
        for ((phrase, emojis) in phraseIndex) {
            if (sentenceNorm.contains(phrase)) {
                emojis.forEachIndexed { idx, e ->
                    bump(e, (13.0 - idx * 1.4).coerceAtLeast(4.0))
                }
            }
        }

        // Layer 2 & 3: Token + Arabic/Iraqi stemmer + Phonetic consonant skeleton + edit-distance-1 fallback
        for ((tokIdx, rawTok) in tokens.withIndex()) {
            val recencyWeight = if (tokIdx == tokens.lastIndex) 1.35 else 0.78
            val norm = normTokens[tokIdx]
            if (norm.length < 2) continue

            // Direct normalized / elongated hit
            val direct = exactKeywordIndex[norm]
            if (direct != null) {
                direct.forEach { bump(it.emoji, it.score * recencyWeight) }
                continue
            }

            // Morphological stems (handles احضنك, حضنتك, دااكل, زعلانة, مشتاقلك, ...)
            var stemMatched = false
            val stems = ArabicTextNormalizer.extractStems(rawTok)
            for (stem in stems) {
                val hit = exactKeywordIndex[stem]
                if (hit != null) {
                    hit.forEach { bump(it.emoji, it.score * 0.90 * recencyWeight) }
                    stemMatched = true
                }
            }
            if (stemMatched) continue

            // Phonetic consonant skeleton (handles امواح / امح / امواهه / مواح / اموه -> "مح")
            val skel = ArabicTextNormalizer.phoneticSkeleton(rawTok)
            if (skel.length >= 2) {
                val skelHit = skeletonIndex[skel]
                if (skelHit != null) {
                    skelHit.forEach { bump(it.emoji, it.score * 0.95 * recencyWeight) }
                    continue
                }
            }

            // Edit-distance-1 fuzzy fallback over concept keywords (for length >= 4)
            if (norm.length >= 4) {
                for ((kw, list) in allConceptKeywords) {
                    if (kotlin.math.abs(kw.length - norm.length) <= 1 &&
                        SymSpellCorrector.damerauLevenshtein(norm, kw) == 1
                    ) {
                        list.take(2).forEach { bump(it.emoji, it.score * 0.65 * recencyWeight) }
                        break
                    }
                }
            }
        }

        // Minimum confidence threshold so random neutral words don't spam emojis
        return scores.entries
            .filter { it.value >= 5.0 }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    /** Layer 5: Learns (last word / 2-word phrase -> emoji) whenever user inserts an emoji. */
    suspend fun learnAssociation(
        textBeforeCursor: String,
        emoji: String,
        isSensitiveField: Boolean,
        learningEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (isSensitiveField || !learningEnabled || emoji.isBlank()) return
        val tokens = ArabicTextNormalizer.tokenizeSentence(
            ArabicTextNormalizer.currentSentenceSlice(textBeforeCursor, 80)
        )
        val last = tokens.lastOrNull()?.takeIf { it.length >= 2 && it.none { c -> c.isDigit() } } ?: return
        val normLast = ArabicTextNormalizer.collapseElongation(ArabicTextNormalizer.normalize(last))
        if (normLast.length < 2) return
        upsertAssoc(normLast, emoji, nowMs)

        if (tokens.size >= 2) {
            val prev = ArabicTextNormalizer.collapseElongation(ArabicTextNormalizer.normalize(tokens[tokens.size - 2]))
            if (prev.length >= 2) {
                upsertAssoc("$prev $normLast", emoji, nowMs)
            }
        }
    }

    suspend fun clearAll() {
        learnedAssociations.clear()
        store?.clearAll()
    }

    private suspend fun upsertAssoc(triggerNorm: String, emoji: String, nowMs: Long) {
        val bucket = learnedAssociations.getOrPut(triggerNorm) { ConcurrentHashMap() }
        val prev = bucket[emoji] ?: store?.find(triggerNorm, emoji)
        val updated = if (prev == null) {
            LearnedEmojiAssociationEntity(triggerNorm = triggerNorm, emoji = emoji, count = 1, lastUsedAt = nowMs)
        } else {
            prev.copy(count = prev.count + 1, lastUsedAt = nowMs)
        }
        bucket[emoji] = updated
        store?.upsert(updated)
    }
}
