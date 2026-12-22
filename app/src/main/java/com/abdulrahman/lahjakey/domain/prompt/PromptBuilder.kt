package com.abdulrahman.lahjakey.domain.prompt

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier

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
        // Avoid duplicating digits that are already inside URLs/emails/mentions/hashtags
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
        autoDiacritics: Boolean
    ): PromptPayload {
        val trimmed = text.trim()
        val preserved = extractPreservedTokens(trimmed)
        val preservedBlock = if (preserved.isNotEmpty()) {
            "\nProtected verbatim tokens (must appear unchanged): ${preserved.joinToString(" | ")}"
        } else {
            ""
        }

        val diacriticsRule = if (autoDiacritics && action != SmartActionType.QUICK_REPLIES) {
            "\nAdd helpful, accurate Arabic diacritics (تشكيل) to the Arabic words to clarify pronunciation."
        } else {
            "\nDo NOT add unnecessary Arabic diacritics unless needed to prevent ambiguity."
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
                    appendLine()
                    append(strictOutputRules)
                }
                val user = "Proofread and fix spelling/grammar while keeping the exact same dialect and style.$preservedBlock\n\nTEXT:\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = false)
            }

            SmartActionType.ARABIZI_TO_ARABIC -> {
                val system = buildString {
                    appendLine("You are LahjaKey, an expert in Arabizi / Franco-Arabic (e.g., 3=ع, 7=ح, 5=خ, 2=ء/أ, 6=ط, 8=غ, 9=ق/ص, sh=ش, ch=چ/ش).")
                    appendLine("Convert the Franco-Arabic/Arabizi message into smooth, natural Arabic script.")
                    appendLine("TARGET DIALECT: ${dialect.arabicName} (${dialect.englishName}, id=${dialect.id})")
                    appendLine(dialect.linguisticGuide)
                    appendLine("TONE / REGISTER: ${tone.arabicName} (${tone.englishName})")
                    appendLine(tone.promptInstruction)
                    appendLine(diacriticsRule)
                    appendLine()
                    append(strictOutputRules)
                }
                val user = "Convert this Arabizi/Franco-Arabic message into natural Arabic script in ${dialect.englishName} (${dialect.arabicName}).$preservedBlock\n\nTEXT:\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = false)
            }

            SmartActionType.TRANSLATE_AR_EN -> {
                val system = buildString {
                    appendLine("You are LahjaKey, a fluent Arabic-English translator.")
                    appendLine("Auto-detect the source language:")
                    appendLine("- If the input is primarily Arabic (any dialect or MSA), translate it into natural, idiomatic English matching the requested tone (${tone.englishName}: ${tone.promptInstruction}).")
                    appendLine("- If the input is primarily English, translate it into authentic ${dialect.arabicName} (${dialect.englishName}) matching the requested tone (${tone.englishName}).")
                    appendLine(dialect.linguisticGuide)
                    if (autoDiacritics) {
                        appendLine("If outputting Arabic, include helpful Arabic diacritics (تشكيل).")
                    }
                    appendLine()
                    append(strictOutputRules)
                }
                val user = "Translate this message (Arabic <-> English) preserving tone and verbatim tokens.$preservedBlock\n\nTEXT:\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = false)
            }

            SmartActionType.QUICK_REPLIES -> {
                val system = buildString {
                    appendLine("You are LahjaKey, a smart Arabic reply assistant.")
                    appendLine("Given a message the user received, propose EXACTLY 3 short, distinct, natural replies (e.g., positive/agree, polite question or alternative, brief warm response).")
                    appendLine("Write all 3 replies in ${dialect.arabicName} (${dialect.englishName}) with a ${tone.arabicName} (${tone.englishName}) tone.")
                    appendLine(dialect.linguisticGuide)
                    appendLine(tone.promptInstruction)
                    appendLine("Return ONLY a valid JSON array of 3 strings, e.g. [\"رد 1\",\"رد 2\",\"رد 3\"]. No markdown fences, no commentary.")
                }
                val user = "Generate 3 short natural replies in ${dialect.englishName} (${dialect.arabicName}) for this incoming message:\n\n$trimmed"
                PromptPayload(systemInstruction = system, userPrompt = user, expectJsonArray = true)
            }
        }
    }
}
