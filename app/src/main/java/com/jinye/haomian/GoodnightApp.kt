package com.jinye.haomian

import android.app.Application
import com.jinye.haomian.data.AppContainer
import com.jinye.haomian.domain.SleepDay
import com.jinye.haomian.reminders.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GoodnightApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        container = AppContainer(this)
        appScope.launch {
            container.settingsRepository.ensureFirstUseDay(SleepDay.format(SleepDay.of(System.currentTimeMillis())))
            container.reminderScheduler.rescheduleAll()
        }
    }
}
