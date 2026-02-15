package com.northernwarrior.doomscrollkiller

import android.content.Context
import android.app.Application

class DoomScrollKillerApp : Application() {
    companion object {
        private var appContext: Context? = null

        fun getAppContext(): Context? = appContext
    }

    override fun onCreate() {
        super.onCreate()
        appContext = this
    }
}

