package com.abdulrahman.lahjakey.domain.model

enum class ToneModifier(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val promptInstruction: String
) {
    NATURAL(
        id = "natural",
        arabicName = "طبيعي",
        englishName = "Natural",
        promptInstruction = "Natural everyday conversational tone — balanced, fluent, neither overly formal nor exaggeratedly slang."
    ),
    FORMAL(
        id = "formal",
        arabicName = "رسمي ومحترم",
        englishName = "Formal",
        promptInstruction = "Polite, respectful, and formal register suitable for elders, teachers, officials, or respectful business contexts while remaining true to the requested dialect."
    ),
    FRIENDLY(
        id = "friendly",
        arabicName = "ودي وعفوي",
        englishName = "Friendly",
        promptInstruction = "Warm, casual, approachable, and spontaneous tone as if speaking to a close friend or friendly colleague."
    ),
    PLAYFUL(
        id = "playful",
        arabicName = "ظريف/مزح",
        englishName = "Playful",
        promptInstruction = "Lighthearted, witty, playful, and cheerful tone with natural dialect humor (do not add excessive emojis or change the core meaning)."
    ),
    WARM(
        id = "warm",
        arabicName = "رومانسي/دافئ",
        englishName = "Warm",
        promptInstruction = "Gentle, affectionate, caring, and emotionally warm tone suitable for loved ones and close family."
    ),
    CONCISE(
        id = "concise",
        arabicName = "مختصر",
        englishName = "Concise",
        promptInstruction = "Short, crisp, and direct — remove filler words while keeping the exact meaning and authentic dialect flavor."
    ),
    PROFESSIONAL(
        id = "professional",
        arabicName = "احترافي مفصل",
        englishName = "Professional",
        promptInstruction = "Clear, structured, articulate, and polished professional tone suitable for detailed work messages or client communication."
    );

    companion object {
        private val byId: Map<String, ToneModifier> = entries.associateBy { it.id }

        fun fromId(id: String): ToneModifier = byId[id] ?: NATURAL
    }
}
