package com.jinye.haomian.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jinye.haomian.domain.Poem
import com.jinye.haomian.domain.PoemDeck
import com.jinye.haomian.domain.PoemDeckState
import com.jinye.haomian.domain.PoemLibrary
import com.jinye.haomian.domain.SleepDay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.LocalDate

private val Context.poemDataStore by preferencesDataStore(name = "daily_poem")

class PoemRepository(private val context: Context) {

    /** Today's poem; the same poem is returned all day, and a new one is drawn on the next day. */
    suspend fun dailyPoem(today: LocalDate = LocalDate.now()): Poem =
        runCatching { loadAndDraw(today) }.getOrElse { PoemLibrary.fallbackFor(today) }

    private suspend fun loadAndDraw(today: LocalDate): Poem {
        val date = SleepDay.format(today)
        val prefs = context.poemDataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()
        val storedDate = prefs[KEY_DATE]
        val storedCurrent = prefs[KEY_CURRENT]
        val storedRemaining = prefs[KEY_REMAINING]
        val state = if (storedDate != null || storedCurrent != null || storedRemaining != null) {
            PoemDeckState(
                date = storedDate,
                currentId = storedCurrent,
                remaining = storedRemaining.orEmpty()
                    .split(',')
                    .mapNotNull { it.trim().toIntOrNull() },
            )
        } else {
            null
        }
        val draw = PoemDeck.draw(
            state,
            date,
            PoemLibrary.ids,
            preferred = PoemLibrary.preferredPoemIds(today),
        ) ?: return PoemLibrary.fallbackFor(today)
        if (draw.state != state) {
            context.poemDataStore.edit { p ->
                p[KEY_DATE] = draw.state.date.orEmpty()
                draw.state.currentId?.let { p[KEY_CURRENT] = it } ?: p.remove(KEY_CURRENT)
                p[KEY_REMAINING] = draw.state.remaining.joinToString(",")
            }
        }
        return PoemLibrary.byId(draw.poemId) ?: PoemLibrary.fallbackFor(today)
    }

    private companion object {
        val KEY_DATE = stringPreferencesKey("poem_date")
        val KEY_CURRENT = intPreferencesKey("poem_current_id")
        val KEY_REMAINING = stringPreferencesKey("poem_remaining_ids")
    }
}
