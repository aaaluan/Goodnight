package com.jinye.haomian.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jinye.haomian.reminders.ReminderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "user_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val bedHour: Int = 22,
    val bedMinute: Int = 30,
    val phoneHour: Int = 22,
    val phoneMinute: Int = 45,
    val bedReminderEnabled: Boolean = false,
    val phoneReminderEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val firstUseDay: String? = null,
    val bedContent: ReminderContent = ReminderContent(),
    val phoneContent: ReminderContent = ReminderContent(),
    val notificationsEnabled: Boolean = true,
    val islandEnabled: Boolean = true,
    val fullScreenEnabled: Boolean = true,
    val exactAlarmEnabled: Boolean = true,
    val backgroundEnabled: Boolean = true,
)

class UserSettingsRepository(private val context: Context) {

    private data class ContentKeys(
        val text: Preferences.Key<String>,
        val audioPath: Preferences.Key<String>,
        val audioName: Preferences.Key<String>,
        val videoPath: Preferences.Key<String>,
        val videoName: Preferences.Key<String>,
    )

    private object Keys {
        val BED_HOUR = intPreferencesKey("bed_hour")
        val BED_MINUTE = intPreferencesKey("bed_minute")
        val PHONE_HOUR = intPreferencesKey("phone_hour")
        val PHONE_MINUTE = intPreferencesKey("phone_minute")
        val BED_REMINDER_ENABLED = booleanPreferencesKey("bed_reminder_enabled")
        val PHONE_REMINDER_ENABLED = booleanPreferencesKey("phone_reminder_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FIRST_USE_DAY = stringPreferencesKey("first_use_day")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val FULL_SCREEN_ENABLED = booleanPreferencesKey("full_screen_enabled")
        val EXACT_ALARM_ENABLED = booleanPreferencesKey("exact_alarm_enabled")
        val BACKGROUND_ENABLED = booleanPreferencesKey("background_enabled")

        val bedContent = ContentKeys(
            text = stringPreferencesKey("bed_text"),
            audioPath = stringPreferencesKey("bed_audio_path"),
            audioName = stringPreferencesKey("bed_audio_name"),
            videoPath = stringPreferencesKey("bed_video_path"),
            videoName = stringPreferencesKey("bed_video_name"),
        )
        val phoneContent = ContentKeys(
            text = stringPreferencesKey("phone_text"),
            audioPath = stringPreferencesKey("phone_audio_path"),
            audioName = stringPreferencesKey("phone_audio_name"),
            videoPath = stringPreferencesKey("phone_video_path"),
            videoName = stringPreferencesKey("phone_video_name"),
        )
    }

    val settings: Flow<UserSettings> = context.dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            UserSettings(
                bedHour = prefs[Keys.BED_HOUR] ?: 22,
                bedMinute = prefs[Keys.BED_MINUTE] ?: 30,
                phoneHour = prefs[Keys.PHONE_HOUR] ?: 22,
                phoneMinute = prefs[Keys.PHONE_MINUTE] ?: 45,
                bedReminderEnabled = prefs[Keys.BED_REMINDER_ENABLED] ?: false,
                phoneReminderEnabled = prefs[Keys.PHONE_REMINDER_ENABLED] ?: false,
                themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                    ThemeMode.entries.firstOrNull { it.name == name }
                } ?: ThemeMode.SYSTEM,
                firstUseDay = prefs[Keys.FIRST_USE_DAY],
                bedContent = prefs.readContent(Keys.bedContent),
                phoneContent = prefs.readContent(Keys.phoneContent),
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: true,
                fullScreenEnabled = prefs[Keys.FULL_SCREEN_ENABLED] ?: true,
                exactAlarmEnabled = prefs[Keys.EXACT_ALARM_ENABLED] ?: true,
                backgroundEnabled = prefs[Keys.BACKGROUND_ENABLED] ?: true,
            )
        }

    private fun Preferences.readContent(keys: ContentKeys): ReminderContent = ReminderContent(
        text = this[keys.text] ?: "",
        audioPath = this[keys.audioPath],
        audioName = this[keys.audioName],
        videoPath = this[keys.videoPath],
        videoName = this[keys.videoName],
    )

    suspend fun setBedTime(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BED_HOUR] = hour
            prefs[Keys.BED_MINUTE] = minute
        }
    }

    suspend fun setPhoneTime(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PHONE_HOUR] = hour
            prefs[Keys.PHONE_MINUTE] = minute
        }
    }

    suspend fun setBedReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BED_REMINDER_ENABLED] = enabled }
    }

    suspend fun setPhoneReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PHONE_REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderContent(type: ReminderType, content: ReminderContent) {
        val keys = if (type == ReminderType.BED) Keys.bedContent else Keys.phoneContent
        context.dataStore.edit { prefs ->
            prefs[keys.text] = content.text
            writePath(prefs, keys.audioPath, keys.audioName, content.audioPath, content.audioName)
            writePath(prefs, keys.videoPath, keys.videoName, content.videoPath, content.videoName)
        }
    }

    private fun writePath(
        prefs: MutablePreferences,
        pathKey: Preferences.Key<String>,
        nameKey: Preferences.Key<String>,
        path: String?,
        name: String?,
    ) {
        if (path != null) {
            prefs[pathKey] = path
            if (name != null) prefs[nameKey] = name else prefs.remove(nameKey)
        } else {
            prefs.remove(pathKey)
            prefs.remove(nameKey)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setIslandEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ISLAND_ENABLED] = enabled }
    }

    suspend fun setFullScreenEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FULL_SCREEN_ENABLED] = enabled }
    }

    suspend fun setExactAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EXACT_ALARM_ENABLED] = enabled }
    }

    suspend fun setBackgroundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_ENABLED] = enabled }
    }

    suspend fun ensureFirstUseDay(day: String) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.FIRST_USE_DAY] == null) prefs[Keys.FIRST_USE_DAY] = day
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
