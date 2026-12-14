package com.zilboard.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zilboard_settings")

enum class AppAccentTheme(val label: String, val colorHex: Long) {
    CLASSIC_BLUE("Biru Klasik", 0xFF1D4ED8),
    EMERALD_GREEN("Hijau Zamrud", 0xFF047857),
    MODERN_INDIGO("Nila Modern", 0xFF4338CA),
    WARM_GOLD("Emas Hangat", 0xFFB45309)
}

data class UserSettings(
    val isEncryptionEnabled: Boolean = true,
    val autoDeleteDays: Int = 0,
    val isAppLockEnabled: Boolean = false,
    val pinHash: String = "",
    val isBiometricEnabled: Boolean = false,
    val isQuickNotificationEnabled: Boolean = false,
    val ignoreSensitiveClipboard: Boolean = true,
    val isAntiScreenshotEnabled: Boolean = false,
    val isDarkTheme: Boolean = true,
    val accentTheme: AppAccentTheme = AppAccentTheme.CLASSIC_BLUE
)

class ZilBoardPreferences(private val context: Context) {

    private object Keys {
        val ENCRYPTION_ENABLED = booleanPreferencesKey("encryption_enabled")
        val AUTO_DELETE_DAYS = intPreferencesKey("auto_delete_days")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val QUICK_NOTIFICATION_ENABLED = booleanPreferencesKey("quick_notification_enabled")
        val IGNORE_SENSITIVE = booleanPreferencesKey("ignore_sensitive_clipboard")
        val ANTI_SCREENSHOT = booleanPreferencesKey("anti_screenshot_enabled")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val savedThemeName = prefs[Keys.ACCENT_THEME]
        val parsedAccent = AppAccentTheme.entries.find { it.name == savedThemeName }
            ?: AppAccentTheme.CLASSIC_BLUE

        UserSettings(
            isEncryptionEnabled = prefs[Keys.ENCRYPTION_ENABLED] ?: true,
            autoDeleteDays = prefs[Keys.AUTO_DELETE_DAYS] ?: 0,
            isAppLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            isBiometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            isQuickNotificationEnabled = prefs[Keys.QUICK_NOTIFICATION_ENABLED] ?: false,
            ignoreSensitiveClipboard = prefs[Keys.IGNORE_SENSITIVE] ?: true,
            isAntiScreenshotEnabled = prefs[Keys.ANTI_SCREENSHOT] ?: false,
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            accentTheme = parsedAccent
        )
    }

    suspend fun getCurrentSettings(): UserSettings {
        return settingsFlow.first()
    }

    suspend fun setEncryptionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENCRYPTION_ENABLED] = enabled }
    }

    suspend fun setAutoDeleteDays(days: Int) {
        context.dataStore.edit { it[Keys.AUTO_DELETE_DAYS] = days }
    }

    suspend fun setAppLock(enabled: Boolean, pinHash: String) {
        context.dataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.PIN_HASH] = pinHash
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setQuickNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUICK_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setIgnoreSensitiveClipboard(ignore: Boolean) {
        context.dataStore.edit { it[Keys.IGNORE_SENSITIVE] = ignore }
    }

    suspend fun setAntiScreenshotEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANTI_SCREENSHOT] = enabled }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = isDark }
    }

    suspend fun setAccentTheme(theme: AppAccentTheme) {
        context.dataStore.edit { it[Keys.ACCENT_THEME] = theme.name }
    }
}