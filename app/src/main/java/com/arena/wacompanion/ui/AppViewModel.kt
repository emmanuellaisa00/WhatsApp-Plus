package com.arena.wacompanion.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arena.wacompanion.data.AppPreferences
import com.arena.wacompanion.data.AppSettings
import com.arena.wacompanion.data.DownloadRepository
import com.arena.wacompanion.data.MessagingMode
import com.arena.wacompanion.data.PrivacyStorageReport
import com.arena.wacompanion.data.SessionStore
import com.arena.wacompanion.data.StoragePrivacyManager
import com.arena.wacompanion.data.local.DownloadEntity
import com.arena.wacompanion.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val sessionStore: SessionStore,
    private val downloadRepository: DownloadRepository,
    private val storagePrivacyManager: StoragePrivacyManager
) : ViewModel() {
    val settings: StateFlow<AppSettings> = preferences.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings()
    )
    val session = sessionStore.state
    val downloads: StateFlow<List<DownloadEntity>> = downloadRepository.observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    private val _privacyReport = MutableStateFlow<PrivacyStorageReport?>(null)
    val privacyReport = _privacyReport.asStateFlow()

    fun finishOnboarding() = viewModelScope.launch { preferences.setOnboardingComplete(true) }
    fun setMessagingMode(value: MessagingMode) = viewModelScope.launch { preferences.setMessagingMode(value) }
    fun setTheme(value: ThemeMode) = viewModelScope.launch { preferences.setTheme(value) }
    fun setDynamicColor(value: Boolean) = viewModelScope.launch { preferences.setDynamicColor(value) }
    fun setCompactMode(value: Boolean) = viewModelScope.launch { preferences.setCompactMode(value) }
    fun setReduceMotion(value: Boolean) = viewModelScope.launch { preferences.setReduceMotion(value) }
    fun setAppLock(value: Boolean) = viewModelScope.launch { preferences.setAppLock(value) }
    fun setAutoLock(value: Int) = viewModelScope.launch { preferences.setAutoLock(value) }
    fun setHideRecents(value: Boolean) = viewModelScope.launch { preferences.setHideRecents(value) }
    fun setBlurMedia(value: Boolean) = viewModelScope.launch { preferences.setBlurMedia(value) }
    fun setHideGallery(value: Boolean) = viewModelScope.launch {
        preferences.setHideGallery(value)
        storagePrivacyManager.applyGalleryVisibility(value)
    }
    fun refreshPrivacyReport() = viewModelScope.launch { _privacyReport.value = storagePrivacyManager.report() }
    fun setClearOnLogout(value: Boolean) = viewModelScope.launch { preferences.setClearOnLogout(value) }
    fun setBlockScreenshots(value: Boolean) = viewModelScope.launch { preferences.setBlockScreenshots(value) }
    fun setNotifications(value: Boolean) = viewModelScope.launch { preferences.setNotifications(value) }
    fun markWebVisited() = sessionStore.markWebVisited()
    fun markSynced() = sessionStore.markSynced()
    fun clearSession() = sessionStore.clear()
    fun cancelDownload(item: DownloadEntity) = viewModelScope.launch { downloadRepository.cancel(item) }
    fun deleteDownload(item: DownloadEntity) = viewModelScope.launch { downloadRepository.delete(item) }
    fun refreshDownload(item: DownloadEntity) = viewModelScope.launch { downloadRepository.updateFromSystem(item.downloadId) }
}
