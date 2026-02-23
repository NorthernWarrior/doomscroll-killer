package com.northernwarrior.doomscrollkiller

import com.northernwarrior.doomscrollkiller.interfaces.IMonitoredAppsService
import com.northernwarrior.doomscrollkiller.interfaces.InMemoryMonitoredAppsService
import org.koin.dsl.module

val appModule = module {
    single<IMonitoredAppsService> { InMemoryMonitoredAppsService() }
}