package com.jinye.haomian.reminders

import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.domain.SleepDay

/** Actions shared by the overlay service and the lock-screen island activity. */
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

    fun dismiss(app: GoodnightApp, type: ReminderType) {
        app.container.reminderScheduler.dismissNotification(type)
    }
}
