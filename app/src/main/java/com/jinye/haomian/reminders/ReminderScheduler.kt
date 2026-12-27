package com.jinye.haomian.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.MainActivity
import com.jinye.haomian.data.SleepRepository
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.data.prefs.UserSettingsRepository
import com.jinye.haomian.domain.SleepDay
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ReminderScheduler(
    context: Context,
    private val settingsRepository: UserSettingsRepository,
    private val sleepRepository: SleepRepository,
) {
    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val firedState = appContext.getSharedPreferences("reminder_fired_state", Context.MODE_PRIVATE)

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    suspend fun rescheduleAll() {
        reschedule(ReminderType.BED)
        reschedule(ReminderType.PHONE_DOWN)
    }

    suspend fun reschedule(type: ReminderType) {
        val settings = settingsRepository.settings.first()
        if (!isEnabled(type, settings) || !settings.backgroundEnabled) {
            cancel(type)
            return
        }
        val exact = settings.exactAlarmEnabled && canScheduleExactAlarms()
        val now = System.currentTimeMillis()
        val snoozeDay = firedState.getString(snoozeDayKey(type), null)
        if (snoozeDay != null) {
            val snoozeAt = firedState.getLong(snoozeAtKey(type), 0L)
            if (snoozeAt > now && !isDone(type, snoozeDay)) {
                val pendingIntent = buildPendingIntent(type, SleepDay.parse(snoozeDay), PendingIntent.FLAG_UPDATE_CURRENT)
                    ?: return
                scheduleAlarm(type, snoozeAt, pendingIntent, exact)
                return
            }
            clearSnooze(type)
        }
        val zone = ZoneId.systemDefault()
        val day = nextTriggerDay(type, settings, now, zone)
        val triggerAt = SleepDay.instantFor(day, reminderTime(type, settings), zone)
        val pendingIntent = buildPendingIntent(type, day, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        scheduleAlarm(type, triggerAt, pendingIntent, exact)
    }

    private fun scheduleAlarm(type: ReminderType, triggerAt: Long, pendingIntent: PendingIntent, exact: Boolean) {
        if (exact) {
            // Alarm-clock alarms are the strongest kind: Doze and OEM battery savers never defer
            // them, and the system exempts their delivery from foreground-service start limits.
            // The show intent is what opens the app when the user taps the alarm icon.
            val showIntent = PendingIntent.getActivity(
                appContext,
                type.requestCode + 5000,
                MainActivity.homeIntent(appContext),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(type: ReminderType) {
        // PendingIntent matching ignores extras, so the day-less lookup finds the scheduled alarm.
        val pendingIntent = buildPendingIntent(type, null, PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    suspend fun cancelAll() {
        ReminderType.entries.forEach { cancel(it) }
    }

    fun dismissNotification(type: ReminderType) {
        ReminderAudioService.stop(appContext, type)
        NotificationManagerCompat.from(appContext).cancel(type.notificationId)
    }

    fun dismissPreview(type: ReminderType) {
        ReminderAudioService.stopPreview(appContext)
        NotificationManagerCompat.from(appContext).cancel(type.previewNotificationId)
    }

    fun clearFiredState() {
        firedState.edit().clear().apply()
    }

    /** Forgets that [type] already fired for the current day so it can be re-armed today. */
    fun clearFiredMark(type: ReminderType) {
        firedState.edit().remove(firedKey(type)).apply()
    }

    /**
     * Re-arms the same slot a few minutes later. The fired mark is dropped so the retry still
     * counts as a fresh reminder, and [reschedule] keeps honoring the pending snooze until then.
     */
    suspend fun snooze(type: ReminderType, minutes: Int = 10) {
        val settings = settingsRepository.settings.first()
        if (!settings.backgroundEnabled) return
        val now = System.currentTimeMillis()
        val day = SleepDay.format(SleepDay.of(now))
        val until = now + minutes * 60_000L
        firedState.edit()
            .putString(snoozeDayKey(type), day)
            .putLong(snoozeAtKey(type), until)
            .remove(firedKey(type))
            .apply()
        val pendingIntent = buildPendingIntent(type, SleepDay.parse(day), PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        scheduleAlarm(type, until, pendingIntent, settings.exactAlarmEnabled && canScheduleExactAlarms())
    }

    /**
     * Called from [ReminderReceiver] when an alarm fires. Shows the reminder unless the
     * check-in is already done or this sleep day's reminder has already fired, then schedules
     * the next day's alarm. [slotDay] is the sleep day the alarm was scheduled for, which
     * differs from the current sleep day if the alarm fired late after a clock change.
     */
    suspend fun onAlarmFired(type: ReminderType, slotDay: String? = null) {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val day = slotDay ?: SleepDay.format(SleepDay.of(now, zone))
        val settings = settingsRepository.settings.first()
        clearSnooze(type)
        val shouldShow = isEnabled(type, settings) && settings.backgroundEnabled &&
            !isDone(type, day) && firedState.getString(firedKey(type), null) != day
        if (shouldShow) {
            firedState.edit().putString(firedKey(type), day).apply()
        }
        // Arm the next occurrence before showing anything, so a failure while launching the
        // island or notification can never leave future reminders unscheduled.
        reschedule(type)
        if (shouldShow && settings.notificationsEnabled) {
            runCatching { ReminderAlert.launch(appContext as GoodnightApp, type, settings) }
        }
    }

    private suspend fun nextTriggerDay(type: ReminderType, settings: UserSettings, now: Long, zone: ZoneId): LocalDate {
        val time = reminderTime(type, settings)
        var day: LocalDate = SleepDay.of(now, zone)
        if (SleepDay.instantFor(day, time, zone) <= now) {
            day = day.plusDays(1)
        }
        var guard = 0
        while (guard < 8 && isSlotSpent(type, day)) {
            day = day.plusDays(1)
            guard++
        }
        return day
    }

    private fun reminderTime(type: ReminderType, settings: UserSettings): LocalTime = when (type) {
        ReminderType.BED -> LocalTime.of(settings.bedHour, settings.bedMinute)
        ReminderType.PHONE_DOWN -> LocalTime.of(settings.phoneHour, settings.phoneMinute)
    }

    private suspend fun isDone(type: ReminderType, day: String): Boolean {
        val record = sleepRepository.getByDay(day) ?: return false
        return when (type) {
            ReminderType.BED -> record.bedTime != null
            ReminderType.PHONE_DOWN -> record.phoneDownTime != null
        }
    }

    private suspend fun isSlotSpent(type: ReminderType, day: LocalDate): Boolean {
        val key = SleepDay.format(day)
        if (firedState.getString(firedKey(type), null) == key) return true
        return isDone(type, key)
    }

    private fun isEnabled(type: ReminderType, settings: UserSettings): Boolean = when (type) {
        ReminderType.BED -> settings.bedReminderEnabled
        ReminderType.PHONE_DOWN -> settings.phoneReminderEnabled
    }

    private fun firedKey(type: ReminderType): String = "last_fired_${type.extraValue}"
    private fun snoozeDayKey(type: ReminderType): String = "snooze_day_${type.extraValue}"
    private fun snoozeAtKey(type: ReminderType): String = "snooze_at_${type.extraValue}"

    private fun clearSnooze(type: ReminderType) {
        firedState.edit().remove(snoozeDayKey(type)).remove(snoozeAtKey(type)).apply()
    }

    private fun buildPendingIntent(type: ReminderType, day: LocalDate?, flags: Int): PendingIntent? {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_TYPE, type.extraValue)
            if (day != null) putExtra(EXTRA_DAY, SleepDay.format(day))
        }
        return PendingIntent.getBroadcast(
            appContext,
            type.requestCode,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_REMINDER = "com.jinye.haomian.action.REMINDER"
        const val EXTRA_TYPE = "reminder_type"
        const val EXTRA_DAY = "reminder_day"
    }
}
