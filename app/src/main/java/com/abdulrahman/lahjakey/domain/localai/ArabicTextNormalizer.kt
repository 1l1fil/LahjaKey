package com.abdulrahman.lahjakey.domain.localai

import java.util.Locale

/**
 * Shared Arabic & Iraqi colloquial text normalizer, elongation collapser,
 * morphological stemmer, and phonetic consonant-skeleton encoder.
 */
object ArabicTextNormalizer {

    private val AR_PREFIXES = listOf("وال", "فال", "بال", "كال", "لال", "لل", "ال", "و", "ف", "ب", "ل", "د", "دا", "ح", "راح", "م", "ي", "ت", "ن", "ا")
    private val AR_SUFFIXES = listOf("كم", "هم", "ها", "نا", "ين", "ون", "ات", "تك", "ني", "ك", "ج", "ه", "ي")

    private val BOUNDARY_CHARS = setOf(
        ' ', '\n', '\r', '\t', '،', '.', '؟', '!', ':', '؛', ',', '?', ';', '"', '\'',
        '(', ')', '[', ']', '{', '}', '«', '»', '-', '—', '…', '/', '\\'
    )

    fun isBoundaryChar(ch: Char): Boolean = ch.isWhitespace() || ch in BOUNDARY_CHARS

    fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase(Locale.ROOT)) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'گ', 'ک' -> sb.append('ك')
                'چ' -> sb.append('ج')
                'پ' -> sb.append('ب')
                'ڤ' -> sb.append('ف')
                '\u0640', in '\u064B'..'\u065F', '\u0670' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** Collapses 3+ repeated characters down to 1 (e.g. "جوعااان" -> "جوعان", "مبرووووك" -> "مبروك"). */
    fun collapseElongation(input: String): String {
        if (input.length <= 2) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            var runEnd = i + 1
            while (runEnd < input.length && input[runEnd] == ch) runEnd++
            val runLen = runEnd - i
            if (runLen >= 3) {
                sb.append(ch)
            } else {
                for (k in i until runEnd) sb.append(ch)
            }
            i = runEnd
        }
        return sb.toString()
    }

    /** Collapses any 2+ consecutive identical characters down to 1 (for fuzzy/laughter/kiss matching). */
    fun collapseAllRepeats(input: String): String {
        if (input.length <= 1) return input
        val sb = StringBuilder(input.length)
        var prev: Char? = null
        for (ch in input) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    /** Generates candidate stems for Arabic/Iraqi inflected words ("احضنك" -> ["احضنك", "حضنك", "حضن", ...]). */
    fun extractStems(rawWord: String): Set<String> {
        val norm = collapseElongation(normalize(rawWord.trim()))
        if (norm.isEmpty()) return emptySet()
        val stems = LinkedHashSet<String>()
        stems.add(norm)
        val noDup = collapseAllRepeats(norm)
        stems.add(noDup)

        val seeds = stems.toList()
        for (seed in seeds) {
            if (seed.length < 3) continue
            // Prefix strip
            for (p in AR_PREFIXES) {
                if (seed.startsWith(p) && seed.length - p.length >= 2) {
                    val stripped = seed.removePrefix(p)
                    stems.add(stripped)
                    // Prefix + suffix strip
                    for (s in AR_SUFFIXES) {
                        if (stripped.endsWith(s) && stripped.length - s.length >= 2) {
                            stems.add(stripped.removeSuffix(s))
                        }
                    }
                }
            }
            // Suffix-only strip
            for (s in AR_SUFFIXES) {
                if (seed.endsWith(s) && seed.length - s.length >= 2) {
                    stems.add(seed.removeSuffix(s))
                }
            }
        }
        return stems
    }

    /**
     * Phonetic consonant skeleton for slang/playful matching:
     * removes vowel/glide letters (ا، و، ي، ه، ء، ؤ، ئ) and collapses dialect sound-equivalents.
     * Example: "امواح", "امح", "امواهه", "مواح", "اموه" ALL produce consonant skeleton "مح".
     */
    fun phoneticSkeleton(rawWord: String): String {
        val norm = collapseAllRepeats(collapseElongation(normalize(rawWord.trim())))
        if (norm.isEmpty()) return ""
        val sb = StringBuilder(norm.length)
        var prev: Char? = null
        for (ch in norm) {
            val mapped: Char? = when (ch) {
                'ا', 'و', 'ي', 'ء', 'ؤ', 'ئ', 'ه' -> null
                'ح', 'خ' -> 'ح'
                'ق', 'ك', 'گ' -> 'ك'
                'ض', 'ظ' -> 'ض'
                'ص', 'س', 'ث' -> 'س'
                'ط', 'ت' -> 'ت'
                'ذ', 'ز' -> 'ز'
                else -> ch
            }
            if (mapped != null && mapped != prev) {
                sb.append(mapped)
                prev = mapped
            }
        }
        return sb.toString()
    }

    fun tokenizeSentence(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val out = ArrayList<String>()
        val cur = StringBuilder()
        for (ch in text) {
            if (isBoundaryChar(ch)) {
                if (cur.isNotEmpty()) {
                    out.add(cur.toString())
                    cur.setLength(0)
                }
            } else {
                cur.append(ch)
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    /** Returns only the current sentence segment (after the last sentence-ending delimiter). */
    fun currentSentenceSlice(textBeforeCursor: String, maxChars: Int = 250): String {
        val bounded = if (textBeforeCursor.length > maxChars) {
            textBeforeCursor.substring(textBeforeCursor.length - maxChars)
        } else {
            textBeforeCursor
        }
        val cut = bounded.indexOfLast { it == '.' || it == '؟' || it == '!' || it == '?' || it == '\n' || it == '؛' }
        return if (cut >= 0 && cut < bounded.length - 1) {
            bounded.substring(cut + 1)
        } else if (cut == bounded.length - 1) {
            ""
        } else {
            bounded
        }
    }

    fun extractCurrentToken(textBeforeCursor: String): String {
        var start = textBeforeCursor.length
        while (start > 0 && !isBoundaryChar(textBeforeCursor[start - 1])) {
            start--
        }
        return textBeforeCursor.substring(start)
    }

    fun isMostlyArabic(text: String): Boolean = text.any { it in '\u0600'..'\u06FF' }
}
