package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AutoApplyMode
import com.example.model.DarkIconTheme
import com.example.model.IconShape
import com.example.model.IconStyleConfig
import com.example.model.LauncherBackdrop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.obsidianDataStore: DataStore<Preferences> by preferencesDataStore(name = "obsidian_prefs")

data class ObsidianPreferences(
    val styleConfig: IconStyleConfig = IconStyleConfig(),
    val autoDetectEnabled: Boolean = true,
    val backgroundScanEnabled: Boolean = true,
    val autoApplyMode: AutoApplyMode = AutoApplyMode.AUTO_AND_NOTIFY,
    val oneClickApply: Boolean = true,
    val launcherBackdrop: LauncherBackdrop = LauncherBackdrop.MIST_LAKE,
    val lastChangeSequence: Int = 0,
    val lastScanTimestamp: Long = 0L,
    val hasInitialBaseline: Boolean = false,
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME = stringPreferencesKey("active_theme")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val SHOW_RIM = booleanPreferencesKey("show_rim")
        val MONO_STRENGTH = floatPreferencesKey("mono_strength")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val AUTO_DETECT_ENABLED = booleanPreferencesKey("auto_detect_enabled")
        val BACKGROUND_SCAN_ENABLED = booleanPreferencesKey("background_scan_enabled")
        val AUTO_APPLY_MODE = stringPreferencesKey("auto_apply_mode")
        val ONE_CLICK_APPLY = booleanPreferencesKey("one_click_apply")
        val LAUNCHER_BACKDROP = stringPreferencesKey("launcher_backdrop")
        val LAST_CHANGE_SEQ = intPreferencesKey("last_change_seq")
        val LAST_SCAN_TS = longPreferencesKey("last_scan_ts")
        val HAS_BASELINE = booleanPreferencesKey("has_baseline")
    }

    val preferencesFlow: Flow<ObsidianPreferences> = context.obsidianDataStore.data.map { prefs ->
        ObsidianPreferences(
            styleConfig = IconStyleConfig(
                theme = DarkIconTheme.fromId(prefs[Keys.ACTIVE_THEME]),
                shape = IconShape.fromId(prefs[Keys.ICON_SHAPE]),
                showRim = prefs[Keys.SHOW_RIM] ?: true,
                monochromeStrength = prefs[Keys.MONO_STRENGTH] ?: 0.96f,
                iconScale = prefs[Keys.ICON_SCALE] ?: 0.68f,
                glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.42f,
            ),
            autoDetectEnabled = prefs[Keys.AUTO_DETECT_ENABLED] ?: true,
            backgroundScanEnabled = prefs[Keys.BACKGROUND_SCAN_ENABLED] ?: true,
            autoApplyMode = AutoApplyMode.fromId(prefs[Keys.AUTO_APPLY_MODE]),
            oneClickApply = prefs[Keys.ONE_CLICK_APPLY] ?: true,
            launcherBackdrop = LauncherBackdrop.fromId(prefs[Keys.LAUNCHER_BACKDROP]),
            lastChangeSequence = prefs[Keys.LAST_CHANGE_SEQ] ?: 0,
            lastScanTimestamp = prefs[Keys.LAST_SCAN_TS] ?: 0L,
            hasInitialBaseline = prefs[Keys.HAS_BASELINE] ?: false,
        )
    }

    suspend fun getSnapshot(): ObsidianPreferences = preferencesFlow.first()

    suspend fun saveStyleConfig(config: IconStyleConfig) {
        context.obsidianDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_THEME] = config.theme.id
            prefs[Keys.ICON_SHAPE] = config.shape.id
            prefs[Keys.SHOW_RIM] = config.showRim
            prefs[Keys.MONO_STRENGTH] = config.monochromeStrength
            prefs[Keys.ICON_SCALE] = config.iconScale
            prefs[Keys.GLOW_INTENSITY] = config.glowIntensity
        }
    }

    suspend fun setActiveTheme(theme: DarkIconTheme) {
        context.obsidianDataStore.edit { it[Keys.ACTIVE_THEME] = theme.id }
    }

    suspend fun setOneClickApply(enabled: Boolean) {
        context.obsidianDataStore.edit { it[Keys.ONE_CLICK_APPLY] = enabled }
    }

    suspend fun setLauncherBackdrop(backdrop: LauncherBackdrop) {
        context.obsidianDataStore.edit { it[Keys.LAUNCHER_BACKDROP] = backdrop.id }
    }

    suspend fun setAutoDetectEnabled(enabled: Boolean) {
        context.obsidianDataStore.edit { it[Keys.AUTO_DETECT_ENABLED] = enabled }
    }

    suspend fun setBackgroundScanEnabled(enabled: Boolean) {
        context.obsidianDataStore.edit { it[Keys.BACKGROUND_SCAN_ENABLED] = enabled }
    }

    suspend fun setAutoApplyMode(mode: AutoApplyMode) {
        context.obsidianDataStore.edit { it[Keys.AUTO_APPLY_MODE] = mode.id }
    }

    suspend fun updateScanState(sequenceNumber: Int, timestamp: Long, hasBaseline: Boolean) {
        context.obsidianDataStore.edit { prefs ->
            prefs[Keys.LAST_CHANGE_SEQ] = sequenceNumber
            prefs[Keys.LAST_SCAN_TS] = timestamp
            prefs[Keys.HAS_BASELINE] = hasBaseline
        }
    }
}
