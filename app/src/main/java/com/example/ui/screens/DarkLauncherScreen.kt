package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.IconThemeEngine
import com.example.model.DarkIconTheme
import com.example.model.IconStyleConfig
import com.example.model.InstalledAppUi
import com.example.model.LauncherBackdrop
import com.example.ui.components.GlassFolderIcon
import com.example.ui.components.ThemedAppIcon
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SmartFolder(
    val id: String,
    val title: String,
    val apps: List<InstalledAppUi>,
)

@Composable
fun DarkLauncherScreen(
    apps: List<InstalledAppUi>,
    config: IconStyleConfig,
    iconEngine: IconThemeEngine,
    isPreviewMode: Boolean,
    backdrop: LauncherBackdrop = LauncherBackdrop.MIST_LAKE,
    onSelectTheme: (DarkIconTheme) -> Unit = {},
    onSelectBackdrop: (LauncherBackdrop) -> Unit = {},
    onLaunchApp: (String) -> Unit,
    onOpenStudio: () -> Unit,
    onClosePreview: () -> Unit,
) {
    if (isPreviewMode) {
        BackHandler(onBack = onClosePreview)
    }

    var searchQuery by remember { mutableStateOf("") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showQuickSwitcher by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<SmartFolder?>(null) }

    if (openFolder != null) {
        BackHandler { openFolder = null }
    } else if (showQuickSwitcher) {
        BackHandler { showQuickSwitcher = false }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val filteredApps = remember(apps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
    }

    val folders = remember(apps) { buildSmartFolders(apps) }
    val dockApps = remember(apps) { apps.take(4) }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs)) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric backdrop (Mist Lake matches the user's foggy lakeside wallpaper aesthetic)
        LauncherBackdropCanvas(
            backdrop = backdrop,
            theme = config.theme,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
        ) {
            // Top bar: 1-Click Icon Pack Switcher toggle + Studio / Exit Preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { showQuickSwitcher = !showQuickSwitcher },
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = if (config.theme.isGlassFinish) 0.14f else 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (showQuickSwitcher) config.theme.accentColor.copy(alpha = 0.75f)
                        else Color.White.copy(alpha = 0.24f),
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("launcher_quick_switch_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Quick switch icon pack",
                            tint = config.theme.accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = config.theme.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Icon(
                            imageVector = if (showQuickSwitcher) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onOpenStudio,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("launcher_open_studio_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Open Obsidian Studio",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (isPreviewMode) {
                        Surface(
                            onClick = onClosePreview,
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("launcher_exit_preview_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Exit launcher preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Exit",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // Expandable 1-Click Icon Pack Switcher Bar
            AnimatedVisibility(
                visible = showQuickSwitcher,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF14181C).copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "1-Click Icon Pack",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LauncherBackdrop.entries.forEach { bg ->
                                    val active = bg == backdrop
                                    Surface(
                                        onClick = { onSelectBackdrop(bg) },
                                        shape = RoundedCornerShape(50),
                                        color = if (active) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f),
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(34.dp),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        ) {
                                            Text(
                                                text = bg.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DarkIconTheme.entries, key = { it.id }) { theme ->
                                val selected = config.theme == theme
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectTheme(theme) }
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) theme.accentColor else Color.White.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .background(
                                            if (selected) Color.White.copy(alpha = 0.14f)
                                            else Color.White.copy(alpha = 0.05f),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("launcher_pack_chip_${theme.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        theme.tileTopColor.copy(alpha = if (theme.isGlassFinish) 0.72f else 1f),
                                                        theme.tileBottomColor.copy(alpha = if (theme.isGlassFinish) 0.85f else 1f),
                                                    ),
                                                ),
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (theme.isGlassFinish) Color.White.copy(alpha = 0.65f) else theme.rimColor,
                                                shape = RoundedCornerShape(9.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Active",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = theme.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = if (selected) 1f else 0.78f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Minimal Glass Clock
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, lineHeight = 52.sp),
                    color = Color.White.copy(alpha = 0.94f),
                )
                Text(
                    text = dateText.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }

            Spacer(Modifier.height(14.dp))

            // App Grid (with translucent glass folders echoing the screenshot!)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 72.dp),
                contentPadding = PaddingValues(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (searchQuery.isEmpty() && folders.isNotEmpty()) {
                    items(folders, key = { "folder_${it.id}" }) { folder ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { openFolder = folder }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                        ) {
                            GlassFolderIcon(
                                engine = iconEngine,
                                packageNames = folder.apps.map { it.packageName },
                                contentDescription = "${folder.title} folder",
                                config = config,
                                size = 56.dp,
                                renderSizePx = 176,
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = folder.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(66.dp),
                            )
                        }
                    }
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    val effectiveConfig = config.copy(theme = app.resolvedTheme(config.theme))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onLaunchApp(app.packageName) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            ThemedAppIcon(
                                engine = iconEngine,
                                packageName = app.packageName,
                                contentDescription = app.label,
                                config = effectiveConfig,
                                keepOriginal = app.keepOriginal,
                                size = 56.dp,
                                renderSizePx = 176,
                            )
                            if (app.isNewAutoDetected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary),
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(66.dp),
                        )
                    }
                }
            }

            // Floating bottom translucent Search Pill (echoing One UI Home drawer screenshot)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(50.dp),
                shape = RoundedCornerShape(50),
                color = Color(0xFF1F2529).copy(alpha = 0.68f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.56f),
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = { showQuickSwitcher = !showQuickSwitcher }) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Switch icon pack",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Frosted Glass Dock
            if (dockApps.isNotEmpty() && searchQuery.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White.copy(alpha = if (config.theme.isGlassFinish) 0.11f else 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (config.theme.isGlassFinish) Color.White.copy(alpha = 0.22f)
                        else config.theme.rimColor.copy(alpha = 0.5f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dockApps.forEach { app ->
                            val effectiveConfig = config.copy(theme = app.resolvedTheme(config.theme))
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onLaunchApp(app.packageName) },
                                contentAlignment = Alignment.Center,
                            ) {
                                ThemedAppIcon(
                                    engine = iconEngine,
                                    packageName = app.packageName,
                                    contentDescription = app.label,
                                    config = effectiveConfig,
                                    keepOriginal = app.keepOriginal,
                                    size = 52.dp,
                                    renderSizePx = 160,
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.navigationBarsPadding())
            }
        }

        // Frosted Glass Expanded Folder Overlay
        openFolder?.let { folder ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable { openFolder = null },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF2B3236).copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(16.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.heightIn(max = 280.dp),
                        ) {
                            items(folder.apps, key = { it.packageName }) { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            openFolder = null
                                            onLaunchApp(app.packageName)
                                        }
                                        .padding(4.dp),
                                ) {
                                    ThemedAppIcon(
                                        engine = iconEngine,
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        config = config.copy(theme = app.resolvedTheme(config.theme)),
                                        keepOriginal = app.keepOriginal,
                                        size = 54.dp,
                                        renderSizePx = 160,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LauncherBackdropCanvas(
    backdrop: LauncherBackdrop,
    theme: DarkIconTheme,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        when (backdrop) {
            LauncherBackdrop.OLED_BLACK -> {
                drawRect(Color.Black)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.accentColor.copy(alpha = 0.14f), Color.Black),
                        center = Offset(w * 0.5f, h * 0.25f),
                        radius = w * 1.15f,
                    ),
                )
            }
            LauncherBackdrop.SLATE_DUSK -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1F2630),
                            Color(0xFF2D3744),
                            Color(0xFF161C24),
                        ),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6B7F99).copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(w * 0.2f, h * 0.18f),
                        radius = w * 0.85f,
                    ),
                )
            }
            LauncherBackdrop.MIST_LAKE -> {
                // Moody foggy lakeside teal-charcoal gradient inspired by the screenshot
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF3E4244),
                            0.28f to Color(0xFF474E50),
                            0.55f to Color(0xFF323C3C),
                            0.78f to Color(0xFF253433),
                            1.0f to Color(0xFF172222),
                        ),
                    ),
                )
                // Soft distant misty mountain ridge silhouette
                val ridgePath = Path().apply {
                    moveTo(0f, h * 0.62f)
                    cubicTo(w * 0.22f, h * 0.54f, w * 0.42f, h * 0.60f, w * 0.64f, h * 0.52f)
                    cubicTo(w * 0.82f, h * 0.46f, w * 0.92f, h * 0.53f, w, h * 0.50f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = ridgePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF222929).copy(alpha = 0.55f),
                            Color(0xFF192424).copy(alpha = 0.78f),
                        ),
                        startY = h * 0.48f,
                        endY = h * 0.88f,
                    ),
                )
                // Subtle horizontal water mist band
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF889C9A).copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        startY = h * 0.56f,
                        endY = h * 0.78f,
                    ),
                )
                // Faint water shimmer ripples near bottom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF5D7A78).copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.62f, h * 0.86f),
                        radius = w * 0.72f,
                    ),
                )
            }
        }
    }
}

private fun buildSmartFolders(apps: List<InstalledAppUi>): List<SmartFolder> {
    if (apps.size < 6) return emptyList()

    val connect = apps.filter {
        val t = "${it.label} ${it.packageName}".lowercase()
        t.contains("phone") || t.contains("dialer") || t.contains("message") ||
            t.contains("mms") || t.contains("contact") || t.contains("mail") ||
            t.contains("chat") || t.contains("social") || t.contains("whats")
    }.take(6)

    val media = apps.filter {
        val t = "${it.label} ${it.packageName}".lowercase()
        t.contains("music") || t.contains("audio") || t.contains("video") ||
            t.contains("camera") || t.contains("gallery") || t.contains("photo") ||
            t.contains("youtube") || t.contains("media") || t.contains("sound")
    }.take(6)

    val tools = apps.filter {
        val t = "${it.label} ${it.packageName}".lowercase()
        t.contains("calc") || t.contains("clock") || t.contains("calendar") ||
            t.contains("setting") || t.contains("file") || t.contains("chrome") ||
            t.contains("browser") || t.contains("map")
    }.take(6)

    val result = mutableListOf<SmartFolder>()
    if (connect.size >= 2) result += SmartFolder("connect", "Connect", connect)
    if (media.size >= 2) result += SmartFolder("media", "Media", media)
    if (tools.size >= 2) result += SmartFolder("tools", "Tools", tools)

    // Ensure at least 2 real folders on emulators with sparse app names
    if (result.size < 2 && apps.size >= 6) {
        val used = result.flatMap { it.apps.map { app -> app.packageName } }.toSet()
        val remaining = apps.filterNot { it.packageName in used }
        if (remaining.size >= 3) {
            result += SmartFolder("apps_a", "Social", remaining.take(4))
        }
        if (remaining.size >= 6 && result.size < 2) {
            result += SmartFolder("apps_b", "Essentials", remaining.drop(4).take(4))
        }
    }
    return result.take(3)
}
