package com.jinye.haomian.data

import android.content.Context
import androidx.room.Room
import com.jinye.haomian.data.db.AppDatabase
import com.jinye.haomian.data.prefs.PoemRepository
import com.jinye.haomian.data.prefs.UserSettingsRepository
import com.jinye.haomian.reminders.ReminderMediaStore
import com.jinye.haomian.reminders.ReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "goodnight.db",
    ).build()

    val sleepRepository: SleepRepository = SleepRepository(database.sleepRecordDao())

    val settingsRepository: UserSettingsRepository = UserSettingsRepository(appContext)

    val poemRepository: PoemRepository = PoemRepository(appContext)

    val reminderMediaStore: ReminderMediaStore = ReminderMediaStore(appContext)

    val reminderScheduler: ReminderScheduler = ReminderScheduler(appContext, settingsRepository, sleepRepository)
}
