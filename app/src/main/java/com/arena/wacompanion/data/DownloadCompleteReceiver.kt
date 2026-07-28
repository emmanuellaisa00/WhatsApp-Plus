package com.arena.wacompanion.data

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DownloadCompleteReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: DownloadRepository
    @Inject lateinit var preferences: AppPreferences
    @Inject lateinit var notifications: CompanionNotificationManager

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (id < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val download = repository.updateFromSystem(id)
                if (download?.status == com.arena.wacompanion.data.local.DownloadStatus.COMPLETE && preferences.settings.first().notifications) {
                    notifications.notifyDownloadComplete(download.fileName, download.id.toInt())
                }
            }
            pending.finish()
        }
    }
}
