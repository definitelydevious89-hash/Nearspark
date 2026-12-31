package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.LiveStream

private const val CHANNEL_FAVORITE_LIVE = "nearspark_favorite_live"

fun canPostLiveNotifications(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

fun notifyFavoriteCreatorLive(context: Context, stream: LiveStream) {
    if (!canPostLiveNotifications(context)) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_FAVORITE_LIVE,
            "Favorite Creators Live",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifies you when a creator you favorited starts streaming nearby."
        }
        manager.createNotificationChannel(channel)
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_FAVORITE_LIVE)
        .setSmallIcon(R.drawable.ic_notification_spark)
        .setContentTitle("${stream.hostName} is LIVE nearby!")
        .setContentText("${stream.title} • ${stream.city}")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .build()

    try {
        NotificationManagerCompat.from(context).notify(stream.id.hashCode(), notification)
    } catch (_: SecurityException) {
        // Gracefully ignore if notification permission was revoked
    }
}
