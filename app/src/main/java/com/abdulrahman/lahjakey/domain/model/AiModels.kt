package com.abdulrahman.lahjakey.domain.model

enum class SmartActionType(val id: String) {
    CONVERT_DIALECT("convert_dialect"),
    FIX_SPELLING_GRAMMAR("fix_spelling_grammar"),
    TRANSLATE_AR_EN("translate_ar_en"),
    QUICK_REPLIES("smart_reply"),
    COMPLETE_SENTENCE("complete_sentence")
}

enum class TranslationDirection(
    val id: String,
    val arabicLabel: String,
    val englishLabel: String
) {
    AUTO("auto", "تلقائي (Auto)", "Auto"),
    AR_TO_EN("ar_to_en", "عربي ← إنجليزي", "AR → EN"),
    EN_TO_AR("en_to_ar", "إنجليزي ← عربي", "EN → AR")
}

object LanguageDirectionDetector {
    /** Detects effective translation target direction for AUTO, AR_TO_EN, or EN_TO_AR modes. */
    fun detectEffectiveDirection(text: String, selected: TranslationDirection): TranslationDirection {
        if (selected != TranslationDirection.AUTO) return selected
        var arabicLetters = 0
        var latinLetters = 0
        for (ch in text) {
            when {
                ch in '\u0600'..'\u06FF' -> arabicLetters++
                ch in 'a'..'z' || ch in 'A'..'Z' -> latinLetters++
            }
        }
        return if (latinLetters > arabicLetters) TranslationDirection.EN_TO_AR else TranslationDirection.AR_TO_EN
    }
}

enum class ModelPreset(
    val id: String,
    val modelId: String,
    val arabicLabel: String,
    val englishLabel: String
) {
    GEMINI_3_5_FLASH_LITE(
        id = "gemini_3_5_flash_lite",
        modelId = "gemini-3.5-flash-lite",
        arabicLabel = "Gemini 3.5 Flash-Lite (الافتراضي — أسرع)",
        englishLabel = "Gemini 3.5 Flash-Lite (Default — Fastest)"
    ),
    GEMINI_HELIUM(
        id = "gemini_helium",
        modelId = "gemini-helium",
        arabicLabel = "Gemini Helium (مستوى تفكير قابل للضبط)",
        englishLabel = "Gemini Helium (Configurable thinking)"
    ),
    CUSTOM(
        id = "custom",
        modelId = "",
        arabicLabel = "نموذج مخصص (إدخال يدوي)",
        englishLabel = "Custom Model ID"
    );

    companion object {
        const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"

        fun fromId(id: String): ModelPreset = entries.firstOrNull { it.id == id } ?: GEMINI_3_5_FLASH_LITE

        fun resolveModelId(preset: ModelPreset, customModelId: String): String {
            return when (preset) {
                GEMINI_3_5_FLASH_LITE -> GEMINI_3_5_FLASH_LITE.modelId
                GEMINI_HELIUM -> GEMINI_HELIUM.modelId
                CUSTOM -> customModelId.trim().ifBlank { DEFAULT_MODEL_ID }
            }
        }
    }
}

enum class ThinkingLevel(
    val apiValue: String,
    val arabicLabel: String,
    val englishLabel: String
) {
    MINIMAL("minimal", "أدنى (minimal — أسرع)", "Minimal (Fastest)"),
    LOW("low", "منخفض (low — أدق قليلاً)", "Low (Slightly deeper)");

    companion object {
        fun fromApiValue(value: String): ThinkingLevel =
            entries.firstOrNull { it.apiValue == value } ?: MINIMAL
    }
}

enum class ResultSource {
    API,
    CACHE,
    LOCAL_ENGINE,
    OFFLINE_PHRASEBOOK
}

enum class AiErrorType {
    MISSING_API_KEY,
    INVALID_API_KEY,
    QUOTA_EXCEEDED,
    SAFETY_BLOCKED,
    OFFLINE,
    TIMEOUT,
    MODEL_NOT_FOUND,
    BAD_REQUEST,
    SERVER_ERROR,
    EMPTY_RESPONSE,
    UNKNOWN
}

sealed interface ConversionResult {
    data class Success(
        val text: String,
        val source: ResultSource,
        val latencyMs: Long,
        val approxTokens: Int,
        val usedApiFallback: Boolean = false
    ) : ConversionResult

    data class QuickRepliesSuccess(
        val replies: List<String>,
        val latencyMs: Long,
        val approxTokens: Int
    ) : ConversionResult

    data class Error(
        val type: AiErrorType,
        val arabicMessage: String,
        val englishMessage: String
    ) : ConversionResult
}

data class ConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long,
    val modelId: String,
    val arabicMessage: String,
    val englishMessage: String,
    val errorType: AiErrorType? = null
)
