package com.abdulrahman.lahjakey.domain.offline

import android.content.Context
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.offline.model.CustomLexiconRule
import com.abdulrahman.lahjakey.domain.offline.model.LexiconEntry
import com.abdulrahman.lahjakey.domain.offline.model.LexiconFile
import kotlinx.serialization.json.Json

data class LocalConversionOutput(
    val text: String,
    val replacementsCount: Int,
    val matchedPhrase: Boolean
)

/**
 * Full hybrid local Arabic dialect conversion engine supporting:
 * 1) Verbatim token preservation (URLs, emails, @mentions, #hashtags, phone numbers, numbers, emojis)
 * 2) Highest-priority user custom dictionary overrides (filtered for adult flag when toggle is OFF)
 * 3) Longest-match multi-word phrase & idiom replacement (2-5 words across all 15 dialects)
 * 4) Cross-dialect canonical lexical replacement with Arabic normalization & clitic prefix peeling
 * 5) Optional unfiltered slang/adult/anatomical mapping across all 15 dialects
 */
class LocalDialectEngine(
    private val coreEntries: List<LexiconEntry>,
    private val phraseEntries: List<LexiconEntry>,
    private val slangAdultEntries: List<LexiconEntry>
) {

    private data class PhraseRule(
        val normalizedWords: List<String>,
        val entry: LexiconEntry,
        val isAdultOrSlang: Boolean
    )

    private data class WordCandidate(
        val entry: LexiconEntry,
        val isAdultOrSlang: Boolean
    )

    private val phraseRules: List<PhraseRule>
    private val wordIndex: Map<String, List<WordCandidate>>
    private val coreWordList: Set<String>

    init {
        val allPhraseSources = phraseEntries.map { it to false } + slangAdultEntries.map { it to true }
        val builtPhrases = mutableListOf<PhraseRule>()
        val builtWords = HashMap<String, MutableList<WordCandidate>>()
        val freqWords = LinkedHashSet<String>()

        for ((entry, isAdult) in allPhraseSources) {
            for (variants in entry.forms.values) {
                for (variant in variants) {
                    val norm = normalizeArabic(variant)
                    val parts = norm.split(' ').filter { it.isNotEmpty() }
                    if (parts.size >= 2) {
                        builtPhrases.add(PhraseRule(parts, entry, isAdult))
                    } else if (parts.size == 1) {
                        builtWords.getOrPut(parts[0]) { mutableListOf() }
                            .add(WordCandidate(entry, isAdult))
                    }
                }
            }
        }

        for (entry in coreEntries) {
            for (variants in entry.forms.values) {
                for (variant in variants) {
                    val norm = normalizeArabic(variant)
                    val parts = norm.split(' ').filter { it.isNotEmpty() }
                    if (parts.size >= 2) {
                        builtPhrases.add(PhraseRule(parts, entry, isAdultOrSlang = false))
                    } else if (parts.size == 1) {
                        val w = parts[0]
                        builtWords.getOrPut(w) { mutableListOf() }
                            .add(WordCandidate(entry, isAdultOrSlang = false))
                        freqWords.add(variant.trim())
                    }
                }
            }
        }

        phraseRules = builtPhrases
            .distinctBy { it.normalizedWords to it.entry.id }
            .sortedByDescending { it.normalizedWords.size }
        wordIndex = builtWords
        coreWordList = freqWords
    }

    val vocabularyForSuggestions: Set<String>
        get() = coreWordList

    val totalEntriesCount: Int
        get() = coreEntries.size + phraseEntries.size + slangAdultEntries.size

    fun convert(
        sourceText: String,
        targetDialect: ArabicDialect,
        unfilteredSlangMode: Boolean = true,
        customRules: List<CustomLexiconRule> = emptyList()
    ): LocalConversionOutput {
        if (sourceText.isBlank()) {
            return LocalConversionOutput(text = sourceText, replacementsCount = 0, matchedPhrase = false)
        }

        // Step 1: Mask URLs, emails, @mentions, #hashtags, numbers/phones, and emojis verbatim
        val tokenMap = LinkedHashMap<String, String>()
        var masked = maskProtectedTokens(sourceText, tokenMap)
        var replacements = 0
        var matchedPhrase = false

        // Step 2: Check full-sentence exact match in phrase/slang assets first (fastest path)
        val trimmedNorm = normalizeArabic(stripOuterPunctuation(masked))
        val trailingPunct = extractTrailingPunctuation(masked.trim())

        // Step 3: Apply user custom lexicon overrides (highest priority)
        val activeCustom = customRules
            .filter { rule ->
                rule.sourceText.isNotBlank() &&
                    rule.replacement.isNotBlank() &&
                    (rule.targetDialect == targetDialect.id || rule.targetDialect == "*") &&
                    (unfilteredSlangMode || !rule.isAdultOrSlang)
            }
            .sortedWith(compareByDescending<CustomLexiconRule> { it.priority }.thenByDescending { it.sourceText.length })

        val customProtected = LinkedHashMap<String, String>()
        for (rule in activeCustom) {
            val normSrc = normalizeArabic(rule.sourceText)
            if (normSrc.isEmpty()) continue
            val regex = buildFlexibleArabicRegex(rule.sourceText)
            val replaced = regex.replace(masked) {
                replacements++
                matchedPhrase = matchedPhrase || normSrc.contains(' ')
                val placeholder = alphaPlaceholder("LJCUST", customProtected.size)
                customProtected[placeholder] = rule.replacement
                placeholder
            }
            masked = replaced
        }

        // Check exact full sentence phrase match if no custom rule already altered everything
        if (trimmedNorm.isNotEmpty() && replacements == 0) {
            val exactPhrase = phraseRules.firstOrNull { rule ->
                (unfilteredSlangMode || !rule.isAdultOrSlang) &&
                    rule.normalizedWords.joinToString(" ") == trimmedNorm
            }
            if (exactPhrase != null) {
                val targetForm = exactPhrase.entry.forms[targetDialect.id]?.firstOrNull()
                if (!targetForm.isNullOrBlank()) {
                    var out = if (trailingPunct.isNotEmpty() && !targetForm.endsWith(trailingPunct)) {
                        targetForm + trailingPunct
                    } else {
                        targetForm
                    }
                    out = restoreMap(out, customProtected)
                    out = restoreMap(out, tokenMap)
                    return LocalConversionOutput(text = out, replacementsCount = 1, matchedPhrase = true)
                }
            }
        }

        // Step 4: Tokenize preserving whitespace and punctuation delimiters
        val tokens = tokenizeKeepingDelimiters(masked)
        val resultTokens = MutableList(tokens.size) { tokens[it] }
        val wordIndices = mutableListOf<Int>()
        val wordNorms = mutableListOf<String>()

        for (i in tokens.indices) {
            val tok = tokens[i]
            if (isWordToken(tok) && !tok.startsWith("LJTOK") && !tok.startsWith("LJCUST")) {
                wordIndices.add(i)
                wordNorms.add(normalizeArabic(tok))
            }
        }

        // Multi-word longest-match phrase pass (2..5 words)
        var wPos = 0
        val consumedWordPositions = BooleanArray(wordIndices.size)
        while (wPos < wordIndices.size) {
            val match = findBestPhraseAt(wordNorms, wPos, unfilteredSlangMode)
            if (match != null) {
                val replacement = match.entry.forms[targetDialect.id]?.firstOrNull()
                if (!replacement.isNullOrBlank()) {
                    val startTokIdx = wordIndices[wPos]
                    val endTokIdx = wordIndices[wPos + match.normalizedWords.size - 1]
                    resultTokens[startTokIdx] = replacement
                    for (t in (startTokIdx + 1)..endTokIdx) {
                        resultTokens[t] = ""
                    }
                    for (c in wPos until wPos + match.normalizedWords.size) {
                        consumedWordPositions[c] = true
                    }
                    replacements++
                    matchedPhrase = true
                    wPos += match.normalizedWords.size
                    continue
                }
            }
            wPos++
        }

        // Single-word lexical & clitic-prefix pass
        for (i in wordIndices.indices) {
            if (consumedWordPositions[i]) continue
            val tokIdx = wordIndices[i]
            val originalWord = resultTokens[tokIdx]
            val norm = wordNorms[i]
            if (norm.isEmpty()) continue

            val transformed = convertSingleWord(norm, originalWord, targetDialect, unfilteredSlangMode)
            if (transformed != null && transformed != originalWord) {
                resultTokens[tokIdx] = transformed
                replacements++
            }
        }

        // Reassemble & restore custom placeholders and protected verbatim tokens
        var assembled = resultTokens.joinToString("")
        assembled = restoreMap(assembled, customProtected)
        assembled = restoreMap(assembled, tokenMap)
        return LocalConversionOutput(
            text = assembled.replace(Regex(" {2,}"), " ").trim(),
            replacementsCount = replacements,
            matchedPhrase = matchedPhrase
        )
    }

    private fun findBestPhraseAt(
        wordNorms: List<String>,
        startIndex: Int,
        unfilteredSlangMode: Boolean
    ): PhraseRule? {
        val remaining = wordNorms.size - startIndex
        if (remaining < 2) return null
        for (rule in phraseRules) {
            if (!unfilteredSlangMode && rule.isAdultOrSlang) continue
            val len = rule.normalizedWords.size
            if (len > remaining) continue
            var matches = true
            for (offset in 0 until len) {
                if (wordNorms[startIndex + offset] != rule.normalizedWords[offset]) {
                    matches = false
                    break
                }
            }
            if (matches) return rule
        }
        return null
    }

    private fun convertSingleWord(
        norm: String,
        originalWord: String,
        targetDialect: ArabicDialect,
        unfilteredSlangMode: Boolean
    ): String? {
        // 1. Direct normalized lookup
        lookupWordEntry(norm, unfilteredSlangMode)?.let { entry ->
            val targetForm = entry.forms[targetDialect.id]?.firstOrNull()
            if (!targetForm.isNullOrBlank()) {
                return if (alreadyBelongsToTarget(norm, entry, targetDialect)) originalWord else targetForm
            }
        }

        // 2. Peel common Arabic clitic prefixes (وال، فال، بال، لل، ال، و، ف، ب، ل)
        for (prefix in cliticPrefixes) {
            if (norm.startsWith(prefix) && norm.length - prefix.length >= 2) {
                val stem = norm.substring(prefix.length)
                lookupWordEntry(stem, unfilteredSlangMode)?.let { entry ->
                    val targetStem = entry.forms[targetDialect.id]?.firstOrNull()
                    if (!targetStem.isNullOrBlank()) {
                        if (alreadyBelongsToTarget(stem, entry, targetDialect)) return originalWord
                        // Avoid doubling ال if target form already starts with ال
                        val outPrefix = if (prefix.endsWith("ال") && targetStem.startsWith("ال")) {
                            prefix.removeSuffix("ال")
                        } else {
                            prefix
                        }
                        return outPrefix + targetStem
                    }
                }
            }
        }

        return null
    }

    private fun lookupWordEntry(norm: String, unfilteredSlangMode: Boolean): LexiconEntry? {
        val candidates = wordIndex[norm] ?: return null
        // Prefer slang_adult when unfilteredSlangMode is enabled and a matching adult concept exists
        val eligible = candidates.filter { unfilteredSlangMode || !it.isAdultOrSlang }
        if (eligible.isEmpty()) return null
        return eligible.firstOrNull { it.isAdultOrSlang }?.entry ?: eligible.first().entry
    }

    private fun alreadyBelongsToTarget(
        norm: String,
        entry: LexiconEntry,
        targetDialect: ArabicDialect
    ): Boolean {
        val targetNorms = entry.forms[targetDialect.id].orEmpty().map { normalizeArabic(it) }
        return norm in targetNorms
    }

    private fun alphaPlaceholder(prefix: String, index: Int): String {
        val letters = StringBuilder()
        var n = index
        do {
            letters.append(('A' + (n % 26)))
            n /= 26
        } while (n > 0)
        return "${prefix}${letters}END"
    }

    private fun maskProtectedTokens(input: String, map: MutableMap<String, String>): String {
        var text = input
        val patterns = listOf(urlRegex, emailRegex, mentionRegex, hashtagRegex, phoneOrNumberRegex, emojiRegex)
        for (regex in patterns) {
            text = regex.replace(text) { m ->
                val value = m.value
                if (value.startsWith("LJTOK")) value else {
                    val key = alphaPlaceholder("LJTOK", map.size)
                    map[key] = value
                    key
                }
            }
        }
        return text
    }

    private fun restoreMap(input: String, map: Map<String, String>): String {
        var out = input
        for ((key, value) in map.entries.reversed()) {
            out = out.replace(key, value)
        }
        return out
    }

    private fun buildFlexibleArabicRegex(raw: String): Regex {
        val escaped = Regex.escape(raw.trim())
        return Regex(escaped, RegexOption.IGNORE_CASE)
    }

    private fun tokenizeKeepingDelimiters(text: String): List<String> {
        val out = mutableListOf<String>()
        val buf = StringBuilder()
        var currentIsWord: Boolean? = null

        for (ch in text) {
            val isWord = ch.isLetterOrDigit() || ch == '_' || ch in '\u0600'..'\u06FF' || ch == '\u0640'
            if (currentIsWord == null || currentIsWord == isWord) {
                buf.append(ch)
                currentIsWord = isWord
            } else {
                out.add(buf.toString())
                buf.setLength(0)
                buf.append(ch)
                currentIsWord = isWord
            }
        }
        if (buf.isNotEmpty()) out.add(buf.toString())
        return out
    }

    private fun isWordToken(token: String): Boolean =
        token.isNotEmpty() && token.any { it.isLetterOrDigit() || it in '\u0600'..'\u06FF' }

    private fun stripOuterPunctuation(text: String): String =
        text.trim().trim('؟', '?', '!', '.', ',', '،', '؛', ':', '"', '\'', '«', '»')

    private fun extractTrailingPunctuation(text: String): String {
        val last = text.lastOrNull() ?: return ""
        return if (last in listOf('؟', '?', '!', '.', '،', '؛')) last.toString() else ""
    }

    companion object {
        private val cliticPrefixes = listOf("وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل")
        private val diacriticsRegex = Regex("""[\u0610-\u061A\u064B-\u065F\u0670\u0640]""")
        private val punctStripRegex = Regex("""[؟?!.,،؛:"'«»()\[\]]+""")
        private val multiSpaceRegex = Regex("""\s+""")

        private val urlRegex = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
        private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
        private val mentionRegex = Regex("""@[A-Za-z0-9_\u0600-\u06FF]+""")
        private val hashtagRegex = Regex("""#[A-Za-z0-9_\u0600-\u06FF]+""")
        private val phoneOrNumberRegex = Regex("""\+?\d[\d\s\-()]{2,}\d|\d+""")
        private val emojiRegex = Regex("""(?:[\uD83C-\uDBFF][\uDC00-\uDFFF]|\u200D|\uFE0F|[\u2600-\u27BF])+""")

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun normalizeArabic(raw: String): String {
            var s = raw.trim()
            s = diacriticsRegex.replace(s, "")
            s = punctStripRegex.replace(s, " ")
            s = s.replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ٱ', 'ا')
                .replace('ى', 'ي')
            s = multiSpaceRegex.replace(s, " ").trim()
            return s.lowercase()
        }

        fun fromJsonStrings(
            coreJson: String,
            phrasesJson: String,
            slangAdultJson: String
        ): LocalDialectEngine {
            val core = runCatching { json.decodeFromString(LexiconFile.serializer(), coreJson).entries }.getOrDefault(emptyList())
            val phrases = runCatching { json.decodeFromString(LexiconFile.serializer(), phrasesJson).entries }.getOrDefault(emptyList())
            val slang = runCatching { json.decodeFromString(LexiconFile.serializer(), slangAdultJson).entries }.getOrDefault(emptyList())
            return LocalDialectEngine(core, phrases, slang)
        }

        fun loadFromAssets(context: Context): LocalDialectEngine {
            fun readAsset(path: String): String = runCatching {
                context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
            return fromJsonStrings(
                coreJson = readAsset("dialect_lexicon/core_concepts.json"),
                phrasesJson = readAsset("dialect_lexicon/phrases.json"),
                slangAdultJson = readAsset("dialect_lexicon/slang_adult.json")
            )
        }
    }
}
