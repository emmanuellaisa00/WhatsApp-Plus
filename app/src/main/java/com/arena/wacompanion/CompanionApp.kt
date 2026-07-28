package com.arena.wacompanion

import android.app.Application
import com.arena.wacompanion.data.CompanionNotificationManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CompanionApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CompanionNotificationManager.createChannels(this)
    }
}
