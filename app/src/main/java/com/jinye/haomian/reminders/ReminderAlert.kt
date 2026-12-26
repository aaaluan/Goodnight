package com.jinye.haomian.reminders

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.data.prefs.UserSettings

/**
 * Decides how an armed reminder reaches the user: Dynamic Island overlay while the phone is in
 * use, a full-screen island over the lock screen when locked, and a high-priority notification
 * as the fallback for every other case.
 */
object ReminderAlert {

    fun launch(app: GoodnightApp, type: ReminderType, settings: UserSettings) {
        val content = type.content(settings)
        val text = type.resolveText(app, content)
        // The keyguard window always sits above TYPE_APPLICATION_OVERLAY windows, so a showing
        // keyguard (even an insecure swipe lock where isDeviceLocked is false) needs the
        // showWhenLocked activity instead of the overlay.
        val keyguard = app.getSystemService(KeyguardManager::class.java)
        val locked = keyguard?.isDeviceLocked == true || keyguard?.isKeyguardLocked == true
        val overlayAllowed = settings.islandEnabled && Settings.canDrawOverlays(app)
        val fullScreenAllowed = settings.fullScreenEnabled && canUseFullScreenIntent(app)

        if (locked) {
            NotificationHelper.showReminder(
                context = app,
                type = type,
                text = text,
                fullScreen = fullScreenAllowed,
            )
            return
        }
        if (overlayAllowed && ReminderOverlayService.start(app, type)) return
        NotificationHelper.showReminder(app, type, text)
    }

    fun canUseFullScreenIntent(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true
}
