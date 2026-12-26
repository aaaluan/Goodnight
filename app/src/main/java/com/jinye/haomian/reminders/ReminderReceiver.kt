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
        if (intent.action != ReminderScheduler.ACTION_REMINDER) return
        val type = ReminderType.fromExtra(intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)) ?: return
        val slotDay = intent.getStringExtra(ReminderScheduler.EXTRA_DAY)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                (context.applicationContext as GoodnightApp).container.reminderScheduler.onAlarmFired(type, slotDay)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
