package com.example

import android.app.Application
import com.example.data.ObsidianRepository
import com.example.data.SettingsDataStore
import com.example.data.local.ObsidianDatabase
import com.example.engine.IconThemeEngine
import com.example.monitor.NotificationHelper
import com.example.monitor.PackageMonitorJobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ObsidianApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ObsidianDatabase
        private set

    lateinit var settings: SettingsDataStore
        private set

    lateinit var iconEngine: IconThemeEngine
        private set

    lateinit var repository: ObsidianRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = ObsidianDatabase.getInstance(this)
        settings = SettingsDataStore(this)
        iconEngine = IconThemeEngine(this)
        repository = ObsidianRepository(
            context = this,
            dao = database.obsidianDao(),
            settings = settings,
            iconEngine = iconEngine,
        )
        NotificationHelper.ensureChannel(this)

        appScope.launch {
            val prefs = settings.getSnapshot()
            if (prefs.backgroundScanEnabled) {
                PackageMonitorJobService.schedule(this@ObsidianApp)
            }
            repository.scanInstalledApps(triggerNotification = false)
        }
    }
}
