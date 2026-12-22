package com.abdulrahman.lahjakey.data.repository

import com.abdulrahman.lahjakey.ai.GeminiApiClient
import com.abdulrahman.lahjakey.ai.GeminiApiResult
import com.abdulrahman.lahjakey.ai.GeminiResponseParser
import com.abdulrahman.lahjakey.data.local.ConversionCacheDao
import com.abdulrahman.lahjakey.data.local.ConversionCacheEntity
import com.abdulrahman.lahjakey.data.local.CustomLexiconDao
import com.abdulrahman.lahjakey.data.preferences.ConversionMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferencesRepository
import com.abdulrahman.lahjakey.domain.model.AiErrorType
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ConnectionTestResult
import com.abdulrahman.lahjakey.domain.model.ConversionResult
import com.abdulrahman.lahjakey.domain.model.ResultSource
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.offline.LocalDialectEngine
import com.abdulrahman.lahjakey.domain.offline.OfflinePhrasebook
import com.abdulrahman.lahjakey.domain.offline.model.CustomLexiconRule
import com.abdulrahman.lahjakey.domain.prompt.PromptBuilder
import com.abdulrahman.lahjakey.domain.util.CacheKeyNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DialectConversionRepository(
    private val cacheDao: ConversionCacheDao,
    private val customLexiconDao: CustomLexiconDao,
    private val prefsRepo: UserPreferencesRepository,
    private val geminiClient: GeminiApiClient,
    private val localDialectEngine: LocalDialectEngine
) {

    suspend fun transform(
        sourceText: String,
        action: SmartActionType,
        dialect: ArabicDialect,
        tone: ToneModifier,
        autoDiacritics: Boolean,
        bypassCache: Boolean = false,
        allowCaching: Boolean = true,
        forceApiOnly: Boolean = false
    ): ConversionResult = withContext(Dispatchers.IO) {
        val cleanSource = sourceText.trim()
        if (cleanSource.isEmpty()) {
            return@withContext ConversionResult.Error(
                type = AiErrorType.BAD_REQUEST,
                arabicMessage = "اكتب نصاً أولاً ثم اضغط للتحويل.",
                englishMessage = "Type some text first to convert."
            )
        }

        val prefs = prefsRepo.current()
        val unfiltered = prefs.unfilteredSlangMode
        val mode = if (forceApiOnly) ConversionMode.API_ONLY else prefs.conversionMode

        val cacheKey = CacheKeyNormalizer.buildCacheKey(
            sourceText = cleanSource,
            dialectId = dialect.id,
            toneId = tone.id,
            actionType = action,
            autoDiacritics = autoDiacritics
        ) + if (unfiltered) "|u1" else "|u0"

        // 1. Check Room cache first for 0ms repeat conversions
        if (!bypassCache && allowCaching && action != SmartActionType.QUICK_REPLIES && mode != ConversionMode.LOCAL_ONLY) {
            val cached = cacheDao.findByKey(cacheKey)
            if (cached != null) {
                cacheDao.recordHit(cacheKey, System.currentTimeMillis())
                prefsRepo.recordCacheHit()
                return@withContext ConversionResult.Success(
                    text = cached.convertedText,
                    source = ResultSource.CACHE,
                    latencyMs = 0L,
                    approxTokens = 0
                )
            }
        }

        // Load user-editable custom lexicon overrides for this dialect
        val customEntities = runCatching { customLexiconDao.getForDialect(dialect.id) }.getOrDefault(emptyList())
        val customRules = customEntities.map {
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

        // 2. Local-only instant mode
        if (mode == ConversionMode.LOCAL_ONLY && action == SmartActionType.CONVERT_DIALECT) {
            return@withContext runLocalEngine(cleanSource, dialect, unfiltered, customRules, usedApiFallback = false)
        }

        // 3. API call (with automatic silent fallback to LocalDialectEngine in AUTO mode)
        val apiKey = prefsRepo.readDecryptedApiKey()
        if (apiKey.isBlank()) {
            return@withContext if (mode == ConversionMode.AUTO && action == SmartActionType.CONVERT_DIALECT) {
                runLocalEngine(cleanSource, dialect, unfiltered, customRules, usedApiFallback = true)
            } else {
                ConversionResult.Error(
                    type = AiErrorType.MISSING_API_KEY,
                    arabicMessage = "أضف مفتاح Gemini API في الإعدادات (أو فعّل الوضع المحلي).",
                    englishMessage = "Add your Gemini API key in Settings (or switch to Local Only)."
                )
            }
        }

        val glossaryHints = customRules
            .filter { unfiltered || !it.isAdultOrSlang }
            .map { it.sourceText to it.replacement }

        val payload = PromptBuilder.build(
            text = cleanSource,
            action = action,
            dialect = dialect,
            tone = tone,
            autoDiacritics = autoDiacritics,
            unfilteredSlangMode = unfiltered,
            customGlossaryHints = glossaryHints
        )

        val apiResult = geminiClient.generateContent(
            apiKey = apiKey,
            modelId = prefs.resolvedModelId,
            payload = payload,
            thinkingLevel = prefs.thinkingLevel,
            unfilteredSlangMode = unfiltered
        )

        when (apiResult) {
            is GeminiApiResult.Success -> {
                prefsRepo.recordApiUsage(apiResult.approxTokens)
                if (action == SmartActionType.QUICK_REPLIES) {
                    val replies = GeminiResponseParser.parseQuickReplies(apiResult.text)
                    if (replies.isEmpty()) {
                        return@withContext ConversionResult.Error(
                            type = AiErrorType.EMPTY_RESPONSE,
                            arabicMessage = "تعذّر توليد ردود مناسبة. حاول مرة أخرى.",
                            englishMessage = "Could not generate reply suggestions. Try again."
                        )
                    }
                    ConversionResult.QuickRepliesSuccess(
                        replies = replies,
                        latencyMs = apiResult.latencyMs,
                        approxTokens = apiResult.approxTokens
                    )
                } else {
                    if (allowCaching) {
                        val now = System.currentTimeMillis()
                        val existing = cacheDao.findByKey(cacheKey)
                        cacheDao.upsert(
                            ConversionCacheEntity(
                                cacheKey = cacheKey,
                                sourceText = cleanSource,
                                convertedText = apiResult.text,
                                dialectId = dialect.id,
                                toneId = tone.id,
                                actionType = action.id,
                                autoDiacritics = autoDiacritics,
                                isFavorite = existing?.isFavorite ?: false,
                                hitCount = existing?.hitCount ?: 0,
                                createdAtMs = existing?.createdAtMs ?: now,
                                updatedAtMs = now
                            )
                        )
                        cacheDao.pruneNonFavorites(500)
                    }
                    ConversionResult.Success(
                        text = apiResult.text,
                        source = ResultSource.API,
                        latencyMs = apiResult.latencyMs,
                        approxTokens = apiResult.approxTokens
                    )
                }
            }

            is GeminiApiResult.Error -> {
                // In AUTO mode, ANY failure (safety block, offline, timeout, quota, HTTP error) silently falls back locally
                if (mode == ConversionMode.AUTO && action == SmartActionType.CONVERT_DIALECT) {
                    return@withContext runLocalEngine(cleanSource, dialect, unfiltered, customRules, usedApiFallback = true)
                }
                ConversionResult.Error(
                    type = apiResult.type,
                    arabicMessage = apiResult.arabicMessage,
                    englishMessage = apiResult.englishMessage
                )
            }
        }
    }

    private fun runLocalEngine(
        cleanSource: String,
        dialect: ArabicDialect,
        unfiltered: Boolean,
        customRules: List<CustomLexiconRule>,
        usedApiFallback: Boolean
    ): ConversionResult.Success {
        val localOut = localDialectEngine.convert(
            sourceText = cleanSource,
            targetDialect = dialect,
            unfilteredSlangMode = unfiltered,
            customRules = customRules
        )
        val finalText = if (localOut.replacementsCount > 0) {
            localOut.text
        } else {
            OfflinePhrasebook.lookup(cleanSource, dialect) ?: localOut.text
        }
        return ConversionResult.Success(
            text = finalText,
            source = ResultSource.LOCAL_ENGINE,
            latencyMs = 0L,
            approxTokens = 0,
            usedApiFallback = usedApiFallback
        )
    }

    suspend fun saveFavorite(
        sourceText: String,
        convertedText: String,
        dialect: ArabicDialect,
        tone: ToneModifier,
        autoDiacritics: Boolean
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val key = CacheKeyNormalizer.buildCacheKey(
            sourceText = sourceText,
            dialectId = dialect.id,
            toneId = tone.id,
            actionType = SmartActionType.CONVERT_DIALECT,
            autoDiacritics = autoDiacritics
        )
        val existing = cacheDao.findByKey(key)
        cacheDao.upsert(
            ConversionCacheEntity(
                cacheKey = key,
                sourceText = sourceText.trim(),
                convertedText = convertedText.trim(),
                dialectId = dialect.id,
                toneId = tone.id,
                actionType = SmartActionType.CONVERT_DIALECT.id,
                autoDiacritics = autoDiacritics,
                isFavorite = true,
                hitCount = existing?.hitCount ?: 0,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        )
    }

    suspend fun testConnection(apiKeyOverride: String? = null): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val prefs = prefsRepo.current()
            val key = apiKeyOverride?.trim() ?: prefsRepo.readDecryptedApiKey()
            geminiClient.testConnection(
                apiKey = key,
                modelId = prefs.resolvedModelId,
                thinkingLevel = prefs.thinkingLevel
            )
        }
}
