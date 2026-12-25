package com.abdulrahman.lahjakey

import android.content.Context
import com.abdulrahman.lahjakey.ai.GeminiApiClient
import com.abdulrahman.lahjakey.data.backup.SettingsBackupManager
import com.abdulrahman.lahjakey.data.local.LahjaDatabase
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.UserPreferencesRepository
import com.abdulrahman.lahjakey.data.repository.DialectConversionRepository
import com.abdulrahman.lahjakey.domain.localai.LocalAiCoordinator
import com.abdulrahman.lahjakey.domain.localai.OnDeviceContextLM
import com.abdulrahman.lahjakey.domain.localai.RoomContextLmStore
import com.abdulrahman.lahjakey.domain.localai.RoomEmojiAssociationStore
import com.abdulrahman.lahjakey.domain.localai.SemanticEmojiEngine
import com.abdulrahman.lahjakey.domain.offline.LocalDialectEngine
import com.abdulrahman.lahjakey.ime.audio.KeyboardSoundEngine
import com.abdulrahman.lahjakey.ime.emoji.EmojiRepository
import com.abdulrahman.lahjakey.ime.suggestion.FuzzySuggestionEngine
import com.abdulrahman.lahjakey.ime.suggestion.PersonalLearningManager
import com.abdulrahman.lahjakey.ime.suggestion.RoomPersonalLearningStore
import com.abdulrahman.lahjakey.security.ApiKeyCryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VoiceResultBus {
    private val _results = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val results: SharedFlow<String> = _results.asSharedFlow()

    fun emit(text: String) {
        if (text.isNotBlank()) {
            _results.tryEmit(text.trim())
        }
    }
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: LahjaDatabase = LahjaDatabase.create(appContext)
    val cryptoManager: ApiKeyCryptoManager = ApiKeyCryptoManager()
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(appContext, cryptoManager)
    val geminiApiClient: GeminiApiClient = GeminiApiClient()
    val localDialectEngine: LocalDialectEngine by lazy { LocalDialectEngine.loadFromAssets(appContext) }
    val emojiRepository: EmojiRepository = EmojiRepository(appContext)

    val contextLm: OnDeviceContextLM = OnDeviceContextLM(
        store = RoomContextLmStore(database.contextNgramDao(), database.topicContextDao())
    )
    val semanticEmojiEngine: SemanticEmojiEngine = SemanticEmojiEngine(
        store = RoomEmojiAssociationStore(database.learnedEmojiAssociationDao())
    )
    val localAiCoordinator: LocalAiCoordinator = LocalAiCoordinator(
        contextLm = contextLm,
        emojiEngine = semanticEmojiEngine
    )
    val fuzzySuggestionEngine: FuzzySuggestionEngine = FuzzySuggestionEngine(appContext, localAiCoordinator)
    val personalLearningManager: PersonalLearningManager = PersonalLearningManager(
        store = RoomPersonalLearningStore(
            learnedWordDao = database.learnedWordDao(),
            learnedCorrectionDao = database.learnedCorrectionDao(),
            bigramDao = database.bigramDao()
        ),
        suggestionEngine = fuzzySuggestionEngine
    )
    val keyboardSoundEngine: KeyboardSoundEngine = KeyboardSoundEngine(appContext, appScope)

    val conversionRepository: DialectConversionRepository = DialectConversionRepository(
        cacheDao = database.conversionCacheDao(),
        customLexiconDao = database.customLexiconDao(),
        prefsRepo = preferencesRepository,
        geminiClient = geminiApiClient,
        localDialectEngine = localDialectEngine
    )
    val backupManager: SettingsBackupManager = SettingsBackupManager(
        prefsRepo = preferencesRepository,
        shortcutDao = database.textShortcutDao(),
        cacheDao = database.conversionCacheDao(),
        customLexiconDao = database.customLexiconDao(),
        learnedWordDao = database.learnedWordDao(),
        learnedCorrectionDao = database.learnedCorrectionDao()
    )
    val voiceResultBus: VoiceResultBus = VoiceResultBus()

    init {
        appScope.launch {
            seedDefaultShortcuts()
        }
        // Pre-warm full Unicode emoji dataset, context n-gram corpora, SymSpell, ML weights & SoundPool off main thread
        appScope.launch(Dispatchers.Default) {
            val dataset = emojiRepository.getDataset()
            val emojiConceptsJson = runCatching {
                appContext.assets.open("dictionaries/emoji_concepts.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
            semanticEmojiEngine.load(dataset, emojiConceptsJson)
            semanticEmojiEngine.refreshFromStore()
        }
        appScope.launch(Dispatchers.Default) {
            val arCorpus = runCatching {
                appContext.assets.open("dictionaries/context_ngrams_ar.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
            val enCorpus = runCatching {
                appContext.assets.open("dictionaries/context_ngrams_en.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
            contextLm.loadCorporaFromJson(arCorpus, enCorpus)
            contextLm.refreshFromStore()

            fuzzySuggestionEngine.ensureLoaded()
            personalLearningManager.refreshEngineCache()

            val prefs = runCatching { preferencesRepository.preferencesFlow.first() }.getOrNull()
            if (prefs != null) {
                localAiCoordinator.touchHeatmap.loadFromJson(prefs.touchHeatmapJson)
                localAiCoordinator.reranker.loadFromJson(prefs.rerankerWeightsJson)
            }
        }
        keyboardSoundEngine.prewarm()
    }

    private suspend fun seedDefaultShortcuts() {
        val dao = database.textShortcutDao()
        if (dao.count() == 0) {
            val now = System.currentTimeMillis()
            dao.upsert(
                TextShortcutEntity(
                    trigger = "/email",
                    expansion = "abdulrahman.yaser.cs@gmail.com",
                    label = "البريد الإلكتروني / Email",
                    createdAtMs = now
                )
            )
            dao.upsert(
                TextShortcutEntity(
                    trigger = "/salam",
                    expansion = "السلام عليكم ورحمة الله وبركاته",
                    label = "تحية السلام",
                    createdAtMs = now + 1
                )
            )
            dao.upsert(
                TextShortcutEntity(
                    trigger = "/shukran",
                    expansion = "شكراً جزيلاً، يعطيك العافية",
                    label = "شكر وتقدير",
                    createdAtMs = now + 2
                )
            )
        }
    }
}
