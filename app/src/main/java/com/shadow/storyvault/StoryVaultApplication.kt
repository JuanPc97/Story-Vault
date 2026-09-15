package com.shadow.storyvault

import android.app.Application
import com.shadow.storyvault.di.AppContainer

class StoryVaultApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
