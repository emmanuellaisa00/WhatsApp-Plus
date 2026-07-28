package com.arena.wacompanion.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.arena.wacompanion.MainActivity
import com.arena.wacompanion.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Native, user-controlled notifications belonging to the companion—not WhatsApp message notifications. */
@Singleton
class CompanionNotificationManager @Inject constructor(@ApplicationContext private val context: Context) {
    fun notifyDownloadComplete(fileName: String, notificationId: Int) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent().apply {
                // Explicit component and package prevent another app receiving this PendingIntent.
                component = ComponentName(context, MainActivity::class.java)
                `package` = context.packageName
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, DOWNLOADS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.icon_brand_green))
            .setContentTitle("Download complete")
            .setContentText(fileName)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    companion object {
        const val DOWNLOADS_CHANNEL_ID = "companion_downloads"

        fun createChannels(context: Context) {
            val channel = NotificationChannel(
                DOWNLOADS_CHANNEL_ID,
                "Companion downloads",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Completion alerts for files downloaded in the Companion app"
                setShowBadge(true)
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
