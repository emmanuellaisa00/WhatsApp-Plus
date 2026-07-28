package com.arena.wacompanion.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Stores only companion metadata. WhatsApp session cookies remain in the system WebView cookie jar. */
data class SessionState(val hasVisitedWeb: Boolean = false, val lastSync: Long? = null)

@Singleton
class SessionStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "private_session_metadata",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val _state = MutableStateFlow(read())
    val state: StateFlow<SessionState> = _state

    fun markWebVisited() = update { it.copy(hasVisitedWeb = true, lastSync = System.currentTimeMillis()) }
    fun markSynced() = update { it.copy(lastSync = System.currentTimeMillis()) }
    fun clear() = update { SessionState() }

    private fun read() = SessionState(
        hasVisitedWeb = preferences.getBoolean("visited", false),
        lastSync = preferences.getLong("last_sync", -1L).takeIf { it > 0 }
    )
    private fun update(newState: (SessionState) -> SessionState) {
        val next = newState(_state.value)
        preferences.edit().putBoolean("visited", next.hasVisitedWeb)
            .putLong("last_sync", next.lastSync ?: -1L).apply()
        _state.value = next
    }
}
