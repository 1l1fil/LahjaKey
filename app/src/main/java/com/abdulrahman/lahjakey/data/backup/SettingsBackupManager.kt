package com.abdulrahman.lahjakey.data.backup

import com.abdulrahman.lahjakey.data.local.ConversionCacheDao
import com.abdulrahman.lahjakey.data.local.ConversionCacheEntity
import com.abdulrahman.lahjakey.data.local.CustomLexiconDao
import com.abdulrahman.lahjakey.data.local.CustomLexiconEntity
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionDao
import com.abdulrahman.lahjakey.data.local.LearnedCorrectionEntity
import com.abdulrahman.lahjakey.data.local.LearnedWordDao
import com.abdulrahman.lahjakey.data.local.LearnedWordEntity
import com.abdulrahman.lahjakey.data.local.TextShortcutDao
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.AppLanguage
import com.abdulrahman.lahjakey.data.preferences.ConversionMode
import com.abdulrahman.lahjakey.data.preferences.KeyboardSoundProfile
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId
import com.abdulrahman.lahjakey.data.preferences.OneHandedMode
import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferencesRepository
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.offline.model.CustomLexiconExportFile
import com.abdulrahman.lahjakey.domain.offline.model.CustomLexiconRule
import com.abdulrahman.lahjakey.domain.util.CacheKeyNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LahjaBackupPayload(
    val schemaVersion: Int = 4,
    val appLanguage: String = "ar",
    val selectedDialectId: String = "iraqi",
    val selectedToneId: String = "natural",
    val pinnedDialectIds: List<String> = emptyList(),
    val autoDiacritics: Boolean = false,
    val showBeforeAfterPreview: Boolean = true,
    val conversionMode: String = "auto",
    val unfilteredSlangMode: Boolean = true,
    val showQuickDialectBar: Boolean = false,
    val showBottomSystemStrip: Boolean = false,
    val showKeyPressPopup: Boolean = false,
    val autoCorrectOnSpace: Boolean = false,
    val personalLearningEnabled: Boolean = true,
    val smartEmojiSuggestionsEnabled: Boolean = true,
    val smartSentenceCompleteEnabled: Boolean = true,
    val spacebarSwipeMode: String = "dual_smart",
    val longPressDelayMs: Int = 200,
    val soundProfile: String = "silent",
    val soundVolume: Float = 0.65f,
    val respectSilentRinger: Boolean = true,
    val modelPresetId: String = "gemini_3_5_flash_lite",
    val customModelId: String = "",
    val heliumThinkingLevel: String = "minimal",
    val themeId: String = "dark_slate_gboard",
    val useDynamicColor: Boolean = false,
    val showKeyBorders: Boolean = false,
    val showNumbersRow: Boolean = false,
    val keyRowHeightDp: Int = 64,
    val bottomSafeSpacingDp: Int = 14,
    val hapticStrengthMs: Int = 18,
    val keyClickSound: Boolean = false,
    val oneHandedMode: String = "off",
    val tabletSplitKeyboard: Boolean = true,
    val shortcuts: List<BackupShortcut> = emptyList(),
    val favorites: List<BackupFavorite> = emptyList(),
    val customLexicon: List<CustomLexiconRule> = emptyList(),
    val learnedWords: List<BackupLearnedWord> = emptyList(),
    val learnedCorrections: List<BackupLearnedCorrection> = emptyList()
)

@Serializable
data class BackupLearnedWord(
    val word: String,
    val language: String,
    val useCount: Int = 1
)

@Serializable
data class BackupLearnedCorrection(
    val typoNormalized: String,
    val correctedWord: String,
    val useCount: Int = 1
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
    private val cacheDao: ConversionCacheDao,
    private val customLexiconDao: CustomLexiconDao,
    private val learnedWordDao: LearnedWordDao? = null,
    private val learnedCorrectionDao: LearnedCorrectionDao? = null
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Exports preferences, pinned dialects, shortcuts, favorites, custom lexicon, and personal dictionary — NEVER includes API keys. */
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
        val lexicon = customLexiconDao.getAll().map {
            CustomLexiconRule(
                conceptKey = it.conceptKey,
                sourceText = it.sourceText,
                targetDialect = it.targetDialect,
                replacement = it.replacement,
                category = it.category,
                priority = it.priority,
                isAdultOrSlang = it.isAdultOrSlang
            )
        }
        val learnedWords = learnedWordDao?.getAll()
            ?.filter { it.isConfirmed }
            ?.map { BackupLearnedWord(word = it.word, language = it.language, useCount = it.useCount) }
            .orEmpty()
        val learnedCorrections = learnedCorrectionDao?.getAll()
            ?.map {
                BackupLearnedCorrection(
                    typoNormalized = it.typoNormalized,
                    correctedWord = it.correctedWord,
                    useCount = it.useCount
                )
            }
            .orEmpty()
        val payload = LahjaBackupPayload(
            appLanguage = prefs.appLanguage.code,
            selectedDialectId = prefs.selectedDialectId,
            selectedToneId = prefs.selectedToneId,
            pinnedDialectIds = prefs.pinnedDialectIds,
            autoDiacritics = prefs.autoDiacritics,
            showBeforeAfterPreview = prefs.showBeforeAfterPreview,
            conversionMode = prefs.conversionMode.id,
            unfilteredSlangMode = prefs.unfilteredSlangMode,
            showQuickDialectBar = prefs.showQuickDialectBar,
            showBottomSystemStrip = prefs.showBottomSystemStrip,
            showKeyPressPopup = prefs.showKeyPressPopup,
            autoCorrectOnSpace = prefs.autoCorrectOnSpace,
            personalLearningEnabled = prefs.personalLearningEnabled,
            smartEmojiSuggestionsEnabled = prefs.smartEmojiSuggestionsEnabled,
            smartSentenceCompleteEnabled = prefs.smartSentenceCompleteEnabled,
            spacebarSwipeMode = prefs.spacebarSwipeMode.id,
            longPressDelayMs = prefs.longPressDelayMs,
            soundProfile = prefs.soundProfile.id,
            soundVolume = prefs.soundVolume,
            respectSilentRinger = prefs.respectSilentRinger,
            modelPresetId = prefs.modelPresetId,
            customModelId = prefs.customModelId,
            heliumThinkingLevel = prefs.heliumThinkingLevel,
            themeId = prefs.themeId.id,
            useDynamicColor = prefs.useDynamicColor,
            showKeyBorders = prefs.showKeyBorders,
            showNumbersRow = prefs.showNumbersRow,
            keyRowHeightDp = prefs.keyRowHeightDp,
            bottomSafeSpacingDp = prefs.bottomSafeSpacingDp,
            hapticStrengthMs = prefs.hapticStrengthMs,
            keyClickSound = prefs.keyClickSound,
            oneHandedMode = prefs.oneHandedMode.id,
            tabletSplitKeyboard = prefs.tabletSplitKeyboard,
            shortcuts = shortcuts,
            favorites = favorites,
            customLexicon = lexicon,
            learnedWords = learnedWords,
            learnedCorrections = learnedCorrections
        )
        json.encodeToString(payload)
    }

    suspend fun exportCustomLexiconJson(): String = withContext(Dispatchers.IO) {
        val entries = customLexiconDao.getAll().map {
            CustomLexiconRule(
                conceptKey = it.conceptKey,
                sourceText = it.sourceText,
                targetDialect = it.targetDialect,
                replacement = it.replacement,
                category = it.category,
                priority = it.priority,
                isAdultOrSlang = it.isAdultOrSlang
            )
        }
        json.encodeToString(CustomLexiconExportFile(entries = entries))
    }

    suspend fun importCustomLexiconJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val file = json.decodeFromString<CustomLexiconExportFile>(rawJson.trim())
            val now = System.currentTimeMillis()
            val entities = file.entries
                .filter { it.sourceText.isNotBlank() && it.replacement.isNotBlank() }
                .map {
                    CustomLexiconEntity(
                        conceptKey = it.conceptKey.trim(),
                        sourceText = it.sourceText.trim(),
                        targetDialect = it.targetDialect.trim().ifBlank { "*" },
                        replacement = it.replacement.trim(),
                        category = it.category.trim().ifBlank { "custom" },
                        priority = it.priority,
                        isAdultOrSlang = it.isAdultOrSlang,
                        updatedAtMs = now
                    )
                }
            if (entities.isNotEmpty()) {
                customLexiconDao.upsertAll(entities)
            }
            entities.size
        }
    }

    suspend fun importFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.decodeFromString<LahjaBackupPayload>(rawJson.trim())
            require(payload.schemaVersion in 1..4) { "Unsupported backup schema version" }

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
            prefsRepo.setConversionMode(ConversionMode.fromId(payload.conversionMode))
            prefsRepo.setUnfilteredSlangMode(payload.unfilteredSlangMode)
            prefsRepo.setShowQuickDialectBar(payload.showQuickDialectBar)
            prefsRepo.setShowBottomSystemStrip(payload.showBottomSystemStrip)
            prefsRepo.setShowKeyPressPopup(payload.showKeyPressPopup)
            prefsRepo.setAutoCorrectOnSpace(payload.autoCorrectOnSpace)
            prefsRepo.setPersonalLearningEnabled(payload.personalLearningEnabled)
            prefsRepo.setSmartEmojiSuggestionsEnabled(payload.smartEmojiSuggestionsEnabled)
            prefsRepo.setSmartSentenceCompleteEnabled(payload.smartSentenceCompleteEnabled)
            prefsRepo.setSpacebarSwipeMode(SpacebarSwipeMode.fromId(payload.spacebarSwipeMode))
            prefsRepo.setLongPressDelayMs(payload.longPressDelayMs)
            prefsRepo.setSoundProfile(KeyboardSoundProfile.fromId(payload.soundProfile))
            prefsRepo.setSoundVolume(payload.soundVolume)
            prefsRepo.setRespectSilentRinger(payload.respectSilentRinger)
            prefsRepo.setModelConfig(
                preset = ModelPreset.fromId(payload.modelPresetId),
                customModelId = payload.customModelId,
                thinkingLevel = ThinkingLevel.fromApiValue(payload.heliumThinkingLevel)
            )
            prefsRepo.setThemeId(KeyboardThemeId.fromId(payload.themeId))
            prefsRepo.setDynamicColor(payload.useDynamicColor)
            prefsRepo.setShowKeyBorders(payload.showKeyBorders)
            prefsRepo.setShowNumbersRow(payload.showNumbersRow)
            prefsRepo.setKeyRowHeightDp(payload.keyRowHeightDp)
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
            val lexEntities = payload.customLexicon
                .filter { it.sourceText.isNotBlank() && it.replacement.isNotBlank() }
                .map {
                    CustomLexiconEntity(
                        conceptKey = it.conceptKey.trim(),
                        sourceText = it.sourceText.trim(),
                        targetDialect = it.targetDialect.trim().ifBlank { "*" },
                        replacement = it.replacement.trim(),
                        category = it.category.trim().ifBlank { "custom" },
                        priority = it.priority,
                        isAdultOrSlang = it.isAdultOrSlang,
                        updatedAtMs = now
                    )
                }
            if (lexEntities.isNotEmpty()) {
                customLexiconDao.upsertAll(lexEntities)
                importedItems += lexEntities.size
            }
            if (learnedWordDao != null && payload.learnedWords.isNotEmpty()) {
                val wordEntities = payload.learnedWords
                    .filter { it.word.isNotBlank() }
                    .map {
                        LearnedWordEntity(
                            word = it.word.trim(),
                            normalizedWord = normalizeForBackup(it.word.trim()),
                            language = it.language.trim().ifBlank { "ar" },
                            useCount = it.useCount.coerceAtLeast(1),
                            pendingCount = 0,
                            isConfirmed = true,
                            lastUsedAt = now
                        )
                    }
                if (wordEntities.isNotEmpty()) {
                    learnedWordDao.upsertAll(wordEntities)
                    importedItems += wordEntities.size
                }
            }
            if (learnedCorrectionDao != null && payload.learnedCorrections.isNotEmpty()) {
                val corrEntities = payload.learnedCorrections
                    .filter { it.typoNormalized.isNotBlank() && it.correctedWord.isNotBlank() }
                    .map {
                        LearnedCorrectionEntity(
                            typoNormalized = normalizeForBackup(it.typoNormalized.trim()),
                            correctedWord = it.correctedWord.trim(),
                            useCount = it.useCount.coerceAtLeast(1),
                            lastUsedAt = now
                        )
                    }
                if (corrEntities.isNotEmpty()) {
                    learnedCorrectionDao.upsertAll(corrEntities)
                    importedItems += corrEntities.size
                }
            }
            importedItems
        }
    }

    private fun normalizeForBackup(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                '\u0640', in '\u064B'..'\u065F', '\u0670' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
