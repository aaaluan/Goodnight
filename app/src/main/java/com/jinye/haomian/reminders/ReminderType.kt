package com.jinye.haomian.reminders

import android.content.Context
import androidx.annotation.StringRes
import com.jinye.haomian.R
import com.jinye.haomian.data.prefs.ReminderContent
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.domain.SleepDay

enum class ReminderType(
    val extraValue: String,
    val requestCode: Int,
    val notificationId: Int,
    val channelId: String,
    @StringRes val channelNameRes: Int,
    @StringRes val channelDescriptionRes: Int,
    @StringRes val messageRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val checkInRes: Int,
) {
    BED(
        extraValue = "bed",
        requestCode = 1001,
        notificationId = 2001,
        channelId = "bed_reminder",
        channelNameRes = R.string.channel_bed_name,
        channelDescriptionRes = R.string.channel_bed_desc,
        messageRes = R.string.notify_bed_text,
        titleRes = R.string.reminder_bed_title,
        checkInRes = R.string.reminder_bed_check_in,
    ),
    PHONE_DOWN(
        extraValue = "phone_down",
        requestCode = 1002,
        notificationId = 2002,
        channelId = "phone_reminder",
        channelNameRes = R.string.channel_phone_name,
        channelDescriptionRes = R.string.channel_phone_desc,
        messageRes = R.string.notify_phone_text,
        titleRes = R.string.reminder_phone_title,
        checkInRes = R.string.reminder_phone_check_in,
    );

    /** Separate id for previews sent from the content dialog, so a preview never overwrites a real reminder. */
    val previewNotificationId: Int get() = notificationId + 9000

    fun title(context: Context): String = context.getString(titleRes)

    fun checkInLabel(context: Context): String = context.getString(checkInRes)

    fun content(settings: UserSettings): ReminderContent = when (this) {
        BED -> settings.bedContent
        PHONE_DOWN -> settings.phoneContent
    }

    fun resolveText(context: Context, content: ReminderContent): String =
        content.text.trim().ifEmpty { context.getString(messageRes) }

    fun timeLabel(settings: UserSettings): String = when (this) {
        BED -> SleepDay.formatClock(settings.bedHour, settings.bedMinute)
        PHONE_DOWN -> SleepDay.formatClock(settings.phoneHour, settings.phoneMinute)
    }

    companion object {
        fun fromExtra(value: String?): ReminderType? = entries.firstOrNull { it.extraValue == value }
    }
}
