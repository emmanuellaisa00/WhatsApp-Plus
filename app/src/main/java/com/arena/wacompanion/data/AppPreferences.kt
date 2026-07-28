package com.arena.wacompanion.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arena.wacompanion.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "companion_settings")

enum class MessagingMode { PERSONAL_WEB, BUSINESS_INBOX }

data class AppSettings(
    val onboardingComplete: Boolean = false,
    val messagingMode: MessagingMode = MessagingMode.PERSONAL_WEB,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val compactMode: Boolean = false,
    val reduceMotion: Boolean = false,
    val appLock: Boolean = false,
    val autoLockMinutes: Int = 5,
    val hideRecents: Boolean = true,
    val blurMedia: Boolean = false,
    val hideDownloadsFromGallery: Boolean = true,
    val clearOnLogout: Boolean = true,
    val blockScreenshots: Boolean = false,
    val notifications: Boolean = false
)

@Singleton
class AppPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    private object Keys {
        val onboarded = booleanPreferencesKey("onboarded")
        val messagingMode = stringPreferencesKey("messaging_mode")
        val theme = stringPreferencesKey("theme")
        val dynamic = booleanPreferencesKey("dynamic")
        val compact = booleanPreferencesKey("compact")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val appLock = booleanPreferencesKey("app_lock")
        val autoLock = intPreferencesKey("auto_lock")
        val hideRecents = booleanPreferencesKey("hide_recents")
        val blurMedia = booleanPreferencesKey("blur_media")
        val hideGallery = booleanPreferencesKey("hide_gallery")
        val clearLogout = booleanPreferencesKey("clear_logout")
        val blockScreenshots = booleanPreferencesKey("block_screenshots")
        val notifications = booleanPreferencesKey("notifications")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.catch { emit(emptyPreferences()) }.map { p ->
        AppSettings(
            onboardingComplete = p[Keys.onboarded] ?: false,
            messagingMode = runCatching { MessagingMode.valueOf(p[Keys.messagingMode] ?: MessagingMode.PERSONAL_WEB.name) }.getOrDefault(MessagingMode.PERSONAL_WEB),
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.theme] ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM),
            dynamicColor = p[Keys.dynamic] ?: true,
            compactMode = p[Keys.compact] ?: false,
            reduceMotion = p[Keys.reduceMotion] ?: false,
            appLock = p[Keys.appLock] ?: false,
            autoLockMinutes = p[Keys.autoLock] ?: 5,
            hideRecents = p[Keys.hideRecents] ?: true,
            blurMedia = p[Keys.blurMedia] ?: false,
            hideDownloadsFromGallery = p[Keys.hideGallery] ?: true,
            clearOnLogout = p[Keys.clearLogout] ?: true,
            blockScreenshots = p[Keys.blockScreenshots] ?: false,
            // On Android 13+, keep this off until the user explicitly grants notification permission.
            notifications = p[Keys.notifications] ?: false
        )
    }

    suspend fun setOnboardingComplete(value: Boolean) = context.settingsDataStore.edit { it[Keys.onboarded] = value }
    suspend fun setMessagingMode(value: MessagingMode) = context.settingsDataStore.edit { it[Keys.messagingMode] = value.name }
    suspend fun setTheme(value: ThemeMode) = context.settingsDataStore.edit { it[Keys.theme] = value.name }
    suspend fun setDynamicColor(value: Boolean) = context.settingsDataStore.edit { it[Keys.dynamic] = value }
    suspend fun setCompactMode(value: Boolean) = context.settingsDataStore.edit { it[Keys.compact] = value }
    suspend fun setReduceMotion(value: Boolean) = context.settingsDataStore.edit { it[Keys.reduceMotion] = value }
    suspend fun setAppLock(value: Boolean) = context.settingsDataStore.edit { it[Keys.appLock] = value }
    suspend fun setAutoLock(value: Int) = context.settingsDataStore.edit { it[Keys.autoLock] = value }
    suspend fun setHideRecents(value: Boolean) = context.settingsDataStore.edit { it[Keys.hideRecents] = value }
    suspend fun setBlurMedia(value: Boolean) = context.settingsDataStore.edit { it[Keys.blurMedia] = value }
    suspend fun setHideGallery(value: Boolean) = context.settingsDataStore.edit { it[Keys.hideGallery] = value }
    suspend fun setClearOnLogout(value: Boolean) = context.settingsDataStore.edit { it[Keys.clearLogout] = value }
    suspend fun setBlockScreenshots(value: Boolean) = context.settingsDataStore.edit { it[Keys.blockScreenshots] = value }
    suspend fun setNotifications(value: Boolean) = context.settingsDataStore.edit { it[Keys.notifications] = value }
}
