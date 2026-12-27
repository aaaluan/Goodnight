package com.jinye.haomian.reminders

import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.domain.SleepDay

/** Actions behind the reminder notification buttons and delete intents. */
object ReminderActions {

    suspend fun checkIn(app: GoodnightApp, type: ReminderType) {
        val now = System.currentTimeMillis()
        val day = SleepDay.format(SleepDay.of(now))
        when (type) {
            ReminderType.BED -> app.container.sleepRepository.checkInBed(day, now)
            ReminderType.PHONE_DOWN -> app.container.sleepRepository.checkInPhoneDown(day, now)
        }
        app.container.reminderScheduler.reschedule(type)
        app.container.reminderScheduler.dismissNotification(type)
    }

    suspend fun snooze(app: GoodnightApp, type: ReminderType) {
        app.container.reminderScheduler.snooze(type)
        app.container.reminderScheduler.dismissNotification(type)
    }

    /**
     * Closes the reminder without checking in. Today's fired mark is dropped as well, so a later
     * re-arm of the same day (for example picking a later plan time) still shows a reminder.
     */
    fun dismiss(app: GoodnightApp, type: ReminderType) {
        app.container.reminderScheduler.clearFiredMark(type)
        app.container.reminderScheduler.dismissNotification(type)
    }

    /** Closes the preview notification (and its audio) sent from the content dialog. */
    fun closePreview(app: GoodnightApp, type: ReminderType) {
        app.container.reminderScheduler.dismissPreview(type)
    }
}
