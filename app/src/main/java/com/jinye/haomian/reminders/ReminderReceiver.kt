package com.jinye.haomian.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jinye.haomian.GoodnightApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != ReminderScheduler.ACTION_REMINDER &&
            action != ACTION_CHECK_IN &&
            action != ACTION_SNOOZE &&
            action != ACTION_DISMISS &&
            action != ACTION_DISMISS_PREVIEW
        ) return
        val type = ReminderType.fromExtra(intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)) ?: return
        val slotDay = intent.getStringExtra(ReminderScheduler.EXTRA_DAY)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as GoodnightApp
                when (action) {
                    ReminderScheduler.ACTION_REMINDER ->
                        app.container.reminderScheduler.onAlarmFired(type, slotDay)
                    ACTION_CHECK_IN -> ReminderActions.checkIn(app, type)
                    ACTION_SNOOZE -> ReminderActions.snooze(app, type)
                    ACTION_DISMISS -> ReminderActions.dismiss(app, type)
                    ACTION_DISMISS_PREVIEW -> ReminderActions.closePreview(app, type)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK_IN = "com.jinye.haomian.action.CHECK_IN"
        const val ACTION_SNOOZE = "com.jinye.haomian.action.SNOOZE"
        const val ACTION_DISMISS = "com.jinye.haomian.action.DISMISS"
        const val ACTION_DISMISS_PREVIEW = "com.jinye.haomian.action.DISMISS_PREVIEW"
    }
}
