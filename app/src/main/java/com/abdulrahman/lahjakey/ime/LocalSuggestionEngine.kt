package com.abdulrahman.lahjakey.ime

import com.abdulrahman.lahjakey.domain.offline.LocalDialectEngine

/**
 * Lightweight local typing suggestion engine powering the clean 3-slot toolbar bar.
 * Provides instant prefix completion and next-word predictions in Arabic & English
 * without touching the network.
 */
class LocalSuggestionEngine(
    private val lexiconVocabulary: Set<String> = emptySet()
) {
    private val arabicCommon: List<String> = (
        listOf(
            "شلونك", "كيف", "حالك", "شكو", "ماكو", "هسا", "تمام", "إن", "شاء", "الله",
            "والله", "يعطيك", "العافية", "حبيبي", "مشكور", "عاشت", "إيدك", "أهلاً", "مرحباً",
            "السلام", "عليكم", "صباح", "الخير", "مساء", "النور", "تصبح", "على", "خير",
            "آسف", "عادي", "ميخالف", "تدلل", "يلا", "بالطريق", "بعدين", "اليوم", "باجر",
            "بكرة", "وينك", "شنو", "ليش", "كلش", "هواية", "زين", "حلو", "خوش", "ممكن",
            "لازم", "أريد", "أروح", "أشوفك", "أخابرك", "دزلي", "الموقع", "البيت", "الشغل",
            "الجامعة", "الموصل", "بغداد", "مبروك", "تسلم", "أكيد", "طبعاً", "صحيح", "غلط"
        ) + lexiconVocabulary
        ).distinct()

    private val arabicNextWords: Map<String, List<String>> = mapOf(
        "السلام" to listOf("عليكم", "ورحمة", "تحية"),
        "عليكم" to listOf("ورحمة", "شلونكم", "أهلاً"),
        "صباح" to listOf("الخير", "النور", "الورد"),
        "مساء" to listOf("الخير", "النور", "العافية"),
        "كيف" to listOf("حالك؟", "الأخبار؟", "اليوم؟"),
        "شلونك" to listOf("اليوم؟", "شكو", "عساك"),
        "شكو" to listOf("ماكو؟", "جديد؟", "صار؟"),
        "إن" to listOf("شاء", "أمكن", "لزم"),
        "شاء" to listOf("الله", "الرحمن", "ربي"),
        "ما" to listOf("شاء", "أدري", "في"),
        "يعطيك" to listOf("العافية", "الصحة", "الخير"),
        "عاشت" to listOf("إيدك", "الأيادي", "الذوق"),
        "تصبح" to listOf("على", "بخير", "وأحلام"),
        "على" to listOf("خير", "راسي", "الطريق"),
        "أنا" to listOf("بالطريق", "مشغول", "جاهز"),
        "آني" to listOf("بالطريق", "جاي", "تمام"),
        "ألف" to listOf("مبروك", "سلامة", "شكر")
    )

    private val englishCommon: List<String> = listOf(
        "the", "I", "you", "hello", "thanks", "thank", "please", "sorry", "good",
        "morning", "evening", "night", "how", "are", "what", "where", "when", "why",
        "yes", "no", "okay", "sure", "great", "awesome", "today", "tomorrow", "later",
        "now", "here", "going", "coming", "busy", "call", "send", "message", "love",
        "friend", "happy", "ready", "time", "work", "home", "email", "please"
    )

    private val englishNextWords: Map<String, List<String>> = mapOf(
        "how" to listOf("are", "is", "about"),
        "are" to listOf("you", "we", "they"),
        "good" to listOf("morning", "evening", "night"),
        "thank" to listOf("you", "God", "you!"),
        "see" to listOf("you", "tomorrow", "soon"),
        "on" to listOf("my", "the", "time"),
        "i" to listOf("am", "will", "love")
    )

    fun suggest(
        textBeforeCursor: String,
        isArabicMode: Boolean,
        extraWords: Collection<String> = emptyList()
    ): List<String> {
        if (textBeforeCursor.isEmpty()) {
            return if (isArabicMode) listOf("السلام", "شلونك", "مرحباً") else listOf("Hello", "How", "Thanks")
        }

        val endsWithSpace = textBeforeCursor.last().isWhitespace()
        if (endsWithSpace) {
            val prevWord = textBeforeCursor.trimEnd().substringAfterLast(' ').trim('،', '؟', '.', '!', ',')
            if (isArabicMode) {
                return arabicNextWords[prevWord]
                    ?: listOf("تمام", "إن", "الله")
            } else {
                return englishNextWords[prevWord.lowercase()]
                    ?: listOf("you", "the", "I")
            }
        }

        val currentToken = textBeforeCursor.substringAfterLast(' ').substringAfterLast('\n')
        if (currentToken.isEmpty()) {
            return if (isArabicMode) listOf("السلام", "شلونك", "مرحباً") else listOf("Hello", "Thanks", "I")
        }

        val hasArabic = currentToken.any { it in '\u0600'..'\u06FF' }
        return if (hasArabic || isArabicMode) {
            val normPrefix = LocalDialectEngine.normalizeArabic(currentToken)
            val pool = (extraWords + arabicCommon).distinct()
            val matches = pool.filter { word ->
                val normW = LocalDialectEngine.normalizeArabic(word)
                normW.startsWith(normPrefix) && normW != normPrefix
            }.take(3)
            if (matches.size >= 3) matches else (matches + listOf("تمام", "شكراً", "إن").filter { it !in matches }).take(3)
        } else {
            val low = currentToken.lowercase()
            val matches = englishCommon.filter { it.lowercase().startsWith(low) && it.lowercase() != low }.take(3)
            if (matches.size >= 3) matches else (matches + listOf("the", "you", "thanks").filter { it !in matches }).take(3)
        }
    }
}
