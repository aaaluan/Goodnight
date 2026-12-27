package com.jinye.haomian.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import com.jinye.haomian.MainActivity
import com.jinye.haomian.R
import kotlin.math.roundToInt

/**
 * The single place reminders turn into notifications. On Android 16+ every reminder can go to
 * the Live Updates channel ([LIVE_CHANNEL_ID]) as an ongoing, promotable notification that each
 * brand's system shows as its island (OPPO / OnePlus / realme 流体云, Xiaomi 超级岛, Honor 灵动胶囊,
 * vivo 原子岛, Samsung Now Bar, AOSP Live Updates); on phones without one it uses the reminder's
 * regular high-importance channel. The notification is styled after the app: moon icon, warm
 * accent colour, launcher icon as the large icon and the reminder's own title/text.
 */
object NotificationHelper {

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
        // Left over from the removed lock-screen island activity.
        manager.deleteNotificationChannel("island_fullscreen")
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (granted != PackageManager.PERMISSION_GRANTED) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Android 16+ Live Updates: whether the user allowed this app to promote ongoing notifications. */
    fun canPostPromotedNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 36 && NotificationManagerCompat.from(context).canPostPromotedNotifications()

    private fun isChannelBlocked(context: Context, channelId: String): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(channelId) ?: return false
        return channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Whether reminders should be posted on the Android 16 Live Updates channel (system island):
     * the phone's skin must have an island, the user must have allowed promotion for the app and
     * the live channel must not be blocked.
     */
    fun canUseSystemIsland(context: Context): Boolean =
        SystemIsland.support(SystemIsland.current, canPostPromotedNotifications(context)) == SystemIsland.Support.SUPPORTED &&
            hasNotificationPermission(context) &&
            !isChannelBlocked(context, LIVE_CHANNEL_ID)

    /**
     * Posts the reminder notification. [live] selects the Android 16 Live Updates channel (an
     * ongoing, promotable notification shown by the system as an island / 流体云 capsule);
     * otherwise the reminder goes to its regular high-importance channel. [silent] suppresses the
     * channel's own sound while [ReminderAudioService] plays the custom audio. Returns false when
     * the notification cannot be posted (permission or channel disabled).
     */
    fun postReminder(
        context: Context,
        type: ReminderType,
        text: String,
        live: Boolean,
        silent: Boolean = false,
        preview: Boolean = false,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        if (isChannelBlocked(context, if (live) LIVE_CHANNEL_ID else type.channelId)) return false
        val notification = buildReminderNotification(
            context = context,
            type = type,
            text = text,
            live = live,
            silent = silent,
            preview = preview,
        )
        return try {
            NotificationManagerCompat.from(context).notify(
                if (preview) type.previewNotificationId else type.notificationId,
                notification,
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildReminderNotification(
        context: Context,
        type: ReminderType,
        text: String,
        live: Boolean,
        silent: Boolean,
        preview: Boolean,
    ): Notification {
        val title = if (preview) {
            context.getString(R.string.reminder_preview_title, type.title(context))
        } else {
            type.title(context)
        }
        val brand = SystemIsland.currentBrand
        val smallIcon = if (live && SystemIsland.needsBitmapSmallIcon(brand)) {
            IconCompat.createWithBitmap(islandBitmapSmallIcon(context))
        } else {
            IconCompat.createWithResource(context, R.drawable.ic_stat_moon)
        }
        val builder = NotificationCompat.Builder(context, if (live) LIVE_CHANNEL_ID else type.channelId)
            .setSmallIcon(smallIcon)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (live) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    if (preview) type.requestCode + 5600 else type.requestCode + 5500,
                    MainActivity.reminderIntent(context, type, preview),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        largeIcon(context)?.let { builder.setLargeIcon(it) }
        if (live) {
            builder.setOngoing(true)
            if (Build.VERSION.SDK_INT >= 36) {
                builder.setShortCriticalText(type.title(context))
                builder.setRequestPromotedOngoing(true)
                if (SystemIsland.needsSamsungNowBarExtras(brand)) {
                    builder.addExtras(
                        Bundle(2).apply {
                            putBoolean(SystemIsland.SAMSUNG_NOW_BAR_AUTOMATION, true)
                            putString(SystemIsland.SAMSUNG_NOW_BAR_AUTOMATION_PACKAGE, context.packageName)
                        },
                    )
                }
            }
        } else {
            builder.setAutoCancel(true)
            if (silent) builder.setSilent(true)
        }
        builder.setDeleteIntent(
            actionPendingIntent(
                context = context,
                type = type,
                action = if (preview) ReminderReceiver.ACTION_DISMISS_PREVIEW else ReminderReceiver.ACTION_DISMISS,
                requestCode = if (preview) type.requestCode + 8200 else type.requestCode + 8000,
            ),
        )
        if (preview) {
            builder.addAction(
                0,
                context.getString(R.string.island_preview_done),
                actionPendingIntent(context, type, ReminderReceiver.ACTION_DISMISS_PREVIEW, type.requestCode + 8100),
            )
        } else {
            builder.addAction(
                0,
                type.checkInLabel(context),
                actionPendingIntent(context, type, ReminderReceiver.ACTION_CHECK_IN, type.requestCode + 6000),
            )
            builder.addAction(
                0,
                context.getString(R.string.island_snooze),
                actionPendingIntent(context, type, ReminderReceiver.ACTION_SNOOZE, type.requestCode + 7000),
            )
            builder.addAction(
                0,
                context.getString(R.string.island_close),
                actionPendingIntent(context, type, ReminderReceiver.ACTION_DISMISS, type.requestCode + 8000),
            )
        }
        return builder.build()
    }

    private fun largeIcon(context: Context): Bitmap? = runCatching {
        ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.toBitmap(144, 144)
    }.getOrNull()

    /**
     * Honor's MagicOS draws a small icon that is not a bitmap grey in its island, so the live
     * post on Honor carries the moon drawn into a 24 dp bitmap in the app's accent colour.
     */
    private fun islandBitmapSmallIcon(context: Context): Bitmap {
        synchronized(iconLock) {
            islandSmallIcon?.let { return it }
            val px = (24 * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
            val drawable = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_stat_moon)).mutate()
            DrawableCompat.setTint(drawable, ContextCompat.getColor(context, R.color.notification_accent))
            val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, px, px)
            drawable.draw(Canvas(bitmap))
            islandSmallIcon = bitmap
            return bitmap
        }
    }

    private val iconLock = Any()
    private var islandSmallIcon: Bitmap? = null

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
}
