package com.etqwfd.promptgenerator

import android.app.Application

class PromptApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
