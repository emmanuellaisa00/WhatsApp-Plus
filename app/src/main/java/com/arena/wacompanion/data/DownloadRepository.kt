package com.arena.wacompanion.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import com.arena.wacompanion.data.local.DownloadDao
import com.arena.wacompanion.data.local.DownloadEntity
import com.arena.wacompanion.data.local.DownloadStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: DownloadDao,
    private val preferences: AppPreferences,
    private val storagePrivacyManager: StoragePrivacyManager
) {
    private val manager = context.getSystemService(DownloadManager::class.java)
    fun observeAll(): Flow<List<DownloadEntity>> = dao.observeAll()

    suspend fun enqueue(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?, cookies: String? = null): Long = withContext(Dispatchers.IO) {
        storagePrivacyManager.applyGalleryVisibility(preferences.settings.first().hideDownloadsFromGallery)
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType).take(110)
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading in Companion")
            .setMimeType(mimeType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        if (!userAgent.isNullOrBlank()) request.addRequestHeader("User-Agent", userAgent)
        // Sent only with Android's one-off transfer request; this app never persists cookie values.
        if (!cookies.isNullOrBlank()) request.addRequestHeader("Cookie", cookies)
        val id = manager.enqueue(request)
        dao.upsert(DownloadEntity(downloadId = id, fileName = fileName, url = url, mimeType = mimeType, status = DownloadStatus.QUEUED))
        id
    }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        dao.observeAll() // Flow drives UI; rows refresh via the receiver / foreground actions.
    }

    suspend fun updateFromSystem(downloadId: Long): DownloadEntity? = withContext(Dispatchers.IO) {
        val saved = dao.byDownloadId(downloadId) ?: return@withContext null
        manager.query(DownloadManager.Query().setFilterById(downloadId)).use { cursor ->
            if (!cursor.moveToFirst()) return@withContext null
            val statusValue = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val status = when (statusValue) {
                DownloadManager.STATUS_RUNNING -> DownloadStatus.RUNNING
                DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.COMPLETE
                DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED
                DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                else -> DownloadStatus.QUEUED
            }
            val bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val localUri = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
            dao.updateProgress(downloadId, status, bytes, total, localUri)
            saved.copy(status = status, bytesDownloaded = bytes, totalBytes = total, localUri = localUri ?: saved.localUri)
        }
    }

    suspend fun cancel(item: DownloadEntity) = withContext(Dispatchers.IO) {
        manager.remove(item.downloadId)
        dao.upsert(item.copy(status = DownloadStatus.CANCELLED))
    }

    suspend fun delete(item: DownloadEntity) = withContext(Dispatchers.IO) {
        storagePrivacyManager.deleteLocalCopy(item.localUri)
        dao.delete(item.id)
    }
}
