package com.northernwarrior.doomscrollkiller.interfaces

class MonitoredApp(val packageName: String, val appName: String, val allowedDuration: Long);

interface IMonitoredAppsService {
    fun getApps(): List<MonitoredApp>;
    fun upsert(app: MonitoredApp);
    fun remove(packageName: String);
}

class InMemoryMonitoredAppsService : IMonitoredAppsService {
    private val monitoredApps = mutableListOf<MonitoredApp>();

    override fun getApps(): List<MonitoredApp> {
        if (monitoredApps.isEmpty()){
            monitoredApps.add(MonitoredApp("com.instagram.android", "Instacrap", 180000));
        }
        return monitoredApps;
    }

    override fun upsert(app: MonitoredApp) {
        if (monitoredApps.any { it.packageName == app.packageName }) {
            // If the app is already being monitored, update its details
            monitoredApps.replaceAll { if (it.packageName == app.packageName) app else it }
        } else {
            // Otherwise, add the new app to the list
            monitoredApps.add(app);
        }
    }

    override fun remove(packageName: String) {
        monitoredApps.removeAll { it.packageName == packageName };
    }
}