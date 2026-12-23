package com.abdulrahman.lahjakey.ime.text

import android.icu.text.BreakIterator

/**
 * Deletes exactly one complete Unicode grapheme cluster before the cursor in a single atomic call.
 *
 * Uses a pure-Kotlin backward UAX #29 scanner covering:
 * - Surrogate pairs (supplementary code points like 🫂, 🤗, 😂)
 * - ZWJ (U+200D) sequences (👨‍👩‍👧‍👦, 🐦‍🔥, 🙂‍↔️)
 * - Variation Selectors (U+FE0E / U+FE0F)
 * - Fitzpatrick Skin Tones (U+1F3FB..U+1F3FF)
 * - Regional Indicator flag pairs (U+1F1E6..U+1F1FF, e.g. 🇮🇶)
 * - Keycap sequences (U+20E3 + optional U+FE0F + [0-9#*])
 * - Tag sequences (U+E0020..U+E007F + base U+1F3F4)
 * - Combining marks / Arabic diacritics
 * - CRLF (\r\n)
 *
 * On Android devices, also consults android.icu.text.BreakIterator.getCharacterInstance() safely
 * and uses the larger valid cluster span so multi-codepoint emojis never leave broken half-glyphs.
 * On pure JVM unit tests (where android.icu.* stubs return null), the scanner handles everything.
 */
object GraphemeClusterDeleter {

    private const val ZWJ = 0x200D
    private const val KEYCAP = 0x20E3
    private const val VS15 = 0xFE0E
    private const val VS16 = 0xFE0F
    private const val SKIN_TONE_START = 0x1F3FB
    private const val SKIN_TONE_END = 0x1F3FF
    private const val REGIONAL_START = 0x1F1E6
    private const val REGIONAL_END = 0x1F1FF
    private const val TAG_START = 0xE0020
    private const val TAG_END = 0xE007F
    private const val BLACK_FLAG = 0x1F3F4

    /** Returns the number of UTF-16 Chars to delete before the cursor to remove 1 grapheme cluster. */
    fun deleteCountBeforeCursor(textBeforeCursor: CharSequence): Int {
        val len = textBeforeCursor.length
        if (len == 0) return 0
        if (len == 1) return 1

        val manualCount = computeBackwardClusterChars(textBeforeCursor)
        val icuCount = computeIcuBackwardClusterChars(textBeforeCursor)
        return maxOf(manualCount, icuCount).coerceIn(1, len)
    }

    private fun computeIcuBackwardClusterChars(text: CharSequence): Int {
        return runCatching {
            val iterator = BreakIterator.getCharacterInstance() ?: return 0
            val str = text.toString()
            iterator.setText(str)
            val end = iterator.last()
            val prev = iterator.previous()
            if (prev == BreakIterator.DONE || end <= prev) 0 else (end - prev)
        }.getOrDefault(0)
    }

    internal fun computeBackwardClusterChars(text: CharSequence): Int {
        var idx = text.length

        // CRLF counts as one grapheme cluster
        if (idx >= 2 && text[idx - 1] == '\n' && text[idx - 2] == '\r') {
            return 2
        }

        // Pull the trailing code point
        var cp = Character.codePointBefore(text, idx)
        idx -= Character.charCount(cp)

        // Tag sequence (subdivision flags like England/Scotland/Wales ending in U+E007F)
        if (cp in TAG_START..TAG_END) {
            var tempIdx = idx
            while (tempIdx > 0) {
                val prev = Character.codePointBefore(text, tempIdx)
                if (prev in TAG_START..TAG_END) {
                    tempIdx -= Character.charCount(prev)
                    continue
                }
                if (prev == BLACK_FLAG) {
                    tempIdx -= Character.charCount(prev)
                    idx = tempIdx
                }
                break
            }
            return text.length - idx
        }

        // Regional Indicator flag pair (e.g., 🇮🇶). Count consecutive trailing RIs.
        if (isRegionalIndicator(cp)) {
            var riCount = 1
            var tempIdx = idx
            while (tempIdx > 0) {
                val prev = Character.codePointBefore(text, tempIdx)
                if (isRegionalIndicator(prev)) {
                    riCount++
                    tempIdx -= Character.charCount(prev)
                } else {
                    break
                }
            }
            // Pair trailing RIs from the left: if even count (2, 4, ...), delete 2; if odd, delete 1.
            return if (riCount % 2 == 0) {
                val prevCp = Character.codePointBefore(text, idx)
                text.length - (idx - Character.charCount(prevCp))
            } else {
                text.length - idx
            }
        }

        // Keycap sequence: [0-9#*] + optional FE0F + 20E3
        if (cp == KEYCAP && idx > 0) {
            var tempIdx = idx
            var prev = Character.codePointBefore(text, tempIdx)
            if (prev == VS16 || prev == VS15) {
                tempIdx -= Character.charCount(prev)
                if (tempIdx > 0) {
                    prev = Character.codePointBefore(text, tempIdx)
                } else {
                    prev = -1
                }
            }
            if (prev in '0'.code..'9'.code || prev == '#'.code || prev == '*'.code) {
                tempIdx -= Character.charCount(prev)
                return text.length - tempIdx
            }
        }

        // General backward loop for combining marks, VS15/VS16, skin tones, and ZWJ chains
        while (idx > 0) {
            val prev = Character.codePointBefore(text, idx)
            when {
                // Current cp extends onto prev (VS, skin tone, combining mark)
                isExtendOrModifier(cp) -> {
                    idx -= Character.charCount(prev)
                    cp = prev
                }
                // Previous code point is ZWJ: absorb ZWJ and the preceding base/extended emoji
                prev == ZWJ -> {
                    idx -= Character.charCount(prev) // consume ZWJ
                    if (idx > 0) {
                        val beforeZwj = Character.codePointBefore(text, idx)
                        idx -= Character.charCount(beforeZwj)
                        cp = beforeZwj
                    } else {
                        break
                    }
                }
                else -> break
            }
        }

        return text.length - idx
    }

    private fun isRegionalIndicator(cp: Int): Boolean = cp in REGIONAL_START..REGIONAL_END

    private fun isSkinTone(cp: Int): Boolean = cp in SKIN_TONE_START..SKIN_TONE_END

    private fun isExtendOrModifier(cp: Int): Boolean {
        if (cp == VS15 || cp == VS16 || isSkinTone(cp) || cp == KEYCAP) return true
        val type = Character.getType(cp).toByte()
        return type == Character.NON_SPACING_MARK ||
            type == Character.ENCLOSING_MARK ||
            type == Character.COMBINING_SPACING_MARK
    }
}
