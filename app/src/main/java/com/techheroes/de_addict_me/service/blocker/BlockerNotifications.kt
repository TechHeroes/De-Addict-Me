package com.techheroes.de_addict_me.service.blocker

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.techheroes.de_addict_me.MainActivity
import com.techheroes.de_addict_me.R
import java.time.Duration
import java.time.Instant

object BlockerNotifications {
    const val CHANNEL_ID = "deaddict_focus_channel"
    const val NOTIFICATION_ID = 4242

    fun build(context: Context, endsAt: Instant): Notification {
        val remaining = Duration.between(Instant.now(), endsAt).coerceAtLeast(Duration.ZERO)
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, DeAddictVpnService::class.java).apply {
                action = DeAddictVpnService.ACTION_STOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notif_session_active_title))
            .setContentText(context.getString(R.string.notif_session_remaining, formatDuration(remaining)))
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentIntent(openAppIntent)
            .addAction(0, context.getString(R.string.notif_session_stop), stopIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun formatDuration(d: Duration): String {
        val totalSeconds = d.seconds
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return when {
            h > 0 -> "%d:%02d:%02d".format(h, m, s)
            else -> "%d:%02d".format(m, s)
        }
    }
}
