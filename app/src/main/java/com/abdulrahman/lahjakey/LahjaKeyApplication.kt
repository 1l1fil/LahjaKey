package com.abdulrahman.lahjakey

import android.app.Application

class LahjaKeyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
