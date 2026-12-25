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

enum class ConversionMode(
    val id: String,
    val arabicLabel: String,
    val englishLabel: String
) {
    AUTO("auto", "تلقائي: API + محلي", "Auto: API + Local"),
    LOCAL_ONLY("local_only", "محلي فقط (أوفلاين)", "Local Only (Offline)"),
    API_ONLY("api_only", "API فقط", "API Only");

    companion object {
        fun fromId(id: String): ConversionMode =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class KeyboardThemeId(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val isDark: Boolean
) {
    DARK_SLATE_GBOARD("dark_slate_gboard", "داكن سلايت (الافتراضي)", "Dark Slate / Charcoal", true),
    OBSIDIAN_AMOLED("obsidian_amoled", "أوبسيديان AMOLED", "Obsidian AMOLED", true),
    ROYAL_BLUE_STUDIO("royal_blue_studio", "أزرق ملكي", "Royal Blue Studio", true),
    CLEAN_MIST_LIGHT("clean_mist_light", "ضباب فاتح", "Clean Mist Light", false),
    EMERALD_CALM("emerald_calm", "زمردي هادئ", "Emerald Calm", true),
    WARM_SAND("warm_sand", "رملي دافئ", "Warm Sand", false),
    HONOR_MAGIC_SLATE("honor_magic_slate", "رمادي ماجيك", "Honor / Magic Slate", true);

    companion object {
        fun fromId(id: String): KeyboardThemeId =
            entries.firstOrNull { it.id == id } ?: DARK_SLATE_GBOARD
    }
}

enum class HeightPreset(val id: String, val rowHeightDp: Int, val arabicName: String, val englishName: String) {
    NORMAL("normal", 58, "عادي (58dp)", "Normal (58dp)"),
    TALL("tall", 64, "مرتفع (64dp)", "Tall (64dp)"),
    EXTRA_TALL("extra_tall", 70, "مرتفع جداً (70dp)", "Extra Tall (70dp)")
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

enum class KeyboardSoundProfile(
    val id: String,
    val arabicLabel: String,
    val englishLabel: String
) {
    SILENT("silent", "صامت (إيقاف)", "Silent (Off)"),
    SOFT_CLASSIC("soft_classic", "ناعم كلاسيكي", "Soft Classic"),
    MECHANICAL_THOCK("mechanical_thock", "ميكانيكي ناعم (Thock)", "Mechanical Thock"),
    MECHANICAL_CLICKY("mechanical_clicky", "ميكانيكي كليكي", "Mechanical Clicky"),
    TYPEWRITER("typewriter", "آلة كاتبة كلاسيكية", "Vintage Typewriter"),
    WATER_DROP("water_drop", "قطرة ماء", "Water Drop"),
    WARM_WOOD("warm_wood", "نقرة خشبية هادئة", "Warm Wood");

    companion object {
        fun fromId(id: String): KeyboardSoundProfile =
            entries.firstOrNull { it.id == id } ?: SILENT
    }
}

enum class SpacebarSwipeMode(
    val id: String,
    val arabicLabel: String,
    val englishLabel: String
) {
    DUAL_SMART(
        id = "dual_smart",
        arabicLabel = "سحب سريع: لغة | ضغط مطوّل: مؤشر",
        englishLabel = "Fast Swipe: Language | Hold: Cursor"
    ),
    CURSOR_MOVE(
        id = "cursor_move",
        arabicLabel = "تحريك المؤشر (Cursor)",
        englishLabel = "Cursor Scrubbing"
    ),
    SWITCH_LANGUAGE_ONLY(
        id = "switch_language_only",
        arabicLabel = "تبديل اللغة فقط (AR ↔ EN)",
        englishLabel = "Language Switch Only"
    );

    companion object {
        fun fromId(id: String): SpacebarSwipeMode = when (id) {
            "switch_language", DUAL_SMART.id -> DUAL_SMART
            CURSOR_MOVE.id -> CURSOR_MOVE
            SWITCH_LANGUAGE_ONLY.id -> SWITCH_LANGUAGE_ONLY
            else -> DUAL_SMART
        }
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
    val conversionMode: ConversionMode = ConversionMode.AUTO,
    val unfilteredSlangMode: Boolean = true,
    val showQuickDialectBar: Boolean = false,
    val showBottomSystemStrip: Boolean = false,
    val showKeyPressPopup: Boolean = false,
    val autoCorrectOnSpace: Boolean = false,
    val personalLearningEnabled: Boolean = true,
    val smartEmojiSuggestionsEnabled: Boolean = true,
    val smartSentenceCompleteEnabled: Boolean = true,
    val spacebarSwipeMode: SpacebarSwipeMode = SpacebarSwipeMode.DUAL_SMART,
    val longPressDelayMs: Int = DEFAULT_LONG_PRESS_DELAY_MS,
    val soundProfile: KeyboardSoundProfile = KeyboardSoundProfile.SILENT,
    val soundVolume: Float = 0.65f,
    val respectSilentRinger: Boolean = true,
    val touchHeatmapJson: String = "",
    val rerankerWeightsJson: String = "",
    val modelPresetId: String = ModelPreset.GEMINI_3_5_FLASH_LITE.id,
    val customModelId: String = "",
    val heliumThinkingLevel: String = ThinkingLevel.MINIMAL.apiValue,
    val themeId: KeyboardThemeId = KeyboardThemeId.DARK_SLATE_GBOARD,
    val useDynamicColor: Boolean = false,
    val showKeyBorders: Boolean = false,
    val showNumbersRow: Boolean = false,
    val keyRowHeightDp: Int = 64,
    val bottomSafeSpacingDp: Int = 14,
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
        const val MIN_ROW_HEIGHT_DP = 48
        const val MAX_ROW_HEIGHT_DP = 76
        const val DEFAULT_ROW_HEIGHT_DP = 64
        const val MIN_LONG_PRESS_DELAY_MS = 150
        const val MAX_LONG_PRESS_DELAY_MS = 400
        const val DEFAULT_LONG_PRESS_DELAY_MS = 200
        const val MAX_RECENT_EMOJIS = 48

        val defaultRecentEmojis: List<String> = listOf(
            "😂", "❤️", "😭", "🫂", "🤗", "🔥", "😍", "👍", "🙏", "✨", "🥺", "😊"
        )
    }
}

