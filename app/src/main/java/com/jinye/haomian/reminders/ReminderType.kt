package com.jinye.haomian.reminders

import androidx.annotation.StringRes
import com.jinye.haomian.R

enum class ReminderType(
    val extraValue: String,
    val requestCode: Int,
    val notificationId: Int,
    val channelId: String,
    @StringRes val channelNameRes: Int,
    @StringRes val channelDescriptionRes: Int,
    @StringRes val messageRes: Int,
) {
    BED(
        extraValue = "bed",
        requestCode = 1001,
        notificationId = 2001,
        channelId = "bed_reminder",
        channelNameRes = R.string.channel_bed_name,
        channelDescriptionRes = R.string.channel_bed_desc,
        messageRes = R.string.notify_bed_text,
    ),
    PHONE_DOWN(
        extraValue = "phone_down",
        requestCode = 1002,
        notificationId = 2002,
        channelId = "phone_reminder",
        channelNameRes = R.string.channel_phone_name,
        channelDescriptionRes = R.string.channel_phone_desc,
        messageRes = R.string.notify_phone_text,
    );

    companion object {
        fun fromExtra(value: String?): ReminderType? = entries.firstOrNull { it.extraValue == value }
    }
}
