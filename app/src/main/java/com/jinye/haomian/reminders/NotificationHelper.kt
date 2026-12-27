package com.jinye.haomian.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jinye.haomian.MainActivity
import com.jinye.haomian.R

object NotificationHelper {

    // Quiet high-importance channel for notifications that carry a full-screen intent.
    // A null-sound channel stays heads-up eligible without the "silent" flag, which on
    // Android 15 suppresses the full-screen intent ("suppressive group alert behavior").
    const val FULLSCREEN_CHANNEL_ID = "island_fullscreen"

    // Low-importance silent channel for Android 16 Live Updates (system island / OPPO 流体云).
    // Promotion requires a channel above IMPORTANCE_MIN.
    const val LIVE_CHANNEL_ID = "island_live"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ReminderType.entries.forEach { type ->
            val channel = NotificationChannel(
                type.channelId,
                context.getString(type.channelNameRes),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(type.channelDescriptionRes)
            }
            manager.createNotificationChannel(channel)
        }
        val islandChannel = NotificationChannel(
            FULLSCREEN_CHANNEL_ID,
            context.getString(R.string.channel_island_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_island_desc)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(islandChannel)
        val liveChannel = NotificationChannel(
            LIVE_CHANNEL_ID,
            context.getString(R.string.channel_live_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.channel_live_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(liveChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (granted != PackageManager.PERMISSION_GRANTED) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isChannelEnabled(context: Context, type: ReminderType): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return true
        val channel = manager.getNotificationChannel(type.channelId) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Android 16+ Live Updates: whether the user allowed this app to promote ongoing notifications. */
    fun canPostPromotedNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 36 && NotificationManagerCompat.from(context).canPostPromotedNotifications()

    /**
     * Hands the reminder to the system island (Android 16 Live Updates; OPPO ColorOS 流体云).
     * Returns false when the system cannot promote it right now (older Android, promotion not
     * allowed for the app, notifications disabled) so callers fall back to the in-app island
     * or a regular notification.
     */
    fun showLiveReminder(context: Context, type: ReminderType, text: String): Boolean {
        if (!hasNotificationPermission(context) || !canPostPromotedNotifications(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(LIVE_CHANNEL_ID)
        if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        return try {
            NotificationManagerCompat.from(context).notify(
                type.notificationId,
                buildLiveReminderNotification(context, type, text),
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun buildLiveReminderNotification(context: Context, type: ReminderType, text: String): Notification {
        val title = type.title(context)
        val builder = NotificationCompat.Builder(context, LIVE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    type.requestCode + 5500,
                    ReminderIslandActivity.expandedReminderIntent(context, type),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .addAction(
                0,
                type.checkInLabel(context),
                actionPendingIntent(context, type, ReminderReceiver.ACTION_CHECK_IN, type.requestCode + 6000),
            )
            .addAction(
                0,
                context.getString(R.string.island_snooze),
                actionPendingIntent(context, type, ReminderReceiver.ACTION_SNOOZE, type.requestCode + 7000),
            )
        if (Build.VERSION.SDK_INT >= 36) {
            builder.setShortCriticalText(title)
            builder.setRequestPromotedOngoing(true)
        }
        return builder.build()
    }

    private fun actionPendingIntent(context: Context, type: ReminderType, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderScheduler.EXTRA_TYPE, type.extraValue)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showReminder(
        context: Context,
        type: ReminderType,
        text: String,
        silent: Boolean = false,
        fullScreen: Boolean = false,
    ) {
        if (!hasNotificationPermission(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = manager.getNotificationChannel(type.channelId)
        if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return

        val notification = buildReminderNotification(
            context = context,
            type = type,
            text = text,
            silent = silent,
            ongoing = false,
            fullScreen = fullScreen,
        )
        try {
            NotificationManagerCompat.from(context).notify(type.notificationId, notification)
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the call.
        }
    }

    fun buildReminderNotification(
        context: Context,
        type: ReminderType,
        text: String,
        silent: Boolean,
        ongoing: Boolean,
        fullScreen: Boolean,
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            type.requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(
            context,
            if (fullScreen) FULLSCREEN_CHANNEL_ID else type.channelId,
        )
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(type.title(context))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(!ongoing)
        if (ongoing) builder.setOngoing(true)
        if (silent && !fullScreen) builder.setSilent(true)
        if (fullScreen) {
            builder.setFullScreenIntent(ReminderIslandActivity.alarmPendingIntent(context, type), true)
        }
        return builder.build()
    }
}
