package com.northernwarrior.doomscrollkiller

import android.content.Context
import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class DoomScrollKillerApp : Application() {
    companion object {
        private var appContext: Context? = null

        fun getAppContext(): Context? = appContext
    }

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@DoomScrollKillerApp)
            modules(appModule)
        }
        appContext = this
    }
}

