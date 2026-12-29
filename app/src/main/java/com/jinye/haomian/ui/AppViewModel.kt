package com.jinye.haomian.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.data.CheckInResult
import com.jinye.haomian.data.SleepRepository
import com.jinye.haomian.data.db.SleepRecordEntity
import com.jinye.haomian.data.prefs.PoemRepository
import com.jinye.haomian.data.prefs.ReminderContent
import com.jinye.haomian.data.prefs.ThemeMode
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.data.prefs.UserSettingsRepository
import com.jinye.haomian.domain.Poem
import com.jinye.haomian.domain.SleepDay
import com.jinye.haomian.domain.StatsCalculator
import com.jinye.haomian.domain.StreakCalculator
import com.jinye.haomian.domain.WeeklyStats
import com.jinye.haomian.reminders.NotificationHelper
import com.jinye.haomian.reminders.ReminderAlert
import com.jinye.haomian.reminders.ReminderAudioService
import com.jinye.haomian.reminders.ReminderMediaImport
import com.jinye.haomian.reminders.ReminderMediaStore
import com.jinye.haomian.reminders.ReminderScheduler
import com.jinye.haomian.reminders.ReminderType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class AppViewModel(
    private val appContext: Context,
    private val sleepRepository: SleepRepository,
    private val settingsRepository: UserSettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val mediaStore: ReminderMediaStore,
    private val poemRepository: PoemRepository,
) : ViewModel() {

    private val minuteTicker: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            val now = System.currentTimeMillis()
            delay(60_000L - (now % 60_000L) + 100L)
        }
    }

    // Re-evaluates the sleep day right away when the system clock or time zone changes,
    // instead of waiting for the next minute tick.
    private val timeChangeSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    fun refreshNow() {
        timeChangeSignals.tryEmit(Unit)
    }

    // Incremented whenever an intent asks the app to show the Home page (notification / island
    // taps); AppRoot navigates on every new value.
    private val _homeRequests = MutableStateFlow(0)
    val homeRequests: StateFlow<Int> = _homeRequests.asStateFlow()

    fun requestHome() {
        _homeRequests.update { it + 1 }
    }

    fun closeReminder(type: ReminderType) {
        reminderScheduler.clearFiredMark(type)
        reminderScheduler.dismissNotification(type)
    }

    fun previewReminder(type: ReminderType, content: ReminderContent) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            ReminderAlert.deliver(
                context = appContext,
                type = type,
                text = type.resolveText(appContext, content),
                audioPath = content.audioPath,
                useSystemIsland = settings.systemIslandEnabled && NotificationHelper.canUseSystemIsland(appContext),
                preview = true,
            )
        }
    }

    fun stopReminderPreview(type: ReminderType) {
        reminderScheduler.dismissPreview(type)
    }

    val today: StateFlow<LocalDate> = merge(
        minuteTicker,
        timeChangeSignals.map { System.currentTimeMillis() },
    )
        .map { SleepDay.of(it) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, SleepDay.of(System.currentTimeMillis()))

    // Today's poem (calendar day), shared by the launch splash and the Home page card; a new
    // poem is drawn when the calendar date rolls over while the app stays open.
    val dailyPoem: StateFlow<Poem?> = merge(
        minuteTicker,
        timeChangeSignals.map { System.currentTimeMillis() },
    )
        .map { LocalDate.now() }
        .distinctUntilChanged()
        .map { poemRepository.dailyPoem(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val records: StateFlow<List<SleepRecordEntity>> = sleepRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayRecord: StateFlow<SleepRecordEntity?> = combine(records, today) { list, day ->
        list.firstOrNull { it.sleepDay == SleepDay.format(day) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val streak: StateFlow<Int> = combine(records, today) { list, day ->
        val completed = list.filter { it.isSuccess }.map { SleepDay.parse(it.sleepDay) }.toSet()
        StreakCalculator.currentStreak(completed, day)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val weeklyStats: StateFlow<WeeklyStats> = combine(records, today) { list, day ->
        StatsCalculator.compute(list, day)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsCalculator.compute(emptyList(), SleepDay.of(System.currentTimeMillis())),
    )

    fun checkInBed() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val day = SleepDay.format(SleepDay.of(now))
            if (sleepRepository.checkInBed(day, now) == CheckInResult.SUCCESS) {
                reminderScheduler.dismissNotification(ReminderType.BED)
                reminderScheduler.reschedule(ReminderType.BED)
            }
        }
    }

    fun checkInPhoneDown() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val day = SleepDay.format(SleepDay.of(now))
            if (sleepRepository.checkInPhoneDown(day, now) == CheckInResult.SUCCESS) {
                reminderScheduler.dismissNotification(ReminderType.PHONE_DOWN)
                reminderScheduler.reschedule(ReminderType.PHONE_DOWN)
            }
        }
    }

    fun undoBedCheckIn() {
        viewModelScope.launch {
            val day = SleepDay.format(SleepDay.of(System.currentTimeMillis()))
            val existing = sleepRepository.getByDay(day) ?: return@launch
            if (existing.bedTime == null) return@launch
            sleepRepository.updateRecord(day, bedTime = null, phoneDownTime = existing.phoneDownTime)
            reminderScheduler.reschedule(ReminderType.BED)
        }
    }

    fun undoPhoneCheckIn() {
        viewModelScope.launch {
            val day = SleepDay.format(SleepDay.of(System.currentTimeMillis()))
            val existing = sleepRepository.getByDay(day) ?: return@launch
            if (existing.phoneDownTime == null) return@launch
            sleepRepository.updateRecord(day, bedTime = existing.bedTime, phoneDownTime = null)
            reminderScheduler.reschedule(ReminderType.PHONE_DOWN)
        }
    }

    fun updateTodayBedTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val day = SleepDay.of(System.currentTimeMillis())
            val existing = todayRecord.value ?: sleepRepository.getByDay(SleepDay.format(day))
            val newBed = SleepDay.instantFor(day, LocalTime.of(hour, minute))
            sleepRepository.updateRecord(SleepDay.format(day), bedTime = newBed, phoneDownTime = existing?.phoneDownTime)
            reminderScheduler.reschedule(ReminderType.BED)
        }
    }

    fun updateTodayPhoneTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val day = SleepDay.of(System.currentTimeMillis())
            val existing = todayRecord.value ?: sleepRepository.getByDay(SleepDay.format(day))
            val newPhone = SleepDay.instantFor(day, LocalTime.of(hour, minute))
            sleepRepository.updateRecord(SleepDay.format(day), bedTime = existing?.bedTime, phoneDownTime = newPhone)
            reminderScheduler.reschedule(ReminderType.PHONE_DOWN)
        }
    }

    fun saveRecord(day: LocalDate, bed: LocalTime?, phone: LocalTime?) {
        viewModelScope.launch {
            val bedEpoch = bed?.let { SleepDay.instantFor(day, it) }
            val phoneEpoch = phone?.let { SleepDay.instantFor(day, it) }
            sleepRepository.updateRecord(SleepDay.format(day), bedEpoch, phoneEpoch)
            reminderScheduler.rescheduleAll()
        }
    }

    fun deleteRecord(day: LocalDate) {
        viewModelScope.launch {
            sleepRepository.deleteRecord(SleepDay.format(day))
            reminderScheduler.rescheduleAll()
        }
    }

    fun setBedTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setBedTime(hour, minute)
            reminderScheduler.clearFiredMark(ReminderType.BED)
            reminderScheduler.reschedule(ReminderType.BED)
        }
    }

    fun setPhoneTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setPhoneTime(hour, minute)
            reminderScheduler.clearFiredMark(ReminderType.PHONE_DOWN)
            reminderScheduler.reschedule(ReminderType.PHONE_DOWN)
        }
    }

    fun setReminderEnabled(type: ReminderType, enabled: Boolean) {
        viewModelScope.launch {
            when (type) {
                ReminderType.BED -> settingsRepository.setBedReminderEnabled(enabled)
                ReminderType.PHONE_DOWN -> settingsRepository.setPhoneReminderEnabled(enabled)
            }
            if (enabled) reminderScheduler.clearFiredMark(type)
            if (!enabled) reminderScheduler.dismissNotification(type)
            reminderScheduler.reschedule(type)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun importReminderMedia(
        type: ReminderType,
        uri: Uri,
        onResult: (ReminderMediaImport) -> Unit,
    ) {
        viewModelScope.launch { onResult(mediaStore.import(type, uri)) }
    }

    fun deleteReminderMediaFile(path: String?) {
        mediaStore.deleteFile(path)
    }

    fun saveReminderContent(type: ReminderType, content: ReminderContent) {
        viewModelScope.launch {
            val old = type.content(settingsRepository.settings.first())
            settingsRepository.setReminderContent(type, content)
            if (old.audioPath != content.audioPath) mediaStore.deleteFile(old.audioPath)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
            if (!enabled) {
                ReminderAudioService.stop(appContext)
                ReminderType.entries.forEach { reminderScheduler.dismissNotification(it) }
            }
            reminderScheduler.rescheduleAll()
        }
    }

    fun setSystemIslandEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSystemIslandEnabled(enabled) }
    }

    fun setExactAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setExactAlarmEnabled(enabled)
            reminderScheduler.rescheduleAll()
        }
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setBackgroundEnabled(enabled)
            if (!enabled) {
                ReminderAudioService.stop(appContext)
                ReminderType.entries.forEach { reminderScheduler.dismissNotification(it) }
            }
            reminderScheduler.rescheduleAll()
        }
    }

    // Re-arms both alarms when the app returns to the foreground, picking up permission
    // changes made in system settings (for example granting exact alarms).
    fun rescheduleReminders() {
        viewModelScope.launch { reminderScheduler.rescheduleAll() }
    }

    fun clearAllData() {
        viewModelScope.launch {
            reminderScheduler.cancelAll()
            ReminderType.entries.forEach { reminderScheduler.dismissNotification(it) }
            ReminderAudioService.stop(appContext)
            sleepRepository.clearAll()
            settingsRepository.clearAll()
            reminderScheduler.clearFiredState()
            mediaStore.deleteAll()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as GoodnightApp
                AppViewModel(
                    appContext = app.applicationContext,
                    sleepRepository = app.container.sleepRepository,
                    settingsRepository = app.container.settingsRepository,
                    reminderScheduler = app.container.reminderScheduler,
                    mediaStore = app.container.reminderMediaStore,
                    poemRepository = app.container.poemRepository,
                )
            }
        }
    }
}
