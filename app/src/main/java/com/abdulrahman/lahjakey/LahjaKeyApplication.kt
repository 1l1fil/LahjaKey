package com.abdulrahman.lahjakey

import android.app.Application
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat

class LahjaKeyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching {
            EmojiCompat.init(BundledEmojiCompatConfig(this).setReplaceAll(true))
        }
        container = AppContainer(this)
    }
}
