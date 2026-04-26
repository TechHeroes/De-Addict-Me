package com.techheroes.de_addict_me

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.techheroes.de_addict_me.service.blocker.BlockerNotifications
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DeAddictApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            BlockerNotifications.CHANNEL_ID,
            "Focus session",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the active DeAddictMe focus session and its countdown."
            setShowBadge(false)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }
}
