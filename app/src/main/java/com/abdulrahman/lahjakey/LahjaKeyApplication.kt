package com.abdulrahman.lahjakey

import android.app.Application
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat

import java.util.concurrent.Executors

class LahjaKeyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching {
            EmojiCompat.init(
                BundledEmojiCompatConfig(this, Executors.newSingleThreadExecutor())
                    .setReplaceAll(true)
            )
        }
        container = AppContainer(this)
    }
}
