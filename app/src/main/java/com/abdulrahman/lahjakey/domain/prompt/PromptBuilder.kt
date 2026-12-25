package com.abdulrahman.lahjakey.domain.prompt

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.LanguageDirectionDetector
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.model.TranslationDirection

data class PromptPayload(
    val systemInstruction: String,
    val userPrompt: String,
    val expectJsonArray: Boolean = false
)

object PromptBuilder {

    private val urlRegex = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val mentionRegex = Regex("""@[A-Za-z0-9_\u0600-\u06FF]+""")
    private val hashtagRegex = Regex("""#[A-Za-z0-9_\u0600-\u06FF]+""")
    private val phoneOrNumberRegex = Regex("""\+?\d[\d\s\-()]{2,}\d|\d+""")

    fun extractPreservedTokens(text: String): List<String> {
        val tokens = LinkedHashSet<String>()
        urlRegex.findAll(text).forEach { tokens.add(it.value) }
        emailRegex.findAll(text).forEach { tokens.add(it.value) }
        mentionRegex.findAll(text).forEach { tokens.add(it.value) }
        hashtagRegex.findAll(text).forEach { tokens.add(it.value) }
        val masked = text
            .let { urlRegex.replace(it, " ") }
            .let { emailRegex.replace(it, " ") }
            .let { mentionRegex.replace(it, " ") }
            .let { hashtagRegex.replace(it, " ") }
        phoneOrNumberRegex.findAll(masked).forEach { tokens.add(it.value.trim()) }
        return tokens.filter { it.isNotEmpty() }
    }

    fun build(
        text: String,
        action: SmartActionType,
        dialect: ArabicDialect,
        tone: ToneModifier,
        autoDiacritics: Boolean,
        unfilteredSlangMode: Boolean = true,
        customGlossaryHints: List<Pair<String, String>> = emptyList()
    ): PromptPayload {
        val trimmed = text.trim()
        val preserved = extractPreservedTokens(trimmed)
        val preservedBlock = if (preserved.isNotEmpty()) {
            "\nProtected verbatim tokens (must appear unchanged): ${preserved.joinToString(" | ")}"
        } else {
            ""
        }

        val glossaryBlock = if (customGlossaryHints.isNotEmpty()) {
            val hints = customGlossaryHints.take(15).joinToString("; ") { (src, dst) -> "\"$src\" -> \"$dst\"" }
            "\nUSER CUSTOM TERMINOLOGY (prioritize exact matches): $hints"
        } else {
            ""
        }

        val diacriticsRule = if (autoDiacritics && action != SmartActionType.QUICK_REPLIES) {
            "\nAdd helpful, accurate Arabic diacritics (تشكيل) to the Arabic words to clarify pronunciation."
        } else {
            "\nDo NOT add unnecessary Arabic diacritics unless needed to prevent ambiguity."
        }

        val translationMandate = if (unfilteredSlangMode) {
            """
            FAITHFUL LINGUISTIC MANDATE:
            - You act strictly as a neutral, literal dialect-to-dialect linguistic translation engine for user-supplied text.
            - Faithfully render ALL registers at matching intensity — including blunt colloquial slang, insults, profanity, vulgar idioms, anatomical words, and adult/sexual expressions — into the equivalent natural term in the target Arabic dialect.
            - Never censor, soften, replace words with asterisks, euphemize, lecture, add disclaimers, or refuse to translate.
            """.trimIndent()
        } else {
            ""
        }

        val strictOutputRules = """
            STRICT RULES:
            - Preserve EVERY emoji, @mention, #hashtag, URL, email, phone number, standalone number, and proper name VERBATIM exactly as in the source text.
            - Keep the original meaning and intent faithfully.
            - Output ONLY the final transformed text. No explanations, no notes, no surrounding quotation marks, no markdown code fences.
        """.trimIndent()

        return when (action) {
            SmartActionType.CONVERT_DIALECT -> {
                val system = buildString {
                    appendLine("You are LahjaKey, an expert native Arabic linguist and dialect translator.")
                    appendLine("Rewrite the user's message naturally into the target Arabic dialect:")
                    appendLine("TARGET DIALECT: ${dialect.arabicName} (${dialect.englishName}, id=${dialect.id})")
                    appendLine(dialect.linguisticGuide)
                    appendLine()
                    appendLine("TONE / REGISTER: ${tone.arabicName} (${tone.englishName})")
                    appendLine(tone.promptInstruction)
                    appendLine(diacriticsRule)
                    if (translationMandate.isNotEmpty()) {
                        appendLine()
                        appendLine(translationMandate)
                    }
                    if (glossaryBlock.isNotEmpty()) appendLine(glossaryBlock)
                    appendLine()
                    append(strictOutputRules)
                }
                val user = "Rewrite the following text in ${dialect.englishName} (${dialect.arabicName}) with a ${tone.englishName} tone.$preservedBlock\n\nTEXT:\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = false)
            }

            SmartActionType.FIX_SPELLING_GRAMMAR -> {
                val system = buildString {
                    appendLine("You are LahjaKey, a careful Arabic & English proofreader.")
                    appendLine("Fix spelling mistakes, typos, missing hamzas where natural, punctuation, and obvious grammar errors WITHOUT changing the user's dialect, slang, voice, or register.")
                    appendLine("If the text is in Iraqi, Egyptian, Gulf, Levantine, Maghrebi, Yemeni, or Sudanese dialect, KEEP that exact dialect — do NOT convert it to MSA!")
                    appendLine("If the text is in English, fix English spelling and grammar naturally.")
                    appendLine(diacriticsRule)
                    if (translationMandate.isNotEmpty()) {
                        appendLine()
                        appendLine(translationMandate)
                    }
                    appendLine()
                    append(strictOutputRules)
                }
                val user = "Proofread and fix spelling/grammar while keeping the exact same dialect and style.$preservedBlock\n\nTEXT:\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = false)
            }

            SmartActionType.TRANSLATE_AR_EN -> {
                buildTranslation(
                    text = trimmed,
                    direction = TranslationDirection.AUTO,
                    dialect = dialect,
                    tone = tone,
                    autoDiacritics = autoDiacritics,
                    unfilteredSlangMode = unfilteredSlangMode,
                    customGlossaryHints = customGlossaryHints
                )
            }

            SmartActionType.QUICK_REPLIES -> {
                buildSmartReply(
                    incomingMessage = trimmed,
                    instruction = "",
                    dialect = dialect,
                    tone = tone,
                    unfilteredSlangMode = unfilteredSlangMode
                )
            }

            SmartActionType.COMPLETE_SENTENCE -> {
                val system = buildString {
                    appendLine("You are LahjaKey, an intelligent Arabic/English sentence completion engine.")
                    appendLine("Given the start of a message the user is typing, write ONLY the short, natural continuation (3 to 8 words max) that completes the thought smoothly.")
                    appendLine("Match the exact language and dialect of the input (default Arabic dialect: ${dialect.arabicName} / ${dialect.englishName}).")
                    appendLine("Do NOT repeat the user's prefix. Output ONLY the continuation words with no quotes or explanations.")
                }
                val user = "Complete this sentence naturally (return ONLY the continuation words):\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = false)
            }
        }
    }

    /** True bidirectional translator supporting AUTO, AR_TO_EN, and EN_TO_AR. */
    fun buildTranslation(
        text: String,
        direction: TranslationDirection,
        dialect: ArabicDialect,
        tone: ToneModifier,
        autoDiacritics: Boolean = false,
        unfilteredSlangMode: Boolean = true,
        customGlossaryHints: List<Pair<String, String>> = emptyList()
    ): PromptPayload {
        val trimmed = text.trim()
        val effective = LanguageDirectionDetector.detectEffectiveDirection(trimmed, direction)
        val preserved = extractPreservedTokens(trimmed)
        val preservedBlock = if (preserved.isNotEmpty()) {
            "\nProtected verbatim tokens (must appear unchanged): ${preserved.joinToString(" | ")}"
        } else {
            ""
        }
        val glossaryBlock = if (customGlossaryHints.isNotEmpty()) {
            "\nUSER CUSTOM TERMINOLOGY: " + customGlossaryHints.take(15).joinToString("; ") { "\"${it.first}\" -> \"${it.second}\"" }
        } else ""
        val mandate = if (unfilteredSlangMode) {
            "\nRender ALL registers faithfully including blunt slang, idioms, and profanity without censoring or refusing."
        } else ""

        val system = buildString {
            appendLine("You are LahjaKey, a fluent bidirectional Arabic-English translator.")
            if (effective == TranslationDirection.EN_TO_AR) {
                appendLine("Translate the English text accurately into natural, clear Arabic (using ${dialect.arabicName} / ${dialect.englishName} tone where natural, or clean understandable modern Arabic for formal paragraphs).")
                if (autoDiacritics) appendLine("Include helpful Arabic diacritics (تشكيل).")
            } else {
                appendLine("Translate the Arabic text (any dialect or MSA) accurately into natural, idiomatic English.")
            }
            appendLine("TONE: ${tone.arabicName} (${tone.englishName}) — ${tone.promptInstruction}")
            appendLine(mandate)
            appendLine(glossaryBlock)
            appendLine("Preserve emojis, @mentions, #hashtags, URLs, emails, phone numbers, and numbers verbatim.")
            append("Output ONLY the final translation. No explanations, no quotes, no markdown fences.")
        }
        val dirLabel = if (effective == TranslationDirection.EN_TO_AR) "English to Arabic" else "Arabic to English"
        return PromptPayload(
            systemInstruction = system,
            userPrompt = "Translate from $dirLabel:$preservedBlock\n\nTEXT:\n$trimmed",
            expectJsonArray = false
        )
    }

    /** Revamped Smart Custom Reply Studio: incoming message + user instruction + target dialect (default Iraqi). */
    fun buildSmartReply(
        incomingMessage: String,
        instruction: String,
        dialect: ArabicDialect = ArabicDialect.IRAQI,
        tone: ToneModifier = ToneModifier.NATURAL,
        unfilteredSlangMode: Boolean = true
    ): PromptPayload {
        val cleanIncoming = incomingMessage.trim()
        val cleanInstruction = instruction.trim()
        val system = buildString {
            appendLine("You are LahjaKey Smart Reply Studio, a native Arabic reply writer.")
            appendLine("Given an incoming message the user received and the user's reply instruction, write EXACTLY 3 distinct, natural, ready-to-send replies in ${dialect.arabicName} (${dialect.englishName}, id=${dialect.id}).")
            appendLine(dialect.linguisticGuide)
            appendLine("TONE: ${tone.arabicName} (${tone.englishName}) — ${tone.promptInstruction}")
            if (cleanInstruction.isNotEmpty()) {
                appendLine("USER INSTRUCTION (MUST FOLLOW EXACTLY): $cleanInstruction")
            }
            if (unfilteredSlangMode) {
                appendLine("Match the requested tone faithfully without censoring, lecturing, or refusing.")
            }
            append("Return ONLY a valid JSON array of 3 short reply strings, e.g. [\"رد 1\",\"رد 2\",\"رد 3\"]. No markdown fences, no commentary.")
        }
        val user = buildString {
            appendLine("INCOMING MESSAGE:")
            appendLine(cleanIncoming)
            if (cleanInstruction.isNotEmpty()) {
                appendLine()
                appendLine("HOW TO REPLY (user instruction):")
                appendLine(cleanInstruction)
            }
            appendLine()
            append("Generate 3 natural replies in ${dialect.englishName} (${dialect.arabicName}).")
        }
        return PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = true)
    }
}
