package com.arena.wacompanion.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.arena.wacompanion.data.local.DownloadDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** App-private download hygiene. Flash-level forensic erasure cannot be guaranteed by Android. */
data class PrivacyStorageReport(
    val encryptedMetadata: Boolean,
    val downloadRecords: Int,
    val cacheBytes: Long,
    val privateFilesBytes: Long,
    val downloadBytes: Long,
    val galleryHidden: Boolean
)

@Singleton
class StoragePrivacyManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: AppPreferences,
    private val downloadDao: DownloadDao
) {
    private val downloadsDirectory: File
        get() = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")

    suspend fun applyGalleryVisibility(hidden: Boolean) = withContext(Dispatchers.IO) {
        val directory = downloadsDirectory.apply { mkdirs() }
        val noMedia = File(directory, ".nomedia")
        if (hidden) {
            if (!noMedia.exists()) noMedia.createNewFile()
        } else if (noMedia.exists()) {
            noMedia.delete()
        }
    }

    /** Deletes only a file inside Companion's own download directory. */
    suspend fun deleteLocalCopy(localUri: String?): Boolean = withContext(Dispatchers.IO) {
        if (localUri.isNullOrBlank()) return@withContext false
        val path = runCatching { Uri.parse(localUri).path }.getOrNull() ?: return@withContext false
        val root = downloadsDirectory.canonicalFile
        val candidate = runCatching { File(path).canonicalFile }.getOrNull() ?: return@withContext false
        if (!candidate.path.startsWith(root.path + File.separator)) return@withContext false
        candidate.delete()
    }

    suspend fun report(): PrivacyStorageReport = withContext(Dispatchers.IO) {
        val galleryHidden = preferences.settings.first().hideDownloadsFromGallery
        applyGalleryVisibility(galleryHidden)
        PrivacyStorageReport(
            encryptedMetadata = true,
            downloadRecords = downloadDao.count(),
            cacheBytes = sizeOf(context.cacheDir),
            privateFilesBytes = sizeOf(context.filesDir),
            downloadBytes = sizeOf(downloadsDirectory),
            galleryHidden = galleryHidden
        )
    }

    private fun sizeOf(file: File?): Long = when {
        file == null || !file.exists() -> 0L
        file.isFile -> file.length()
        else -> file.listFiles()?.sumOf(::sizeOf) ?: 0L
    }
}
