package com.example.model

import androidx.compose.ui.graphics.Color
import android.graphics.Color as AndroidColor

enum class DarkIconTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val tileTopArgb: Int,
    val tileBottomArgb: Int,
    val glyphArgb: Int,
    val accentArgb: Int,
    val rimArgb: Int,
    val hasCarbonWeave: Boolean = false,
    val isGlassFinish: Boolean = false,
    val tileAlpha: Float = 1f,
    val rimHighlightArgb: Int = AndroidColor.parseColor("#E6EDF3"),
) {
    SMOKED_GLASS(
        id = "smoked_glass",
        displayName = "Smoked Glass",
        subtitle = "Translucent liquid glass",
        tileTopArgb = AndroidColor.parseColor("#6D747A"),
        tileBottomArgb = AndroidColor.parseColor("#2A3035"),
        glyphArgb = AndroidColor.parseColor("#E6ECF0"),
        accentArgb = AndroidColor.parseColor("#DCE6EE"),
        rimArgb = AndroidColor.parseColor("#8A959E"),
        isGlassFinish = true,
        tileAlpha = 0.56f,
        rimHighlightArgb = AndroidColor.parseColor("#F5F9FC"),
    ),
    CRYSTAL_GLASS(
        id = "crystal_glass",
        displayName = "Crystal Frost",
        subtitle = "Clear icy frosted glass",
        tileTopArgb = AndroidColor.parseColor("#B8C4CE"),
        tileBottomArgb = AndroidColor.parseColor("#56616B"),
        glyphArgb = AndroidColor.parseColor("#F8FAFC"),
        accentArgb = AndroidColor.parseColor("#E2E8F0"),
        rimArgb = AndroidColor.parseColor("#CBD5E1"),
        isGlassFinish = true,
        tileAlpha = 0.44f,
        rimHighlightArgb = AndroidColor.parseColor("#FFFFFF"),
    ),
    MIST_GLASS(
        id = "mist_glass",
        displayName = "Sage Mist",
        subtitle = "Foggy lakeside glass",
        tileTopArgb = AndroidColor.parseColor("#5A6E6C"),
        tileBottomArgb = AndroidColor.parseColor("#232E2D"),
        glyphArgb = AndroidColor.parseColor("#E2ECEA"),
        accentArgb = AndroidColor.parseColor("#A7C4BE"),
        rimArgb = AndroidColor.parseColor("#7D9490"),
        isGlassFinish = true,
        tileAlpha = 0.58f,
        rimHighlightArgb = AndroidColor.parseColor("#ECF5F3"),
    ),
    OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidian",
        subtitle = "True pitch-black OLED",
        tileTopArgb = AndroidColor.parseColor("#0B0D11"),
        tileBottomArgb = AndroidColor.parseColor("#020203"),
        glyphArgb = AndroidColor.parseColor("#F1F5F9"),
        accentArgb = AndroidColor.parseColor("#7DD3FC"),
        rimArgb = AndroidColor.parseColor("#2A303C"),
    ),
    TITANIUM(
        id = "titanium",
        displayName = "Titanium",
        subtitle = "Brushed S26 frame",
        tileTopArgb = AndroidColor.parseColor("#2A303A"),
        tileBottomArgb = AndroidColor.parseColor("#111419"),
        glyphArgb = AndroidColor.parseColor("#E8EDF5"),
        accentArgb = AndroidColor.parseColor("#CBD5E1"),
        rimArgb = AndroidColor.parseColor("#475163"),
    ),
    CARBON(
        id = "carbon",
        displayName = "Carbon",
        subtitle = "Matte woven stealth",
        tileTopArgb = AndroidColor.parseColor("#171A21"),
        tileBottomArgb = AndroidColor.parseColor("#0A0C0F"),
        glyphArgb = AndroidColor.parseColor("#D5DCE6"),
        accentArgb = AndroidColor.parseColor("#94A3B8"),
        rimArgb = AndroidColor.parseColor("#323845"),
        hasCarbonWeave = true,
    ),
    AMBER_DUSK(
        id = "amber_dusk",
        displayName = "Amber Dusk",
        subtitle = "Warm bronze & gold",
        tileTopArgb = AndroidColor.parseColor("#1E160D"),
        tileBottomArgb = AndroidColor.parseColor("#0B0704"),
        glyphArgb = AndroidColor.parseColor("#F5C77E"),
        accentArgb = AndroidColor.parseColor("#F59E0B"),
        rimArgb = AndroidColor.parseColor("#543A1C"),
    ),
    SLATE_FROST(
        id = "slate_frost",
        displayName = "Slate Frost",
        subtitle = "Anodized ice blue",
        tileTopArgb = AndroidColor.parseColor("#12202E"),
        tileBottomArgb = AndroidColor.parseColor("#070C12"),
        glyphArgb = AndroidColor.parseColor("#7DD3FC"),
        accentArgb = AndroidColor.parseColor("#38BDF8"),
        rimArgb = AndroidColor.parseColor("#274966"),
    ),
    CRIMSON(
        id = "crimson",
        displayName = "Crimson",
        subtitle = "Burgundy eclipse glow",
        tileTopArgb = AndroidColor.parseColor("#210D14"),
        tileBottomArgb = AndroidColor.parseColor("#0A0406"),
        glyphArgb = AndroidColor.parseColor("#FB7185"),
        accentArgb = AndroidColor.parseColor("#F43F5E"),
        rimArgb = AndroidColor.parseColor("#562131"),
    ),
    EMERALD(
        id = "emerald",
        displayName = "Emerald",
        subtitle = "Obsidian jade signal",
        tileTopArgb = AndroidColor.parseColor("#0C201A"),
        tileBottomArgb = AndroidColor.parseColor("#040B09"),
        glyphArgb = AndroidColor.parseColor("#34D399"),
        accentArgb = AndroidColor.parseColor("#10B981"),
        rimArgb = AndroidColor.parseColor("#1A4F3E"),
    ),
    VIOLET_VOID(
        id = "violet_void",
        displayName = "Violet Void",
        subtitle = "Deep indigo nebula",
        tileTopArgb = AndroidColor.parseColor("#19102A"),
        tileBottomArgb = AndroidColor.parseColor("#08050E"),
        glyphArgb = AndroidColor.parseColor("#C4B5FD"),
        accentArgb = AndroidColor.parseColor("#A78BFA"),
        rimArgb = AndroidColor.parseColor("#3F2A66"),
    );

    val tileTopColor: Color get() = Color(tileTopArgb)
    val tileBottomColor: Color get() = Color(tileBottomArgb)
    val glyphColor: Color get() = Color(glyphArgb)
    val accentColor: Color get() = Color(accentArgb)
    val rimColor: Color get() = Color(rimArgb)
    val rimHighlightColor: Color get() = Color(rimHighlightArgb)

    companion object {
        fun fromId(id: String?): DarkIconTheme =
            entries.firstOrNull { it.id == id } ?: SMOKED_GLASS
    }
}

enum class IconShape(val id: String, val displayName: String) {
    SQUIRCLE("squircle", "Squircle"),
    CIRCLE("circle", "Circle"),
    ROUNDED("rounded", "Rounded"),
    TEARDROP("teardrop", "Teardrop");

    companion object {
        fun fromId(id: String?): IconShape =
            entries.firstOrNull { it.id == id } ?: SQUIRCLE
    }
}

enum class LauncherBackdrop(val id: String, val displayName: String) {
    MIST_LAKE("mist_lake", "Mist"),
    OLED_BLACK("oled_black", "OLED"),
    SLATE_DUSK("slate_dusk", "Slate");

    companion object {
        fun fromId(id: String?): LauncherBackdrop =
            entries.firstOrNull { it.id == id } ?: MIST_LAKE
    }
}

enum class AutoApplyMode(val id: String, val displayName: String, val description: String) {
    AUTO_AND_NOTIFY(
        "auto_notify",
        "Auto-apply & notify",
        "Generate dark icon right away and send a subtle alert to pin or inspect.",
    ),
    AUTO_SILENT(
        "auto_silent",
        "Auto-apply silently",
        "Theme newly installed apps automatically in the background with no alerts.",
    ),
    NOTIFY_ONLY(
        "notify_only",
        "Ask before theming",
        "Detect new apps and notify you before applying a dark icon override.",
    );

    companion object {
        fun fromId(id: String?): AutoApplyMode =
            entries.firstOrNull { it.id == id } ?: AUTO_AND_NOTIFY
    }
}

data class IconStyleConfig(
    val theme: DarkIconTheme = DarkIconTheme.SMOKED_GLASS,
    val shape: IconShape = IconShape.SQUIRCLE,
    val showRim: Boolean = true,
    val monochromeStrength: Float = 0.96f,
    val iconScale: Float = 0.68f,
    val glowIntensity: Float = 0.42f,
) {
    fun cacheKey(packageName: String, sizePx: Int, keepOriginal: Boolean): String =
        "$packageName|${theme.id}|${shape.id}|$showRim|${(monochromeStrength * 100).toInt()}|" +
            "${(iconScale * 100).toInt()}|${(glowIntensity * 100).toInt()}|$sizePx|$keepOriginal"
}

data class InstalledAppUi(
    val packageName: String,
    val label: String,
    val versionName: String,
    val isNewAutoDetected: Boolean,
    val customThemeId: String?,
    val keepOriginal: Boolean,
    val isPinned: Boolean,
    val firstSeenAt: Long,
    val lastUpdatedAt: Long,
) {
    fun resolvedTheme(globalTheme: DarkIconTheme): DarkIconTheme =
        if (customThemeId != null) DarkIconTheme.fromId(customThemeId) else globalTheme
}
