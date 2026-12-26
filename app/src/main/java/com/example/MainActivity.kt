package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.engine.LauncherApplyHelper
import com.example.model.InstalledAppUi
import com.example.monitor.NotificationHelper
import com.example.monitor.PackageChangeReceiver
import com.example.ui.MainTab
import com.example.ui.ObsidianViewModel
import com.example.ui.components.AppDetailSheet
import com.example.ui.components.OneUiGuideSheet
import com.example.ui.screens.AppsLibraryScreen
import com.example.ui.screens.AutoDetectScreen
import com.example.ui.screens.DarkLauncherScreen
import com.example.ui.screens.ThemesStudioScreen
import com.example.ui.theme.ObsidianTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ObsidianViewModel by viewModels()
    private var packageReceiver: PackageChangeReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleNotificationIntent(intent)

        val receiver = PackageChangeReceiver(scope = lifecycleScope)
        packageReceiver = receiver
        PackageChangeReceiver.register(this, receiver)

        setContent {
            ObsidianTheme {
                ObsidianRootScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemFlags()
        viewModel.scanNowQuietlyIfNeeded()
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

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getIntExtra(NotificationHelper.EXTRA_OPEN_TAB, -1) == NotificationHelper.TAB_AUTO_DETECT) {
            viewModel.selectTab(MainTab.AUTO_DETECT)
        }
    }

    private fun ObsidianViewModel.scanNowQuietlyIfNeeded() {
        val lastScan = uiState.value.preferences.lastScanTimestamp
        if (lastScan > 0L && System.currentTimeMillis() - lastScan > 20_000L) {
            scanNow()
        }
    }
}

@Composable
private fun ObsidianRootScreen(viewModel: ObsidianViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val iconEngine = viewModel.repository.iconEngine
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var pendingExportApp by remember { mutableStateOf<InstalledAppUi?>(null) }

    val coroutineScope = rememberCoroutineScope()

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val app = pendingExportApp
        pendingExportApp = null
        if (uri != null && app != null) {
            val stream = try {
                context.contentResolver.openOutputStream(uri)
            } catch (_: Exception) {
                null
            }
            if (stream != null) {
                viewModel.exportIcon(app, stream)
            } else {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Couldn't open destination file for PNG export")
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshSystemFlags()
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (state.showLauncherPreview) {
        DarkLauncherScreen(
            apps = state.apps,
            config = state.previewConfig,
            iconEngine = iconEngine,
            isPreviewMode = true,
            backdrop = state.preferences.launcherBackdrop,
            onSelectTheme = viewModel::applyThemeInstant,
            onSelectBackdrop = viewModel::setLauncherBackdrop,
            onLaunchApp = { viewModel.launchApp(it) },
            onOpenStudio = { viewModel.setShowLauncherPreview(false) },
            onClosePreview = { viewModel.setShowLauncherPreview(false) },
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        newCount = state.newAppsCount,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        newCount = state.newAppsCount,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                        },
                        label = "tab_content",
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) { tab ->
                        when (tab) {
                            MainTab.THEMES -> ThemesStudioScreen(
                                state = state,
                                iconEngine = iconEngine,
                                onSelectTheme = viewModel::updatePreviewTheme,
                                onSelectShape = viewModel::updatePreviewShape,
                                onToggleRim = viewModel::updatePreviewRim,
                                onMonochromeChange = viewModel::updatePreviewMonochrome,
                                onScaleChange = viewModel::updatePreviewScale,
                                onGlowChange = viewModel::updatePreviewGlow,
                                onToggleOneClickApply = viewModel::setOneClickApply,
                                onApplyTheme = viewModel::applyPreviewConfig,
                                onResetDraft = viewModel::resetDraftConfig,
                                onPreviewLauncher = { viewModel.setShowLauncherPreview(true) },
                                onOpenGuide = { viewModel.setShowGuideSheet(true) },
                                onSetDefaultHome = viewModel::openDefaultHomePicker,
                                onOpenAutoDetectTab = { viewModel.selectTab(MainTab.AUTO_DETECT) },
                            )

                            MainTab.APPS -> AppsLibraryScreen(
                                state = state,
                                iconEngine = iconEngine,
                                onSearchChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setAppFilter,
                                onSelectApp = viewModel::selectAppForDetail,
                                onRescan = viewModel::scanNow,
                                onAcknowledgeAllNew = viewModel::acknowledgeAllNewApps,
                            )

                            MainTab.AUTO_DETECT -> AutoDetectScreen(
                                state = state,
                                iconEngine = iconEngine,
                                onToggleAutoDetect = viewModel::setAutoDetectEnabled,
                                onToggleBackgroundScan = viewModel::setBackgroundScanEnabled,
                                onSelectAutoApplyMode = viewModel::setAutoApplyMode,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.refreshSystemFlags()
                                    }
                                },
                                onScanNow = viewModel::scanNow,
                                onClearHistory = viewModel::clearHistory,
                                onInspectApp = { pkg -> viewModel.selectAppForDetail(pkg) },
                            )
                        }
                    }
                }
            }
        }
    }

    state.selectedApp?.let { app ->
        AppDetailSheet(
            app = app,
            globalConfig = state.previewConfig,
            iconEngine = iconEngine,
            onDismiss = { viewModel.selectAppForDetail(null) },
            onSelectOverride = { customThemeId, keepOriginal ->
                viewModel.updateAppOverride(app.packageName, customThemeId, keepOriginal)
            },
            onPinShortcut = { viewModel.pinShortcut(app) },
            onExportPng = {
                pendingExportApp = app
                val safeName = app.label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                exportPngLauncher.launch("obsidian_${safeName}_${state.previewConfig.theme.id}.png")
            },
            onLaunchApp = { viewModel.launchApp(app.packageName) },
            onOpenAppInfo = { viewModel.openAppInfo(app.packageName) },
        )
    }

    if (state.showGuideSheet) {
        val canOpenThemePark = remember(context) {
            LauncherApplyHelper.isThemeParkOrGoodLockInstalled(context)
        }
        val isSamsung = remember { LauncherApplyHelper.isSamsungDevice() }
        OneUiGuideSheet(
            isDefaultHome = state.isDefaultHome,
            isSamsungDevice = isSamsung,
            isExportingAll = state.isExportingAll,
            activeThemeName = state.previewConfig.theme.displayName,
            currentLauncher = state.currentLauncher,
            canOpenThemePark = canOpenThemePark,
            onSetDefaultHome = viewModel::openDefaultHomePicker,
            onOpenThemePark = {
                if (!LauncherApplyHelper.openThemeParkOrGoodLock(context)) {
                    LauncherApplyHelper.openThemeParkInStore(context)
                }
            },
            onOpenThemeParkStore = {
                if (!LauncherApplyHelper.openThemeParkInStore(context)) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Open Galaxy Store and search for Good Lock → Theme Park")
                    }
                }
            },
            onExportAllToGallery = viewModel::exportAllToGallery,
            onPreviewLauncher = { viewModel.setShowLauncherPreview(true) },
            onDismiss = { viewModel.setShowGuideSheet(false) },
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: MainTab,
    selected: Boolean,
    newCount: Int,
) {
    val icon = when (tab) {
        MainTab.THEMES -> if (selected) Icons.Rounded.Palette else Icons.Outlined.Palette
        MainTab.APPS -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
        MainTab.AUTO_DETECT -> if (selected) Icons.Rounded.Radar else Icons.Outlined.Radar
    }
    if (tab == MainTab.AUTO_DETECT && newCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = Color.Black,
                ) {
                    Text(newCount.coerceAtMost(99).toString())
                }
            },
        ) {
            Icon(imageVector = icon, contentDescription = tab.title)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.title)
    }
}
