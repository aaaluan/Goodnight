package com.jinye.haomian.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
)

class UserSettingsRepository(private val context: Context) {

    private object Keys {
        val BED_HOUR = intPreferencesKey("bed_hour")
        val BED_MINUTE = intPreferencesKey("bed_minute")
        val PHONE_HOUR = intPreferencesKey("phone_hour")
        val PHONE_MINUTE = intPreferencesKey("phone_minute")
        val BED_REMINDER_ENABLED = booleanPreferencesKey("bed_reminder_enabled")
        val PHONE_REMINDER_ENABLED = booleanPreferencesKey("phone_reminder_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FIRST_USE_DAY = stringPreferencesKey("first_use_day")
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
            )
        }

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

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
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
