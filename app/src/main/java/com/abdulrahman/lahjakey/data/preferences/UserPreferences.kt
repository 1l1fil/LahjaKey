package com.abdulrahman.lahjakey.data.preferences

import androidx.compose.runtime.Immutable
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.domain.model.ToneModifier

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ARABIC
    }
}

enum class KeyboardThemeId(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val isDark: Boolean
) {
    OBSIDIAN_AMOLED("obsidian_amoled", "أوبسيديان AMOLED", "Obsidian AMOLED", true),
    ROYAL_BLUE_STUDIO("royal_blue_studio", "أزرق ملكي", "Royal Blue Studio", true),
    CLEAN_MIST_LIGHT("clean_mist_light", "ضباب فاتح", "Clean Mist Light", false),
    EMERALD_CALM("emerald_calm", "زمردي هادئ", "Emerald Calm", true),
    WARM_SAND("warm_sand", "رملي دافئ", "Warm Sand", false),
    HONOR_MAGIC_SLATE("honor_magic_slate", "رمادي ماجيك", "Honor / Magic Slate", true);

    companion object {
        fun fromId(id: String): KeyboardThemeId =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN_AMOLED
    }
}

enum class HeightPreset(val id: String, val scale: Float, val arabicName: String, val englishName: String) {
    COMPACT("compact", 0.88f, "مضغوط", "Compact"),
    NORMAL("normal", 1.0f, "عادي", "Normal"),
    TALL("tall", 1.15f, "مرتفع", "Tall")
}

enum class OneHandedMode(val id: String) {
    OFF("off"),
    LEFT("left"),
    RIGHT("right");

    companion object {
        fun fromId(id: String): OneHandedMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

@Immutable
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ARABIC,
    val selectedDialectId: String = ArabicDialect.IRAQI.id,
    val selectedToneId: String = ToneModifier.NATURAL.id,
    val pinnedDialectIds: List<String> = ArabicDialect.defaultPinnedIds,
    val autoDiacritics: Boolean = false,
    val showBeforeAfterPreview: Boolean = true,
    val modelPresetId: String = ModelPreset.GEMINI_3_5_FLASH_LITE.id,
    val customModelId: String = "",
    val heliumThinkingLevel: String = ThinkingLevel.MINIMAL.apiValue,
    val themeId: KeyboardThemeId = KeyboardThemeId.OBSIDIAN_AMOLED,
    val useDynamicColor: Boolean = false,
    val showKeyBorders: Boolean = true,
    val showNumbersRow: Boolean = true,
    val keyboardHeightScale: Float = 1.0f,
    val bottomSafeSpacingDp: Int = 8,
    val hapticStrengthMs: Int = 18,
    val keyClickSound: Boolean = false,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val tabletSplitKeyboard: Boolean = true,
    val recentEmojis: List<String> = defaultRecentEmojis,
    val hasApiKey: Boolean = false,
    val requestsToday: Int = 0,
    val statsDateIso: String = "",
    val cacheHitsTotal: Int = 0,
    val approxTokensUsed: Long = 0L
) {
    val selectedDialect: ArabicDialect
        get() = ArabicDialect.fromId(selectedDialectId)

    val selectedTone: ToneModifier
        get() = ToneModifier.fromId(selectedToneId)

    val modelPreset: ModelPreset
        get() = ModelPreset.fromId(modelPresetId)

    val resolvedModelId: String
        get() = ModelPreset.resolveModelId(modelPreset, customModelId)

    val thinkingLevel: ThinkingLevel
        get() = ThinkingLevel.fromApiValue(heliumThinkingLevel)

    companion object {
        val defaultRecentEmojis: List<String> = listOf(
            "😂", "❤️", "😊", "🙏", "👍", "🔥", "😍", "🥰",
            "🤍", "✨", "😅", "🤣", "🎉", "🌹", "💯", "😎"
        )
    }
}
