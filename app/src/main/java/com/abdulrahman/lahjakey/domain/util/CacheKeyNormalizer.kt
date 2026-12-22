package com.abdulrahman.lahjakey.domain.util

import com.abdulrahman.lahjakey.domain.model.SmartActionType
import java.util.Locale

object CacheKeyNormalizer {
    private val multiWhitespaceRegex = Regex("""\s+""")
    private val tatweelRegex = Regex("""\u0640+""")
    private val arabicDiacriticsRegex = Regex("""[\u0610-\u061A\u064B-\u065F\u0670]""")

    fun normalizeText(input: String, stripDiacritics: Boolean = false): String {
        var result = input.trim()
        result = tatweelRegex.replace(result, "")
        if (stripDiacritics) {
            result = arabicDiacriticsRegex.replace(result, "")
        }
        result = multiWhitespaceRegex.replace(result, " ")
        return result.lowercase(Locale.ROOT)
    }

    fun buildCacheKey(
        sourceText: String,
        dialectId: String,
        toneId: String,
        actionType: SmartActionType,
        autoDiacritics: Boolean
    ): String {
        val normalized = normalizeText(sourceText, stripDiacritics = false)
        val diacriticFlag = if (autoDiacritics) "d1" else "d0"
        return "${actionType.id}|${dialectId.trim().lowercase(Locale.ROOT)}|${toneId.trim().lowercase(Locale.ROOT)}|$diacriticFlag|$normalized"
    }
}
