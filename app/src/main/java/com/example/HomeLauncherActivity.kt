package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.monitor.PackageChangeReceiver
import com.example.ui.screens.DarkLauncherScreen
import com.example.ui.theme.ObsidianTheme
import kotlinx.coroutines.launch

class HomeLauncherActivity : ComponentActivity() {

    private var packageReceiver: PackageChangeReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val app = application as ObsidianApp
        val repo = app.repository

        val receiver = PackageChangeReceiver(scope = lifecycleScope)
        packageReceiver = receiver
        PackageChangeReceiver.register(this, receiver)

        lifecycleScope.launch {
            repo.scanInstalledApps(triggerNotification = true)
        }

        setContent {
            ObsidianTheme {
                val apps by repo.appsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val prefs by repo.preferencesFlow.collectAsStateWithLifecycle(
                    initialValue = com.example.data.ObsidianPreferences(),
                )
                DarkLauncherScreen(
                    apps = apps,
                    config = prefs.styleConfig,
                    iconEngine = repo.iconEngine,
                    isPreviewMode = false,
                    backdrop = prefs.launcherBackdrop,
                    onSelectTheme = { theme ->
                        lifecycleScope.launch {
                            repo.applyGlobalStyle(prefs.styleConfig.copy(theme = theme))
                        }
                    },
                    onSelectBackdrop = { bg ->
                        lifecycleScope.launch {
                            repo.settings.setLauncherBackdrop(bg)
                        }
                    },
                    onLaunchApp = { pkg -> repo.launchApp(pkg) },
                    onOpenStudio = {
                        startActivity(
                            Intent(this@HomeLauncherActivity, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            },
                        )
                    },
                    onClosePreview = {},
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as ObsidianApp
        lifecycleScope.launch {
            app.repository.scanInstalledApps(triggerNotification = true)
        }
    }

    override fun onDestroy() {
        packageReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
        }
        packageReceiver = null
        super.onDestroy()
    }
}
