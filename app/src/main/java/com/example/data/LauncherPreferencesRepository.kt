package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore by preferencesDataStore(name = "calculadora_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class IconShapeMode { SQUIRCLE, CIRCLE, ROUNDED }

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wallpaperId: String = "cobalt",
    val customWallpaperUri: String? = null,
    val iconShape: IconShapeMode = IconShapeMode.SQUIRCLE,
    val gridColumns: Int = 4,
    val showLabels: Boolean = true,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val biometricEnabled: Boolean = true,
    val openHomeOnAppLaunch: Boolean = false,
    val secretPinInCalc: Boolean = true,
    val wasDefaultLauncher: Boolean = false
) {
    val isPinConfigured: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
}

class LauncherPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val OPEN_HOME_ON_APP_LAUNCH = booleanPreferencesKey("open_home_on_app_launch")
        val SECRET_PIN_IN_CALC = booleanPreferencesKey("secret_pin_in_calc")
        val WAS_DEFAULT_LAUNCHER = booleanPreferencesKey("was_default_launcher")
    }

    val preferencesFlow: Flow<UserPreferences> = context.launcherDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val shapeName = prefs[Keys.ICON_SHAPE] ?: IconShapeMode.SQUIRCLE.name
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM),
            wallpaperId = prefs[Keys.WALLPAPER_ID] ?: "cobalt",
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            iconShape = runCatching { IconShapeMode.valueOf(shapeName) }.getOrDefault(IconShapeMode.SQUIRCLE),
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            pinHash = prefs[Keys.PIN_HASH],
            pinSalt = prefs[Keys.PIN_SALT],
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            openHomeOnAppLaunch = prefs[Keys.OPEN_HOME_ON_APP_LAUNCH] ?: false,
            secretPinInCalc = prefs[Keys.SECRET_PIN_IN_CALC] ?: true,
            wasDefaultLauncher = prefs[Keys.WAS_DEFAULT_LAUNCHER] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.launcherDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setWallpaper(wallpaperId: String, customUri: String? = null) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER_ID] = wallpaperId
            if (customUri != null) {
                it[Keys.CUSTOM_WALLPAPER_URI] = customUri
            } else if (wallpaperId != "custom") {
                it.remove(Keys.CUSTOM_WALLPAPER_URI)
            }
        }
    }

    suspend fun setIconShape(shape: IconShapeMode) {
        context.launcherDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun setGridColumns(columns: Int) {
        context.launcherDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun setShowLabels(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun setPin(hash: String, salt: String) {
        context.launcherDataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPin() {
        context.launcherDataStore.edit {
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setOpenHomeOnAppLaunch(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.OPEN_HOME_ON_APP_LAUNCH] = enabled }
    }

    suspend fun setSecretPinInCalc(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SECRET_PIN_IN_CALC] = enabled }
    }

    suspend fun setWasDefaultLauncher(value: Boolean) {
        context.launcherDataStore.edit { it[Keys.WAS_DEFAULT_LAUNCHER] = value }
    }

    suspend fun resetAppearanceAndLauncherPrefs() {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = ThemeMode.SYSTEM.name
            prefs[Keys.WALLPAPER_ID] = "cobalt"
            prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            prefs[Keys.ICON_SHAPE] = IconShapeMode.SQUIRCLE.name
            prefs[Keys.GRID_COLUMNS] = 4
            prefs[Keys.SHOW_LABELS] = true
            prefs[Keys.OPEN_HOME_ON_APP_LAUNCH] = false
            prefs[Keys.SECRET_PIN_IN_CALC] = true
        }
    }
}
