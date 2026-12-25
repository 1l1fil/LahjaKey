package com.abdulrahman.lahjakey.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.security.ApiKeyCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val Context.lahjaDataStore: DataStore<Preferences> by preferencesDataStore(name = "lahjakey_prefs")

class UserPreferencesRepository(
    private val context: Context,
    private val cryptoManager: ApiKeyCryptoManager
) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SELECTED_DIALECT = stringPreferencesKey("selected_dialect")
        val SELECTED_TONE = stringPreferencesKey("selected_tone")
        val PINNED_DIALECTS = stringPreferencesKey("pinned_dialects")
        val AUTO_DIACRITICS = booleanPreferencesKey("auto_diacritics")
        val SHOW_PREVIEW = booleanPreferencesKey("show_before_after_preview")
        val CONVERSION_MODE = stringPreferencesKey("conversion_mode")
        val UNFILTERED_SLANG = booleanPreferencesKey("unfiltered_slang_mode")
        val SHOW_QUICK_DIALECT_BAR = booleanPreferencesKey("show_quick_dialect_bar")
        val SHOW_BOTTOM_SYSTEM_STRIP = booleanPreferencesKey("show_bottom_system_strip")
        val SHOW_KEY_PRESS_POPUP = booleanPreferencesKey("show_key_press_popup_v3")
        val AUTO_CORRECT_ON_SPACE = booleanPreferencesKey("auto_correct_on_space")
        val PERSONAL_LEARNING_ENABLED = booleanPreferencesKey("personal_learning_enabled")
        val SMART_EMOJI_SUGGESTIONS = booleanPreferencesKey("smart_emoji_suggestions_enabled")
        val SMART_SENTENCE_COMPLETE = booleanPreferencesKey("smart_sentence_complete_enabled")
        val SPACEBAR_SWIPE_MODE = stringPreferencesKey("spacebar_swipe_mode_v3")
        val LONG_PRESS_DELAY_MS = intPreferencesKey("long_press_delay_ms")
        val SOUND_PROFILE = stringPreferencesKey("sound_profile")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val RESPECT_SILENT_RINGER = booleanPreferencesKey("respect_silent_ringer")
        val TOUCH_HEATMAP_JSON = stringPreferencesKey("touch_heatmap_json")
        val RERANKER_WEIGHTS_JSON = stringPreferencesKey("reranker_weights_json")
        val MODEL_PRESET = stringPreferencesKey("model_preset")
        val CUSTOM_MODEL_ID = stringPreferencesKey("custom_model_id")
        val HELIUM_THINKING = stringPreferencesKey("helium_thinking_level")
        val THEME_ID = stringPreferencesKey("theme_id")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_BORDERS = booleanPreferencesKey("key_borders")
        val NUMBERS_ROW = booleanPreferencesKey("numbers_row")
        val KEY_ROW_HEIGHT_DP = intPreferencesKey("key_row_height_dp")
        val BOTTOM_SAFE_DP = intPreferencesKey("bottom_safe_spacing_dp")
        val HAPTIC_MS = intPreferencesKey("haptic_strength_ms")
        val CLICK_SOUND = booleanPreferencesKey("key_click_sound")
        val ONE_HANDED = stringPreferencesKey("one_handed_mode")
        val TABLET_SPLIT = booleanPreferencesKey("tablet_split_keyboard")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_api_key_v1")
        val REQUESTS_TODAY = intPreferencesKey("requests_today")
        val STATS_DATE_ISO = stringPreferencesKey("stats_date_iso")
        val CACHE_HITS_TOTAL = intPreferencesKey("cache_hits_total")
        val APPROX_TOKENS = longPreferencesKey("approx_tokens_used")
    }

    val preferencesFlow: Flow<UserPreferences> = context.lahjaDataStore.data.map { prefs ->
        val today = LocalDate.now().toString()
        val storedDate = prefs[Keys.STATS_DATE_ISO].orEmpty()
        val requestsToday = if (storedDate == today) prefs[Keys.REQUESTS_TODAY] ?: 0 else 0

        val pinnedRaw = prefs[Keys.PINNED_DIALECTS]
        val pinnedList = if (pinnedRaw.isNullOrBlank()) {
            ArabicDialect.defaultPinnedIds
        } else {
            val validIds = ArabicDialect.entries.map { it.id }.toSet()
            pinnedRaw.split(",").map { it.trim() }.filter { it in validIds }.distinct()
                .ifEmpty { ArabicDialect.defaultPinnedIds }
        }

        val recentRaw = prefs[Keys.RECENT_EMOJIS]
        val recentEmojis = if (recentRaw.isNullOrBlank()) {
            UserPreferences.defaultRecentEmojis
        } else {
            recentRaw.split("\u001F").filter { it.isNotEmpty() }.take(UserPreferences.MAX_RECENT_EMOJIS)
                .ifEmpty { UserPreferences.defaultRecentEmojis }
        }

        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.ARABIC.code),
            selectedDialectId = prefs[Keys.SELECTED_DIALECT] ?: ArabicDialect.IRAQI.id,
            selectedToneId = prefs[Keys.SELECTED_TONE] ?: ToneModifier.NATURAL.id,
            pinnedDialectIds = pinnedList,
            autoDiacritics = prefs[Keys.AUTO_DIACRITICS] ?: false,
            showBeforeAfterPreview = prefs[Keys.SHOW_PREVIEW] ?: true,
            conversionMode = ConversionMode.fromId(prefs[Keys.CONVERSION_MODE] ?: ConversionMode.AUTO.id),
            unfilteredSlangMode = prefs[Keys.UNFILTERED_SLANG] ?: true,
            showQuickDialectBar = prefs[Keys.SHOW_QUICK_DIALECT_BAR] ?: false,
            showBottomSystemStrip = prefs[Keys.SHOW_BOTTOM_SYSTEM_STRIP] ?: false,
            showKeyPressPopup = prefs[Keys.SHOW_KEY_PRESS_POPUP] ?: false,
            autoCorrectOnSpace = prefs[Keys.AUTO_CORRECT_ON_SPACE] ?: false,
            personalLearningEnabled = prefs[Keys.PERSONAL_LEARNING_ENABLED] ?: true,
            smartEmojiSuggestionsEnabled = prefs[Keys.SMART_EMOJI_SUGGESTIONS] ?: true,
            smartSentenceCompleteEnabled = prefs[Keys.SMART_SENTENCE_COMPLETE] ?: true,
            spacebarSwipeMode = SpacebarSwipeMode.fromId(
                prefs[Keys.SPACEBAR_SWIPE_MODE] ?: SpacebarSwipeMode.DUAL_SMART.id
            ),
            longPressDelayMs = (prefs[Keys.LONG_PRESS_DELAY_MS] ?: UserPreferences.DEFAULT_LONG_PRESS_DELAY_MS)
                .coerceIn(UserPreferences.MIN_LONG_PRESS_DELAY_MS, UserPreferences.MAX_LONG_PRESS_DELAY_MS),
            soundProfile = KeyboardSoundProfile.fromId(
                prefs[Keys.SOUND_PROFILE] ?: KeyboardSoundProfile.SILENT.id
            ),
            soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.65f).coerceIn(0.10f, 1.0f),
            respectSilentRinger = prefs[Keys.RESPECT_SILENT_RINGER] ?: true,
            touchHeatmapJson = prefs[Keys.TOUCH_HEATMAP_JSON].orEmpty(),
            rerankerWeightsJson = prefs[Keys.RERANKER_WEIGHTS_JSON].orEmpty(),
            modelPresetId = prefs[Keys.MODEL_PRESET] ?: ModelPreset.GEMINI_3_5_FLASH_LITE.id,
            customModelId = prefs[Keys.CUSTOM_MODEL_ID].orEmpty(),
            heliumThinkingLevel = prefs[Keys.HELIUM_THINKING] ?: ThinkingLevel.MINIMAL.apiValue,
            themeId = KeyboardThemeId.fromId(prefs[Keys.THEME_ID] ?: KeyboardThemeId.DARK_SLATE_GBOARD.id),
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            showKeyBorders = prefs[Keys.KEY_BORDERS] ?: false,
            showNumbersRow = prefs[Keys.NUMBERS_ROW] ?: false,
            keyRowHeightDp = (prefs[Keys.KEY_ROW_HEIGHT_DP] ?: UserPreferences.DEFAULT_ROW_HEIGHT_DP)
                .coerceIn(UserPreferences.MIN_ROW_HEIGHT_DP, UserPreferences.MAX_ROW_HEIGHT_DP),
            bottomSafeSpacingDp = (prefs[Keys.BOTTOM_SAFE_DP] ?: 14).coerceIn(0, 36),
            hapticStrengthMs = (prefs[Keys.HAPTIC_MS] ?: 18).coerceIn(0, 50),
            keyClickSound = prefs[Keys.CLICK_SOUND] ?: false,
            oneHandedMode = OneHandedMode.fromId(prefs[Keys.ONE_HANDED] ?: OneHandedMode.OFF.id),
            tabletSplitKeyboard = prefs[Keys.TABLET_SPLIT] ?: true,
            recentEmojis = recentEmojis,
            hasApiKey = !prefs[Keys.ENCRYPTED_API_KEY].isNullOrBlank(),
            requestsToday = requestsToday,
            statsDateIso = storedDate,
            cacheHitsTotal = prefs[Keys.CACHE_HITS_TOTAL] ?: 0,
            approxTokensUsed = prefs[Keys.APPROX_TOKENS] ?: 0L
        )
    }

    suspend fun current(): UserPreferences = preferencesFlow.first()

    suspend fun saveApiKey(plainKey: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = plainKey.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
            return@withContext true
        }
        val encrypted = runCatching { cryptoManager.encrypt(trimmed) }.getOrNull() ?: return@withContext false
        context.lahjaDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_API_KEY] = encrypted
        }
        true
    }

    suspend fun readDecryptedApiKey(): String = withContext(Dispatchers.IO) {
        val encrypted = context.lahjaDataStore.data.first()[Keys.ENCRYPTED_API_KEY].orEmpty()
        if (encrypted.isBlank()) return@withContext ""
        cryptoManager.decrypt(encrypted).orEmpty()
    }

    suspend fun clearApiKey() = withContext(Dispatchers.IO) {
        context.lahjaDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_API_KEY)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = edit { it[Keys.ONBOARDING_DONE] = completed }
    suspend fun setAppLanguage(language: AppLanguage) = edit { it[Keys.APP_LANGUAGE] = language.code }
    suspend fun setSelectedDialect(dialect: ArabicDialect) = edit { it[Keys.SELECTED_DIALECT] = dialect.id }
    suspend fun setSelectedTone(tone: ToneModifier) = edit { it[Keys.SELECTED_TONE] = tone.id }
    suspend fun setPinnedDialects(ids: List<String>) = edit {
        it[Keys.PINNED_DIALECTS] = ids.distinct().joinToString(",")
    }
    suspend fun setAutoDiacritics(enabled: Boolean) = edit { it[Keys.AUTO_DIACRITICS] = enabled }
    suspend fun setShowBeforeAfterPreview(enabled: Boolean) = edit { it[Keys.SHOW_PREVIEW] = enabled }
    suspend fun setConversionMode(mode: ConversionMode) = edit { it[Keys.CONVERSION_MODE] = mode.id }
    suspend fun setUnfilteredSlangMode(enabled: Boolean) = edit { it[Keys.UNFILTERED_SLANG] = enabled }
    suspend fun setShowQuickDialectBar(enabled: Boolean) = edit { it[Keys.SHOW_QUICK_DIALECT_BAR] = enabled }
    suspend fun setShowBottomSystemStrip(enabled: Boolean) = edit { it[Keys.SHOW_BOTTOM_SYSTEM_STRIP] = enabled }
    suspend fun setShowKeyPressPopup(enabled: Boolean) = edit { it[Keys.SHOW_KEY_PRESS_POPUP] = enabled }
    suspend fun setAutoCorrectOnSpace(enabled: Boolean) = edit { it[Keys.AUTO_CORRECT_ON_SPACE] = enabled }
    suspend fun setPersonalLearningEnabled(enabled: Boolean) = edit { it[Keys.PERSONAL_LEARNING_ENABLED] = enabled }
    suspend fun setSmartEmojiSuggestionsEnabled(enabled: Boolean) = edit { it[Keys.SMART_EMOJI_SUGGESTIONS] = enabled }
    suspend fun setSmartSentenceCompleteEnabled(enabled: Boolean) = edit { it[Keys.SMART_SENTENCE_COMPLETE] = enabled }
    suspend fun setSpacebarSwipeMode(mode: SpacebarSwipeMode) = edit { it[Keys.SPACEBAR_SWIPE_MODE] = mode.id }
    suspend fun setLongPressDelayMs(ms: Int) = edit {
        it[Keys.LONG_PRESS_DELAY_MS] = ms.coerceIn(UserPreferences.MIN_LONG_PRESS_DELAY_MS, UserPreferences.MAX_LONG_PRESS_DELAY_MS)
    }
    suspend fun setSoundProfile(profile: KeyboardSoundProfile) = edit {
        it[Keys.SOUND_PROFILE] = profile.id
        it[Keys.CLICK_SOUND] = profile != KeyboardSoundProfile.SILENT
    }
    suspend fun setSoundVolume(volume: Float) = edit {
        it[Keys.SOUND_VOLUME] = volume.coerceIn(0.10f, 1.0f)
    }
    suspend fun setRespectSilentRinger(respect: Boolean) = edit { it[Keys.RESPECT_SILENT_RINGER] = respect }
    suspend fun setTouchHeatmapJson(json: String) = edit { it[Keys.TOUCH_HEATMAP_JSON] = json }
    suspend fun setRerankerWeightsJson(json: String) = edit { it[Keys.RERANKER_WEIGHTS_JSON] = json }
    suspend fun setModelConfig(preset: ModelPreset, customModelId: String, thinkingLevel: ThinkingLevel) = edit {
        it[Keys.MODEL_PRESET] = preset.id
        it[Keys.CUSTOM_MODEL_ID] = customModelId.trim()
        it[Keys.HELIUM_THINKING] = thinkingLevel.apiValue
    }
    suspend fun setThemeId(themeId: KeyboardThemeId) = edit { it[Keys.THEME_ID] = themeId.id }
    suspend fun setDynamicColor(enabled: Boolean) = edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setShowKeyBorders(enabled: Boolean) = edit { it[Keys.KEY_BORDERS] = enabled }
    suspend fun setShowNumbersRow(enabled: Boolean) = edit { it[Keys.NUMBERS_ROW] = enabled }
    suspend fun setKeyRowHeightDp(dp: Int) = edit {
        it[Keys.KEY_ROW_HEIGHT_DP] = dp.coerceIn(UserPreferences.MIN_ROW_HEIGHT_DP, UserPreferences.MAX_ROW_HEIGHT_DP)
    }
    suspend fun setBottomSafeSpacingDp(dp: Int) = edit { it[Keys.BOTTOM_SAFE_DP] = dp.coerceIn(0, 36) }
    suspend fun setHapticStrengthMs(ms: Int) = edit { it[Keys.HAPTIC_MS] = ms.coerceIn(0, 50) }
    suspend fun setKeyClickSound(enabled: Boolean) = edit { it[Keys.CLICK_SOUND] = enabled }
    suspend fun setOneHandedMode(mode: OneHandedMode) = edit { it[Keys.ONE_HANDED] = mode.id }
    suspend fun setTabletSplitKeyboard(enabled: Boolean) = edit { it[Keys.TABLET_SPLIT] = enabled }

    suspend fun recordRecentEmoji(emoji: String) = edit { prefs ->
        val current = prefs[Keys.RECENT_EMOJIS]
            ?.split("\u001F")
            ?.filter { it.isNotEmpty() }
            ?: UserPreferences.defaultRecentEmojis
        val updated = (listOf(emoji) + current.filterNot { it == emoji }).take(UserPreferences.MAX_RECENT_EMOJIS)
        prefs[Keys.RECENT_EMOJIS] = updated.joinToString("\u001F")
    }

    suspend fun recordApiUsage(approxTokens: Int) = edit { prefs ->
        val today = LocalDate.now().toString()
        val storedDate = prefs[Keys.STATS_DATE_ISO].orEmpty()
        val baseCount = if (storedDate == today) prefs[Keys.REQUESTS_TODAY] ?: 0 else 0
        prefs[Keys.STATS_DATE_ISO] = today
        prefs[Keys.REQUESTS_TODAY] = baseCount + 1
        prefs[Keys.APPROX_TOKENS] = (prefs[Keys.APPROX_TOKENS] ?: 0L) + approxTokens.coerceAtLeast(0)
    }

    suspend fun recordCacheHit() = edit { prefs ->
        prefs[Keys.CACHE_HITS_TOTAL] = (prefs[Keys.CACHE_HITS_TOTAL] ?: 0) + 1
    }

    suspend fun resetUsageStats() = edit { prefs ->
        prefs[Keys.REQUESTS_TODAY] = 0
        prefs[Keys.STATS_DATE_ISO] = LocalDate.now().toString()
        prefs[Keys.CACHE_HITS_TOTAL] = 0
        prefs[Keys.APPROX_TOKENS] = 0L
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        withContext(Dispatchers.IO) {
            context.lahjaDataStore.edit(block)
        }
    }
}
