package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.data.local.DetectedAppEntity
import com.example.data.local.DetectionEventEntity
import com.example.data.local.ObsidianDao
import com.example.engine.IconThemeEngine
import com.example.model.AutoApplyMode
import com.example.model.DarkIconTheme
import com.example.model.IconStyleConfig
import com.example.model.InstalledAppUi
import com.example.monitor.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.OutputStream

data class ScanSummary(
    val totalApps: Int,
    val newlyDetected: List<String>,
    val updatedApps: List<String>,
    val removedApps: List<String>,
    val sequenceNumber: Int,
)

class ObsidianRepository(
    private val context: Context,
    private val dao: ObsidianDao,
    val settings: SettingsDataStore,
    val iconEngine: IconThemeEngine,
) {
    private val packageManager: PackageManager = context.packageManager
    private val scanMutex = Mutex()

    val appsFlow: Flow<List<InstalledAppUi>> = dao.observeAllApps().map { entities ->
        entities.map { entity ->
            InstalledAppUi(
                packageName = entity.packageName,
                label = entity.label,
                versionName = entity.versionName,
                isNewAutoDetected = entity.isNewAutoDetected,
                customThemeId = entity.customThemeId,
                keepOriginal = entity.keepOriginal,
                isPinned = entity.isPinned,
                firstSeenAt = entity.firstSeenAt,
                lastUpdatedAt = entity.lastUpdatedAt,
            )
        }
    }

    val eventsFlow: Flow<List<DetectionEventEntity>> = dao.observeDetectionEvents()

    val preferencesFlow: Flow<ObsidianPreferences> = settings.preferencesFlow

    suspend fun scanInstalledApps(
        triggerNotification: Boolean = true,
    ): ScanSummary = withContext(Dispatchers.IO) {
        scanMutex.withLock {
        val prefs = settings.getSnapshot()
        val now = System.currentTimeMillis()
        val ownPackage = context.packageName

        // 1. Discover all launchable apps via Play-policy-compliant MAIN/LAUNCHER intent query
        val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                queryIntent,
                PackageManager.ResolveInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(queryIntent, 0)
        }

        val discoveredMap = LinkedHashMap<String, Pair<String, String>>() // pkg -> (label, version)
        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage) continue
            if (discoveredMap.containsKey(pkg)) continue
            val label = try {
                info.loadLabel(packageManager)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            } catch (_: Exception) {
                pkg
            }
            val version = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0)).versionName ?: "1.0"
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(pkg, 0).versionName ?: "1.0"
                }
            } catch (_: Exception) {
                "1.0"
            }
            discoveredMap[pkg] = label to version
        }

        // 2. Also query Android's official ChangedPackages sequence API (API 26+)
        val latestSeq = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                packageManager.getChangedPackages(prefs.lastChangeSequence)?.sequenceNumber
                    ?: prefs.lastChangeSequence
            } catch (_: Exception) {
                prefs.lastChangeSequence
            }
        } else {
            prefs.lastChangeSequence
        }

        val existingEntities = dao.getAllAppsOnce()
        val existingByPkg = existingEntities.associateBy { it.packageName }

        val toUpsert = ArrayList<DetectedAppEntity>(discoveredMap.size)
        val newlyDetected = ArrayList<String>()
        val updatedApps = ArrayList<String>()
        val removedApps = ArrayList<String>()

        val isBaselineEstablished = prefs.hasInitialBaseline

        for ((pkg, pair) in discoveredMap) {
            val (label, version) = pair
            val existing = existingByPkg[pkg]
            if (existing == null) {
                val markNew = isBaselineEstablished && prefs.autoDetectEnabled
                val autoKeepOrig = markNew && prefs.autoApplyMode == AutoApplyMode.NOTIFY_ONLY
                val entity = DetectedAppEntity(
                    packageName = pkg,
                    label = label,
                    versionName = version,
                    firstSeenAt = now,
                    lastUpdatedAt = now,
                    isNewAutoDetected = markNew,
                    customThemeId = null,
                    keepOriginal = autoKeepOrig,
                    isPinned = false,
                )
                toUpsert.add(entity)
                if (markNew) {
                    newlyDetected.add(label)
                    // Pre-render & cache dark icon bitmap immediately for the newly installed app
                    if (!autoKeepOrig) {
                        iconEngine.persistThemedIconToCache(pkg, prefs.styleConfig, sizePx = 256)
                    }
                    dao.insertEvent(
                        DetectionEventEntity(
                            packageName = pkg,
                            appLabel = label,
                            eventType = "INSTALLED",
                            appliedThemeId = if (autoKeepOrig) "pending" else prefs.styleConfig.theme.id,
                            timestamp = now,
                        ),
                    )
                }
            } else {
                val versionChanged = existing.versionName != version
                val labelChanged = existing.label != label
                if (versionChanged || labelChanged) {
                    toUpsert.add(
                        existing.copy(
                            label = label,
                            versionName = version,
                            lastUpdatedAt = now,
                        ),
                    )
                    if (isBaselineEstablished && versionChanged) {
                        updatedApps.add(label)
                        dao.insertEvent(
                            DetectionEventEntity(
                                packageName = pkg,
                                appLabel = label,
                                eventType = "UPDATED",
                                appliedThemeId = existing.customThemeId ?: prefs.styleConfig.theme.id,
                                timestamp = now,
                            ),
                        )
                    }
                }
            }
        }

        // Remove uninstalled packages
        for (existing in existingEntities) {
            if (!discoveredMap.containsKey(existing.packageName)) {
                removedApps.add(existing.packageName)
                if (isBaselineEstablished) {
                    dao.insertEvent(
                        DetectionEventEntity(
                            packageName = existing.packageName,
                            appLabel = existing.label,
                            eventType = "REMOVED",
                            appliedThemeId = existing.customThemeId ?: prefs.styleConfig.theme.id,
                            timestamp = now,
                        ),
                    )
                }
            }
        }

        if (toUpsert.isNotEmpty()) {
            dao.upsertApps(toUpsert)
        }
        if (removedApps.isNotEmpty()) {
            removedApps.chunked(500).forEach { chunk ->
                dao.deleteApps(chunk)
            }
        }

        settings.updateScanState(
            sequenceNumber = latestSeq,
            timestamp = now,
            hasBaseline = true,
        )

        if (triggerNotification &&
            newlyDetected.isNotEmpty() &&
            prefs.autoDetectEnabled &&
            prefs.autoApplyMode != AutoApplyMode.AUTO_SILENT
        ) {
            NotificationHelper.notifyNewAppsDetected(
                context = context,
                appLabels = newlyDetected,
                themeName = prefs.styleConfig.theme.displayName,
            )
        }

        ScanSummary(
            totalApps = discoveredMap.size,
            newlyDetected = newlyDetected,
            updatedApps = updatedApps,
            removedApps = removedApps,
            sequenceNumber = latestSeq,
        )
        }
    }

    suspend fun handleSinglePackageChange(packageName: String) {
        if (packageName == context.packageName) return
        scanInstalledApps(triggerNotification = true)
    }

    suspend fun applyGlobalStyle(config: IconStyleConfig): Int = withContext(Dispatchers.IO) {
        settings.saveStyleConfig(config)
        val apps = dao.getAllAppsOnce()
        // Pre-warm disk cache for first 24 apps without evicting other cached packs
        apps.take(24).forEach { app ->
            if (!app.keepOriginal && app.customThemeId == null) {
                iconEngine.persistThemedIconToCache(app.packageName, config, sizePx = 256)
            }
        }
        apps.size
    }

    suspend fun updateAppOverride(
        packageName: String,
        customThemeId: String?,
        keepOriginal: Boolean,
    ) {
        dao.updateAppOverride(packageName, customThemeId, keepOriginal)
        dao.acknowledgeNewApp(packageName)
    }

    suspend fun acknowledgeAllNewApps() {
        dao.acknowledgeAllNewApps()
    }

    suspend fun clearDetectionHistory() {
        dao.clearEvents()
    }

    suspend fun pinThemedShortcut(
        app: InstalledAppUi,
        styleConfig: IconStyleConfig,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return@withContext false
        }
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            } ?: return@withContext false

        val effectiveTheme = app.resolvedTheme(styleConfig.theme)
        val effectiveConfig = styleConfig.copy(theme = effectiveTheme)
        val iconBitmap = iconEngine.getThemedIcon(
            packageName = app.packageName,
            config = effectiveConfig,
            sizePx = 256,
            keepOriginal = app.keepOriginal,
        )

        val shortcutId = "obsidian_${app.packageName}_${effectiveTheme.id}"
        val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(app.label.take(24))
            .setLongLabel(app.label)
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()

        val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        if (requested) {
            dao.setAppPinned(app.packageName, true)
            dao.acknowledgeNewApp(app.packageName)
        }
        requested
    }

    suspend fun exportIconPng(
        app: InstalledAppUi,
        styleConfig: IconStyleConfig,
        outputStream: OutputStream,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val effectiveConfig = styleConfig.copy(theme = app.resolvedTheme(styleConfig.theme))
            val bitmap = iconEngine.getThemedIcon(
                packageName = app.packageName,
                config = effectiveConfig,
                sizePx = 512,
                keepOriginal = app.keepOriginal,
            )
            outputStream.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun exportAllIconsToGallery(
        apps: List<InstalledAppUi>,
        styleConfig: IconStyleConfig,
    ): Int = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext 0
        val resolver = context.contentResolver
        val folderName = styleConfig.theme.displayName.replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_')
        val relativePath = "${Environment.DIRECTORY_PICTURES}/Obsidian/$folderName"
        var savedCount = 0

        for (app in apps) {
            if (app.keepOriginal) continue
            try {
                val effectiveConfig = styleConfig.copy(theme = app.resolvedTheme(styleConfig.theme))
                val bitmap = iconEngine.getThemedIcon(
                    packageName = app.packageName,
                    config = effectiveConfig,
                    sizePx = 512,
                    keepOriginal = false,
                )
                val safeLabel = app.label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "app" }
                val fileName = "${safeLabel}_${app.packageName.substringAfterLast('.')}.png"

                // Replace any previous export with the same filename in this folder
                resolver.delete(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.Images.Media.DISPLAY_NAME} = ? AND ${MediaStore.Images.Media.RELATIVE_PATH} = ?",
                    arrayOf(fileName, "$relativePath/"),
                )

                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: continue
                val ok = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false
                if (ok) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    savedCount++
                } else {
                    resolver.delete(uri, null, null)
                }
            } catch (_: Exception) {
                // Skip individual failures cleanly and continue batch
            }
        }
        savedCount
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfo(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // No-op if settings intent unavailable
        }
    }

    fun openDefaultHomePicker() {
        try {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val chooser = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(chooser, "Select Home App"))
            } catch (_: Exception) {
                // Ignore if unavailable
            }
        }
    }

    fun isDefaultHomeLauncher(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved?.activityInfo?.packageName == context.packageName
        } catch (_: Exception) {
            false
        }
    }
}
