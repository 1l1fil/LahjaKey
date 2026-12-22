package com.abdulrahman.lahjakey

import android.content.Context
import com.abdulrahman.lahjakey.ai.GeminiApiClient
import com.abdulrahman.lahjakey.data.backup.SettingsBackupManager
import com.abdulrahman.lahjakey.data.local.LahjaDatabase
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.UserPreferencesRepository
import com.abdulrahman.lahjakey.data.repository.DialectConversionRepository
import com.abdulrahman.lahjakey.security.ApiKeyCryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val conversionRepository: DialectConversionRepository = DialectConversionRepository(
        cacheDao = database.conversionCacheDao(),
        prefsRepo = preferencesRepository,
        geminiClient = geminiApiClient
    )
    val backupManager: SettingsBackupManager = SettingsBackupManager(
        prefsRepo = preferencesRepository,
        shortcutDao = database.textShortcutDao(),
        cacheDao = database.conversionCacheDao()
    )
    val voiceResultBus: VoiceResultBus = VoiceResultBus()

    init {
        appScope.launch {
            seedDefaultShortcuts()
        }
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
