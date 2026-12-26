package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ObsidianApp
import com.example.data.ObsidianPreferences
import com.example.data.ObsidianRepository
import com.example.data.local.DetectionEventEntity
import com.example.engine.LauncherApplyHelper
import com.example.engine.LauncherCapability
import com.example.model.AutoApplyMode
import com.example.model.DarkIconTheme
import com.example.model.IconShape
import com.example.model.IconStyleConfig
import com.example.model.InstalledAppUi
import com.example.model.LauncherBackdrop
import com.example.monitor.NotificationHelper
import com.example.monitor.PackageMonitorJobService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.OutputStream

enum class MainTab(val title: String) {
    THEMES("Themes"),
    APPS("Apps"),
    AUTO_DETECT("Auto-Detect"),
}

enum class AppFilter(val label: String) {
    ALL("All"),
    NEW("New"),
    CUSTOM("Custom"),
    PINNED("Pinned"),
}

data class ObsidianUiState(
    val activeTab: MainTab = MainTab.THEMES,
    val preferences: ObsidianPreferences = ObsidianPreferences(),
    val previewConfig: IconStyleConfig = IconStyleConfig(),
    val hasUnsavedChanges: Boolean = false,
    val apps: List<InstalledAppUi> = emptyList(),
    val events: List<DetectionEventEntity> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: AppFilter = AppFilter.ALL,
    val selectedApp: InstalledAppUi? = null,
    val showGuideSheet: Boolean = false,
    val showLauncherPreview: Boolean = false,
    val isScanning: Boolean = false,
    val isApplying: Boolean = false,
    val isExportingAll: Boolean = false,
    val isDefaultHome: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val currentLauncher: LauncherCapability? = null,
) {
    val newAppsCount: Int
        get() = apps.count { it.isNewAutoDetected }

    val customAppsCount: Int
        get() = apps.count { it.customThemeId != null || it.keepOriginal }

    val pinnedAppsCount: Int
        get() = apps.count { it.isPinned }

    val filteredApps: List<InstalledAppUi>
        get() = apps.filter { app ->
            val matchesFilter = when (activeFilter) {
                AppFilter.ALL -> true
                AppFilter.NEW -> app.isNewAutoDetected
                AppFilter.CUSTOM -> app.customThemeId != null || app.keepOriginal
                AppFilter.PINNED -> app.isPinned
            }
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }

    val showcaseApps: List<InstalledAppUi>
        get() = apps.take(4)
}

private data class LocalUiFlags(
    val activeTab: MainTab = MainTab.THEMES,
    val draftConfig: IconStyleConfig? = null,
    val searchQuery: String = "",
    val activeFilter: AppFilter = AppFilter.ALL,
    val selectedPackage: String? = null,
    val showGuideSheet: Boolean = false,
    val showLauncherPreview: Boolean = false,
    val isScanning: Boolean = false,
    val isApplying: Boolean = false,
    val isExportingAll: Boolean = false,
    val isDefaultHome: Boolean = false,
    val hasNotifPerm: Boolean = false,
    val currentLauncher: LauncherCapability? = null,
)

class ObsidianViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    val repository: ObsidianRepository = (application as ObsidianApp).repository

    private val flagsFlow = MutableStateFlow(
        LocalUiFlags(
            isDefaultHome = repository.isDefaultHomeLauncher(),
            hasNotifPerm = NotificationHelper.hasNotificationPermission(appContext),
            currentLauncher = LauncherApplyHelper.detectCurrentDefaultLauncher(appContext),
        ),
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<ObsidianUiState> = combine(
        repository.preferencesFlow,
        repository.appsFlow,
        repository.eventsFlow,
        flagsFlow,
    ) { prefs, apps, events, flags ->
        val preview = flags.draftConfig ?: prefs.styleConfig
        val selected = flags.selectedPackage?.let { pkg -> apps.firstOrNull { it.packageName == pkg } }
        ObsidianUiState(
            activeTab = flags.activeTab,
            preferences = prefs,
            previewConfig = preview,
            hasUnsavedChanges = flags.draftConfig != null && flags.draftConfig != prefs.styleConfig,
            apps = apps,
            events = events,
            searchQuery = flags.searchQuery,
            activeFilter = flags.activeFilter,
            selectedApp = selected,
            showGuideSheet = flags.showGuideSheet,
            showLauncherPreview = flags.showLauncherPreview,
            isScanning = flags.isScanning,
            isApplying = flags.isApplying,
            isExportingAll = flags.isExportingAll,
            isDefaultHome = flags.isDefaultHome,
            hasNotificationPermission = flags.hasNotifPerm,
            currentLauncher = flags.currentLauncher,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ObsidianUiState(),
    )

    init {
        refreshSystemFlags()
        viewModelScope.launch {
            repository.scanInstalledApps(triggerNotification = false)
        }
    }

    fun refreshSystemFlags() {
        flagsFlow.update {
            it.copy(
                isDefaultHome = repository.isDefaultHomeLauncher(),
                hasNotifPerm = NotificationHelper.hasNotificationPermission(appContext),
                currentLauncher = LauncherApplyHelper.detectCurrentDefaultLauncher(appContext),
            )
        }
    }

    fun selectTab(tab: MainTab) {
        flagsFlow.update { it.copy(activeTab = tab) }
    }

    fun setSearchQuery(query: String) {
        flagsFlow.update { it.copy(searchQuery = query) }
    }

    fun setAppFilter(filter: AppFilter) {
        flagsFlow.update { it.copy(activeFilter = filter) }
    }

    fun selectAppForDetail(packageName: String?) {
        flagsFlow.update { it.copy(selectedPackage = packageName) }
    }

    fun setShowGuideSheet(show: Boolean) {
        flagsFlow.update { it.copy(showGuideSheet = show) }
    }

    fun setShowLauncherPreview(show: Boolean) {
        flagsFlow.update { it.copy(showLauncherPreview = show) }
    }

    fun setOneClickApply(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setOneClickApply(enabled)
            _messages.emit(
                if (enabled) "1-click icon pack switching enabled"
                else "Preview mode enabled — tap Apply to save changes",
            )
        }
    }

    fun setLauncherBackdrop(backdrop: LauncherBackdrop) {
        viewModelScope.launch {
            repository.settings.setLauncherBackdrop(backdrop)
        }
    }

    fun updatePreviewTheme(theme: DarkIconTheme) {
        val current = flagsFlow.value.draftConfig ?: uiState.value.preferences.styleConfig
        val updated = current.copy(theme = theme)
        if (uiState.value.preferences.oneClickApply) {
            applyConfigImmediately(updated)
        } else {
            flagsFlow.update { it.copy(draftConfig = updated) }
        }
    }

    fun applyThemeInstant(theme: DarkIconTheme) {
        val current = uiState.value.preferences.styleConfig
        applyConfigImmediately(current.copy(theme = theme))
    }

    fun updatePreviewShape(shape: IconShape) {
        val current = flagsFlow.value.draftConfig ?: uiState.value.preferences.styleConfig
        val updated = current.copy(shape = shape)
        if (uiState.value.preferences.oneClickApply) {
            applyConfigImmediately(updated, silent = true)
        } else {
            flagsFlow.update { it.copy(draftConfig = updated) }
        }
    }

    fun updatePreviewRim(showRim: Boolean) {
        val current = flagsFlow.value.draftConfig ?: uiState.value.preferences.styleConfig
        val updated = current.copy(showRim = showRim)
        if (uiState.value.preferences.oneClickApply) {
            applyConfigImmediately(updated, silent = true)
        } else {
            flagsFlow.update { it.copy(draftConfig = updated) }
        }
    }

    fun updatePreviewMonochrome(value: Float) {
        val current = flagsFlow.value.draftConfig ?: uiState.value.preferences.styleConfig
        flagsFlow.update { it.copy(draftConfig = current.copy(monochromeStrength = value.coerceIn(0f, 1f))) }
    }

    fun updatePreviewScale(value: Float) {
        val current = flagsFlow.value.draftConfig ?: uiState.value.preferences.styleConfig
        flagsFlow.update { it.copy(draftConfig = current.copy(iconScale = value.coerceIn(0.48f, 0.86f))) }
    }

    fun updatePreviewGlow(value: Float) {
        val current = flagsFlow.value.draftConfig ?: uiState.value.preferences.styleConfig
        flagsFlow.update { it.copy(draftConfig = current.copy(glowIntensity = value.coerceIn(0f, 1f))) }
    }

    fun resetDraftConfig() {
        flagsFlow.update { it.copy(draftConfig = null) }
    }

    fun applyPreviewConfig() {
        applyConfigImmediately(uiState.value.previewConfig)
    }

    private var applyJob: Job? = null

    private fun applyConfigImmediately(config: IconStyleConfig, silent: Boolean = false) {
        applyJob?.cancel()
        flagsFlow.update { it.copy(isApplying = true, draftConfig = null) }
        applyJob = viewModelScope.launch {
            val count = repository.applyGlobalStyle(config)
            flagsFlow.update { it.copy(isApplying = false, draftConfig = null) }
            if (!silent) {
                val homeNote = if (uiState.value.isDefaultHome) " • Live on Home" else ""
                _messages.emit("Switched to ${config.theme.displayName} ($count apps)$homeNote")
            }
        }
    }

    fun scanNow() {
        if (flagsFlow.value.isScanning) return
        flagsFlow.update { it.copy(isScanning = true) }
        viewModelScope.launch {
            val summary = repository.scanInstalledApps(triggerNotification = true)
            flagsFlow.update { it.copy(isScanning = false) }
            val msg = when {
                summary.newlyDetected.isNotEmpty() ->
                    "Detected ${summary.newlyDetected.size} new app(s) and themed automatically"
                summary.updatedApps.isNotEmpty() ->
                    "Synced ${summary.totalApps} apps (${summary.updatedApps.size} updated)"
                else ->
                    "All ${summary.totalApps} apps up to date"
            }
            _messages.emit(msg)
        }
    }

    fun setAutoDetectEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setAutoDetectEnabled(enabled)
            if (enabled) {
                _messages.emit("Auto-detect enabled for new installs")
            } else {
                _messages.emit("Auto-detect paused")
            }
        }
    }

    fun setBackgroundScanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setBackgroundScanEnabled(enabled)
            if (enabled) {
                PackageMonitorJobService.schedule(appContext)
                _messages.emit("Background package polling active (every 15 min)")
            } else {
                PackageMonitorJobService.cancel(appContext)
                _messages.emit("Background package polling turned off")
            }
        }
    }

    fun setAutoApplyMode(mode: AutoApplyMode) {
        viewModelScope.launch {
            repository.settings.setAutoApplyMode(mode)
        }
    }

    fun updateAppOverride(
        packageName: String,
        customThemeId: String?,
        keepOriginal: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateAppOverride(packageName, customThemeId, keepOriginal)
            val label = uiState.value.apps.firstOrNull { it.packageName == packageName }?.label ?: "App"
            val desc = when {
                keepOriginal -> "Restored original icon for $label"
                customThemeId == null -> "$label now follows global theme"
                else -> "Set ${DarkIconTheme.fromId(customThemeId).displayName} for $label"
            }
            _messages.emit(desc)
        }
    }

    fun acknowledgeAllNewApps() {
        viewModelScope.launch {
            repository.acknowledgeAllNewApps()
            _messages.emit("Marked all new apps as reviewed")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearDetectionHistory()
            _messages.emit("Cleared detection history")
        }
    }

    fun pinShortcut(app: InstalledAppUi) {
        val style = uiState.value.previewConfig
        viewModelScope.launch {
            val ok = repository.pinThemedShortcut(app, style)
            if (ok) {
                _messages.emit("Sent ${app.label} dark icon shortcut to your Home screen")
            } else {
                _messages.emit("Pinning isn't supported by your current launcher. Try Obsidian Home!")
            }
        }
    }

    fun exportIcon(app: InstalledAppUi, outputStream: OutputStream) {
        val style = uiState.value.previewConfig
        viewModelScope.launch {
            val ok = repository.exportIconPng(app, style, outputStream)
            _messages.emit(
                if (ok) "Exported 512px PNG for ${app.label} (ready for Theme Park)"
                else "Couldn't export icon PNG",
            )
        }
    }

    fun exportAllToGallery() {
        if (flagsFlow.value.isExportingAll) return
        val apps = uiState.value.apps
        val style = uiState.value.previewConfig
        if (apps.isEmpty()) {
            viewModelScope.launch { _messages.emit("No apps ready to export yet") }
            return
        }
        flagsFlow.update { it.copy(isExportingAll = true) }
        viewModelScope.launch {
            val saved = repository.exportAllIconsToGallery(apps, style)
            flagsFlow.update { it.copy(isExportingAll = false) }
            val folder = style.theme.displayName
            _messages.emit(
                if (saved > 0) "Saved $saved $folder icons to Pictures/Obsidian"
                else "Batch Gallery export requires Android 10+ (use single PNG export instead)",
            )
        }
    }

    fun launchApp(packageName: String) {
        val ok = repository.launchApp(packageName)
        if (!ok) {
            viewModelScope.launch { _messages.emit("Unable to launch this app") }
        }
    }

    fun openAppInfo(packageName: String) {
        repository.openAppInfo(packageName)
    }

    fun openDefaultHomePicker() {
        repository.openDefaultHomePicker()
    }
}
