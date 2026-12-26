package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.IconThemeEngine
import com.example.model.DarkIconTheme
import com.example.model.IconShape
import com.example.model.IconStyleConfig
import com.example.model.InstalledAppUi
import com.example.model.LauncherBackdrop
import com.example.ui.ObsidianUiState
import com.example.ui.components.GlassFolderIcon
import com.example.ui.components.ThemedAppIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ThemesStudioScreen(
    state: ObsidianUiState,
    iconEngine: IconThemeEngine,
    onSelectTheme: (DarkIconTheme) -> Unit,
    onSelectShape: (IconShape) -> Unit,
    onToggleRim: (Boolean) -> Unit,
    onMonochromeChange: (Float) -> Unit,
    onScaleChange: (Float) -> Unit,
    onGlowChange: (Float) -> Unit,
    onToggleOneClickApply: (Boolean) -> Unit,
    onApplyTheme: () -> Unit,
    onResetDraft: () -> Unit,
    onPreviewLauncher: () -> Unit,
    onOpenGuide: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenAutoDetectTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = state.previewConfig
    val showcase = state.showcaseApps

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Atmospheric Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "OBSIDIAN",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Dark Icon Studio • S26 Ultra",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onPreviewLauncher,
                        modifier = Modifier.testTag("preview_launcher_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Preview dark launcher",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("open_guide_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = "One UI setup guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Hero Banner with live OLED / Liquid Glass Dock Preview
        item {
            HeroShowcaseBanner(
                config = config,
                showcaseApps = showcase,
                iconEngine = iconEngine,
                isDefaultHome = state.isDefaultHome,
                backdrop = state.preferences.launcherBackdrop,
                onPreviewLauncher = onPreviewLauncher,
            )
        }

        // 1-Click Icon Pack Switcher Control + Honest Launcher Status
        item {
            OneClickApplyCard(
                enabled = state.preferences.oneClickApply,
                isDefaultHome = state.isDefaultHome,
                launcherName = state.currentLauncher?.displayName ?: "System Launcher",
                onToggle = onToggleOneClickApply,
                onOpenGuide = onOpenGuide,
            )
        }

        // Quick Telemetry Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatusPillCard(
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = if (state.preferences.autoDetectEnabled) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = "Auto-Detect",
                    value = if (state.preferences.autoDetectEnabled) "Active" else "Paused",
                    accentColor = if (state.preferences.autoDetectEnabled) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = onOpenAutoDetectTab,
                )
                StatusPillCard(
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = "Apps Ready",
                    value = "${state.apps.size}",
                    accentColor = MaterialTheme.colorScheme.onBackground,
                )
                StatusPillCard(
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = "Last Scan",
                    value = formatShortTime(state.preferences.lastScanTimestamp),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenAutoDetectTab,
                )
            }
        }

        // Primary Action Strip (Apply / Set Default Home)
        item {
            AnimatedVisibility(
                visible = state.hasUnsavedChanges,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Previewing ${config.theme.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Tap apply to update cached icons & launcher",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onResetDraft,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Revert", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onApplyTheme,
                                enabled = !state.isApplying,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("apply_theme_button"),
                            ) {
                                if (state.isApplying) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Text("Apply", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onApplyTheme,
                    enabled = !state.isApplying,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("apply_all_primary_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (state.isApplying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.hasUnsavedChanges) "Apply ${config.theme.displayName}" else "Rebuild Dark Cache",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onSetDefaultHome,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("set_default_home_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isDefaultHome) "Home Active" else "Set Home",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // Theme Gallery Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Icon Packs",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = if (state.preferences.oneClickApply) "Tap any pack to apply" else "${DarkIconTheme.entries.size} finishes",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.preferences.oneClickApply) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2-column theme grid inside LazyColumn
        val themePairs = DarkIconTheme.entries.chunked(2)
        items(themePairs) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (theme in pair) {
                    ThemePreviewCard(
                        theme = theme,
                        isSelected = config.theme == theme,
                        isApplied = state.preferences.styleConfig.theme == theme,
                        baseConfig = config,
                        showcaseApps = showcase,
                        iconEngine = iconEngine,
                        onClick = { onSelectTheme(theme) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Shape & Finish Customizer
        item {
            ShapeAndFinishCard(
                config = config,
                onSelectShape = onSelectShape,
                onToggleRim = onToggleRim,
                onMonochromeChange = onMonochromeChange,
                onScaleChange = onScaleChange,
                onGlowChange = onGlowChange,
            )
        }
    }
}

@Composable
private fun HeroShowcaseBanner(
    config: IconStyleConfig,
    showcaseApps: List<InstalledAppUi>,
    iconEngine: IconThemeEngine,
    isDefaultHome: Boolean,
    backdrop: LauncherBackdrop,
    onPreviewLauncher: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_obsidian_1798252005871)
    } else {
        null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onPreviewLauncher)
            .testTag("hero_showcase_banner"),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            1.dp,
            if (config.theme.isGlassFinish) Color.White.copy(alpha = 0.34f)
            else config.theme.rimColor.copy(alpha = 0.85f),
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (config.theme.isGlassFinish) {
                LauncherBackdropCanvas(
                    backdrop = if (backdrop == LauncherBackdrop.OLED_BLACK) LauncherBackdrop.MIST_LAKE else backdrop,
                    theme = config.theme,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AsyncImage(
                    model = R.drawable.img_hero_obsidian_1798252005871,
                    contentDescription = "Obsidian dark titanium artwork",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Subtle scrim so icons stay crisp and legible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = if (config.theme.isGlassFinish) 0.14f else 0.25f),
                                0.55f to Color.Black.copy(alpha = if (config.theme.isGlassFinish) 0.10f else 0.45f),
                                1.0f to Color.Black.copy(alpha = if (config.theme.isGlassFinish) 0.52f else 0.88f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.46f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (config.theme.isGlassFinish) Color.White.copy(alpha = 0.4f)
                            else config.theme.accentColor.copy(alpha = 0.45f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(config.theme.accentColor),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${config.theme.displayName.uppercase()} • ${config.shape.displayName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.46f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (isDefaultHome) "HOME LIVE" else "TRY 1-CLICK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                // Live mini dock preview with a real frosted glass folder + installed apps
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = if (config.theme.isGlassFinish) 0.24f else 0.52f),
                    border = BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = if (config.theme.isGlassFinish) 0.22f else 0.12f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showcaseApps.isEmpty()) {
                            Text(
                                text = "Scanning installed apps…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            if (config.theme.isGlassFinish && showcaseApps.size >= 3) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    GlassFolderIcon(
                                        engine = iconEngine,
                                        packageNames = showcaseApps.map { it.packageName },
                                        contentDescription = "Sample glass folder",
                                        config = config,
                                        size = 48.dp,
                                        renderSizePx = 160,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Folder",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                    )
                                }
                            }
                            val dockPreview = if (config.theme.isGlassFinish && showcaseApps.size >= 3) {
                                showcaseApps.take(3)
                            } else {
                                showcaseApps
                            }
                            dockPreview.forEach { app ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ThemedAppIcon(
                                        engine = iconEngine,
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        config = config,
                                        size = 48.dp,
                                        renderSizePx = 160,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(60.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
private fun OneClickApplyCard(
    enabled: Boolean,
    isDefaultHome: Boolean,
    launcherName: String,
    onToggle: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenGuide),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isDefaultHome) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "1-Click Icon Pack Switch",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isDefaultHome) {
                        "Live on Obsidian Home • Tap any pack to swap"
                    } else {
                        "On $launcherName • Tap for Home/Theme Park info"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDefaultHome) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("toggle_one_click_apply"),
            )
        }
    }
}

@Composable
private fun StatusPillCard(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                icon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: DarkIconTheme,
    isSelected: Boolean,
    isApplied: Boolean,
    baseConfig: IconStyleConfig,
    showcaseApps: List<InstalledAppUi>,
    iconEngine: IconThemeEngine,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardConfig = baseConfig.copy(theme = theme)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) theme.accentColor else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // 2x2 live mini icon preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (theme.isGlassFinish) {
                                listOf(
                                    Color(0xFF4B5557),
                                    Color(0xFF2B3837),
                                )
                            } else {
                                listOf(
                                    theme.tileTopColor.copy(alpha = 0.5f),
                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                )
                            },
                        ),
                    )
                    .padding(10.dp),
            ) {
                if (theme.isGlassFinish) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Text(
                            text = "GLASS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (showcaseApps.isEmpty()) {
                    // Geometric color swatch fallback before apps load
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.tileTopColor)
                                .border(1.dp, theme.rimColor, RoundedCornerShape(12.dp)),
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val rows = showcaseApps.take(4).chunked(2)
                        rows.forEach { rowApps ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                rowApps.forEach { app ->
                                    ThemedAppIcon(
                                        engine = iconEngine,
                                        packageName = app.packageName,
                                        contentDescription = "${app.label} in ${theme.displayName}",
                                        config = cardConfig,
                                        size = 42.dp,
                                        renderSizePx = 128,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) theme.accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(theme.accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                } else if (isApplied) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShapeAndFinishCard(
    config: IconStyleConfig,
    onSelectShape: (IconShape) -> Unit,
    onToggleRim: (Boolean) -> Unit,
    onMonochromeChange: (Float) -> Unit,
    onScaleChange: (Float) -> Unit,
    onGlowChange: (Float) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Shape & Finish",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Spacer(Modifier.height(14.dp))

            // Shape Selector Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(IconShape.entries, key = { it.id }) { shape ->
                    val selected = config.shape == shape
                    Surface(
                        onClick = { onSelectShape(shape) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("shape_chip_${shape.id}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(
                                text = shape.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Rim toggle row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Metallic Edge Rim", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Crisp titanium border highlight for OLED contrast",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.showRim,
                    onCheckedChange = onToggleRim,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("toggle_metallic_rim"),
                )
            }

            Spacer(Modifier.height(10.dp))

            FinishSliderRow(
                label = "Monochrome Tint",
                valueText = "${(config.monochromeStrength * 100).toInt()}%",
                value = config.monochromeStrength,
                range = 0f..1f,
                onValueChange = onMonochromeChange,
            )
            FinishSliderRow(
                label = "Glyph Scale",
                valueText = "${(config.iconScale * 100).toInt()}%",
                value = config.iconScale,
                range = 0.48f..0.86f,
                onValueChange = onScaleChange,
            )
            FinishSliderRow(
                label = "Top Glow",
                valueText = "${(config.glowIntensity * 100).toInt()}%",
                value = config.glowIntensity,
                range = 0f..1f,
                onValueChange = onGlowChange,
            )
        }
    }
}

@Composable
private fun FinishSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        )
    }
}

private fun formatShortTime(timestamp: Long): String {
    if (timestamp <= 0L) return "Now"
    val diffMs = System.currentTimeMillis() - timestamp
    return when {
        diffMs < 60_000L -> "Just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L}m ago"
        diffMs < 86_400_000L -> "${diffMs / 3_600_000L}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
