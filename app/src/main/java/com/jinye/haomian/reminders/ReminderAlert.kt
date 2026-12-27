package com.jinye.haomian.reminders

import android.content.Context
import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.data.prefs.UserSettings
import java.io.File

/**
 * Delivers a reminder: plays the custom audio right away through [ReminderAudioService] (which
 * posts the reminder notification as its foreground notification), or posts the notification
 * alone when no audio is configured. On Android 16+ the notification goes to the Live Updates
 * channel so the system can promote it to the island / 流体云 capsule; otherwise it uses the
 * regular high-importance reminder channel.
 */
object ReminderAlert {

    fun launch(app: GoodnightApp, type: ReminderType, settings: UserSettings) {
        val content = type.content(settings)
        deliver(
            context = app,
            type = type,
            text = type.resolveText(app, content),
            audioPath = content.audioPath,
            useSystemIsland = settings.systemIslandEnabled && NotificationHelper.canUseSystemIsland(app),
            preview = false,
        )
    }

    fun deliver(
        context: Context,
        type: ReminderType,
        text: String,
        audioPath: String?,
        useSystemIsland: Boolean,
        preview: Boolean,
    ) {
        if (!NotificationHelper.hasNotificationPermission(context)) return
        val audioFile = audioPath?.let(::File)?.takeIf { it.isFile && it.length() > 0L }
        if (audioFile != null &&
            ReminderAudioService.start(
                context = context,
                type = type,
                text = text,
                audioPath = audioFile.absolutePath,
                live = useSystemIsland,
                preview = preview,
            )
        ) {
            return
        }
        NotificationHelper.postReminder(
            context = context,
            type = type,
            text = text,
            live = useSystemIsland,
            preview = preview,
        )
    }
}
