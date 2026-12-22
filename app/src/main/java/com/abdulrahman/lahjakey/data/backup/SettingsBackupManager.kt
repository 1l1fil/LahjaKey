package com.abdulrahman.lahjakey.data.backup

import com.abdulrahman.lahjakey.data.local.ConversionCacheDao
import com.abdulrahman.lahjakey.data.local.ConversionCacheEntity
import com.abdulrahman.lahjakey.data.local.TextShortcutDao
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.AppLanguage
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId
import com.abdulrahman.lahjakey.data.preferences.OneHandedMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferencesRepository
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.util.CacheKeyNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LahjaBackupPayload(
    val schemaVersion: Int = 1,
    val appLanguage: String = "ar",
    val selectedDialectId: String = "iraqi",
    val selectedToneId: String = "natural",
    val pinnedDialectIds: List<String> = emptyList(),
    val autoDiacritics: Boolean = false,
    val showBeforeAfterPreview: Boolean = true,
    val modelPresetId: String = "gemini_3_5_flash_lite",
    val customModelId: String = "",
    val heliumThinkingLevel: String = "minimal",
    val themeId: String = "obsidian_amoled",
    val useDynamicColor: Boolean = false,
    val showKeyBorders: Boolean = true,
    val showNumbersRow: Boolean = true,
    val keyboardHeightScale: Float = 1.0f,
    val bottomSafeSpacingDp: Int = 8,
    val hapticStrengthMs: Int = 18,
    val keyClickSound: Boolean = false,
    val oneHandedMode: String = "off",
    val tabletSplitKeyboard: Boolean = true,
    val shortcuts: List<BackupShortcut> = emptyList(),
    val favorites: List<BackupFavorite> = emptyList()
)

@Serializable
data class BackupShortcut(
    val trigger: String,
    val expansion: String,
    val label: String = ""
)

@Serializable
data class BackupFavorite(
    val sourceText: String,
    val convertedText: String,
    val dialectId: String,
    val toneId: String,
    val autoDiacritics: Boolean = false
)

class SettingsBackupManager(
    private val prefsRepo: UserPreferencesRepository,
    private val shortcutDao: TextShortcutDao,
    private val cacheDao: ConversionCacheDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Exports preferences, pinned dialects, shortcuts, and favorites — NEVER includes API keys. */
    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val prefs = prefsRepo.current()
        val shortcuts = shortcutDao.getAll().map {
            BackupShortcut(trigger = it.trigger, expansion = it.expansion, label = it.label)
        }
        val favorites = cacheDao.getFavorites().map {
            BackupFavorite(
                sourceText = it.sourceText,
                convertedText = it.convertedText,
                dialectId = it.dialectId,
                toneId = it.toneId,
                autoDiacritics = it.autoDiacritics
            )
        }
        val payload = LahjaBackupPayload(
            appLanguage = prefs.appLanguage.code,
            selectedDialectId = prefs.selectedDialectId,
            selectedToneId = prefs.selectedToneId,
            pinnedDialectIds = prefs.pinnedDialectIds,
            autoDiacritics = prefs.autoDiacritics,
            showBeforeAfterPreview = prefs.showBeforeAfterPreview,
            modelPresetId = prefs.modelPresetId,
            customModelId = prefs.customModelId,
            heliumThinkingLevel = prefs.heliumThinkingLevel,
            themeId = prefs.themeId.id,
            useDynamicColor = prefs.useDynamicColor,
            showKeyBorders = prefs.showKeyBorders,
            showNumbersRow = prefs.showNumbersRow,
            keyboardHeightScale = prefs.keyboardHeightScale,
            bottomSafeSpacingDp = prefs.bottomSafeSpacingDp,
            hapticStrengthMs = prefs.hapticStrengthMs,
            keyClickSound = prefs.keyClickSound,
            oneHandedMode = prefs.oneHandedMode.id,
            tabletSplitKeyboard = prefs.tabletSplitKeyboard,
            shortcuts = shortcuts,
            favorites = favorites
        )
        json.encodeToString(payload)
    }

    suspend fun importFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.decodeFromString<LahjaBackupPayload>(rawJson.trim())
            require(payload.schemaVersion in 1..2) { "Unsupported backup schema version" }

            prefsRepo.setAppLanguage(AppLanguage.fromCode(payload.appLanguage))
            prefsRepo.setSelectedDialect(ArabicDialect.fromId(payload.selectedDialectId))
            prefsRepo.setSelectedTone(ToneModifier.fromId(payload.selectedToneId))
            if (payload.pinnedDialectIds.isNotEmpty()) {
                val valid = ArabicDialect.entries.map { it.id }.toSet()
                val filtered = payload.pinnedDialectIds.filter { it in valid }
                if (filtered.isNotEmpty()) prefsRepo.setPinnedDialects(filtered)
            }
            prefsRepo.setAutoDiacritics(payload.autoDiacritics)
            prefsRepo.setShowBeforeAfterPreview(payload.showBeforeAfterPreview)
            prefsRepo.setModelConfig(
                preset = ModelPreset.fromId(payload.modelPresetId),
                customModelId = payload.customModelId,
                thinkingLevel = ThinkingLevel.fromApiValue(payload.heliumThinkingLevel)
            )
            prefsRepo.setThemeId(KeyboardThemeId.fromId(payload.themeId))
            prefsRepo.setDynamicColor(payload.useDynamicColor)
            prefsRepo.setShowKeyBorders(payload.showKeyBorders)
            prefsRepo.setShowNumbersRow(payload.showNumbersRow)
            prefsRepo.setKeyboardHeightScale(payload.keyboardHeightScale)
            prefsRepo.setBottomSafeSpacingDp(payload.bottomSafeSpacingDp)
            prefsRepo.setHapticStrengthMs(payload.hapticStrengthMs)
            prefsRepo.setKeyClickSound(payload.keyClickSound)
            prefsRepo.setOneHandedMode(OneHandedMode.fromId(payload.oneHandedMode))
            prefsRepo.setTabletSplitKeyboard(payload.tabletSplitKeyboard)

            var importedItems = 0
            val now = System.currentTimeMillis()
            for (shortcut in payload.shortcuts) {
                if (shortcut.trigger.isNotBlank() && shortcut.expansion.isNotBlank()) {
                    shortcutDao.upsert(
                        TextShortcutEntity(
                            trigger = shortcut.trigger.trim(),
                            expansion = shortcut.expansion,
                            label = shortcut.label.trim(),
                            createdAtMs = now
                        )
                    )
                    importedItems++
                }
            }
            for (fav in payload.favorites) {
                if (fav.sourceText.isNotBlank() && fav.convertedText.isNotBlank()) {
                    val key = CacheKeyNormalizer.buildCacheKey(
                        sourceText = fav.sourceText,
                        dialectId = fav.dialectId,
                        toneId = fav.toneId,
                        actionType = SmartActionType.CONVERT_DIALECT,
                        autoDiacritics = fav.autoDiacritics
                    )
                    cacheDao.upsert(
                        ConversionCacheEntity(
                            cacheKey = key,
                            sourceText = fav.sourceText,
                            convertedText = fav.convertedText,
                            dialectId = fav.dialectId,
                            toneId = fav.toneId,
                            actionType = SmartActionType.CONVERT_DIALECT.id,
                            autoDiacritics = fav.autoDiacritics,
                            isFavorite = true,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                    importedItems++
                }
            }
            importedItems
        }
    }
}
