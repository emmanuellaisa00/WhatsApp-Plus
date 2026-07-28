package com.arena.wacompanion.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "downloads", indices = [Index(value = ["downloadId"], unique = true)])
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val downloadId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String?,
    val localUri: String? = null,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val bytesDownloaded: Long = 0,
    val totalBytes: Long = -1,
    val createdAt: Long = System.currentTimeMillis()
)

enum class DownloadStatus { QUEUED, RUNNING, PAUSED, COMPLETE, FAILED, CANCELLED }

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC") fun observeAll(): Flow<List<DownloadEntity>>
    @Query("SELECT * FROM downloads WHERE id = :id") suspend fun byId(id: Long): DownloadEntity?
    @Query("SELECT * FROM downloads WHERE downloadId = :downloadId LIMIT 1") suspend fun byDownloadId(downloadId: Long): DownloadEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(item: DownloadEntity): Long
    @Query("UPDATE downloads SET status = :status, bytesDownloaded = :soFar, totalBytes = :total, localUri = COALESCE(:localUri, localUri) WHERE downloadId = :downloadId")
    suspend fun updateProgress(downloadId: Long, status: DownloadStatus, soFar: Long, total: Long, localUri: String? = null)
    @Query("SELECT COUNT(*) FROM downloads") suspend fun count(): Int
    @Query("DELETE FROM downloads WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM downloads") suspend fun clear()
}

@Database(entities = [DownloadEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
}
