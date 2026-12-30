package com.raspberry.client.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "raspberry_prefs")

class LauncherRepository(private val context: Context) {

    private object Keys {
        val PACKAGE_NAME = stringPreferencesKey("package_name")
        val GRAPHICS_PRESET = stringPreferencesKey("graphics_preset")
        val RAM_SAVER_MODE = booleanPreferencesKey("ram_saver_mode")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GAME_VERSION_LABEL = stringPreferencesKey("game_version_label")
        val LAST_LAUNCHED_MS = longPreferencesKey("last_launched_ms")
        val MODULES_JSON = stringPreferencesKey("modules_json")
    }

    val stateFlow: Flow<LauncherState> = context.dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val settings = LauncherSettings(
                packageName = prefs[Keys.PACKAGE_NAME] ?: LauncherSettings.DEFAULT_PACKAGE_NAME,
                graphicsPreset = prefs[Keys.GRAPHICS_PRESET]
                    ?.let { raw -> GraphicsPreset.entries.firstOrNull { it.name == raw } }
                    ?: GraphicsPreset.ULTRA_LITE,
                ramSaverMode = prefs[Keys.RAM_SAVER_MODE] ?: true,
                overlayOpacity = (prefs[Keys.OVERLAY_OPACITY] ?: 0.75f).coerceIn(0.2f, 1.0f),
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { raw -> ThemeMode.entries.firstOrNull { it.name == raw } }
                    ?: ThemeMode.DARK,
                gameVersionLabel = prefs[Keys.GAME_VERSION_LABEL] ?: "1.26",
                lastLaunchedMs = (prefs[Keys.LAST_LAUNCHED_MS] ?: 0L).coerceAtLeast(0L)
            )

            val modules = decodeModules(prefs[Keys.MODULES_JSON])
            LauncherState(
                settings = BackupValidator.sanitizeSettings(settings),
                modules = modules
            )
        }

    private fun decodeModules(raw: String?): List<ModuleConfig> {
        if (raw.isNullOrBlank()) return DefaultData.modules()
        return try {
            val decoded = BackupValidator.json.decodeFromString<List<ModuleConfig>>(raw)
            val byId = DefaultData.modules().associateBy { it.id }.toMutableMap()
            for (item in decoded) {
                BackupValidator.sanitizeModule(item)?.let { clean ->
                    byId[clean.id] = clean
                }
            }
            DefaultData.modules().map { byId[it.id] ?: it }
        } catch (_: Exception) {
            DefaultData.modules()
        }
    }

    suspend fun updatePackageName(packageName: String): ValidationResult<String> {
        val result = BackupValidator.validatePackageName(packageName)
        if (result is ValidationResult.Success) {
            context.dataStore.edit { prefs ->
                prefs[Keys.PACKAGE_NAME] = result.value
            }
        }
        return result
    }

    suspend fun updateGraphicsPreset(preset: GraphicsPreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_PRESET] = preset.name
        }
    }

    suspend fun updateRamSaverMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RAM_SAVER_MODE] = enabled
        }
    }

    suspend fun updateOverlayOpacity(opacity: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OVERLAY_OPACITY] = opacity.coerceIn(0.2f, 1.0f)
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun recordLaunchTimestamp(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_LAUNCHED_MS] = timestampMs.coerceAtLeast(0L)
        }
    }

    suspend fun updateModule(updated: ModuleConfig) {
        val sanitized = BackupValidator.sanitizeModule(updated) ?: return
        context.dataStore.edit { prefs ->
            val current = decodeModules(prefs[Keys.MODULES_JSON])
            val next = current.map { if (it.id == sanitized.id) sanitized else it }
            prefs[Keys.MODULES_JSON] = BackupValidator.json.encodeToString(next)
        }
    }

    suspend fun toggleModule(moduleId: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = decodeModules(prefs[Keys.MODULES_JSON])
            val next = current.map { if (it.id == moduleId) it.copy(enabled = enabled) else it }
            prefs[Keys.MODULES_JSON] = BackupValidator.json.encodeToString(next)
        }
    }

    suspend fun exportBackupJson(state: LauncherState): String {
        return BackupValidator.encodeBackup(state.settings, state.modules)
    }

    suspend fun importBackupJson(rawJson: String): ValidationResult<Unit> {
        return when (val result = BackupValidator.decodeAndValidateBackup(rawJson)) {
            is ValidationResult.Error -> result
            is ValidationResult.Success -> {
                val backup = result.value
                context.dataStore.edit { prefs ->
                    prefs[Keys.PACKAGE_NAME] = backup.settings.packageName
                    prefs[Keys.GRAPHICS_PRESET] = backup.settings.graphicsPreset.name
                    prefs[Keys.RAM_SAVER_MODE] = backup.settings.ramSaverMode
                    prefs[Keys.OVERLAY_OPACITY] = backup.settings.overlayOpacity
                    prefs[Keys.THEME_MODE] = backup.settings.themeMode.name
                    prefs[Keys.GAME_VERSION_LABEL] = backup.settings.gameVersionLabel
                    prefs[Keys.LAST_LAUNCHED_MS] = backup.settings.lastLaunchedMs
                    prefs[Keys.MODULES_JSON] = BackupValidator.json.encodeToString(backup.modules)
                }
                ValidationResult.Success(Unit)
            }
        }
    }

    suspend fun resetDefaults() {
        val defaults = DefaultData.settings()
        val defaultModules = DefaultData.modules()
        context.dataStore.edit { prefs ->
            prefs[Keys.PACKAGE_NAME] = defaults.packageName
            prefs[Keys.GRAPHICS_PRESET] = defaults.graphicsPreset.name
            prefs[Keys.RAM_SAVER_MODE] = defaults.ramSaverMode
            prefs[Keys.OVERLAY_OPACITY] = defaults.overlayOpacity
            prefs[Keys.THEME_MODE] = defaults.themeMode.name
            prefs[Keys.GAME_VERSION_LABEL] = defaults.gameVersionLabel
            prefs[Keys.LAST_LAUNCHED_MS] = defaults.lastLaunchedMs
            prefs[Keys.MODULES_JSON] = BackupValidator.json.encodeToString(defaultModules)
        }
    }
}
