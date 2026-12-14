package com.ivantorbey.ecran.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ivantorbey.ecran.domain.NightSchedule
import com.ivantorbey.ecran.domain.PostItRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.LocalTime

/** User settings. More fields join this class with the settings screen (step 9). */
data class AppSettings(
    val nightSchedule: NightSchedule = NightSchedule(),
    /** Selected calendar display names; null = automatic choice (see resolveCalendars). */
    val familyCalendars: Set<String>? = null,
    val birthdayCalendars: Set<String>? = null,
    /** How long a post-it stays on screen. */
    val postItLifetime: Duration = PostItRules.DEFAULT_LIFETIME,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.settingsStore

    private object Keys {
        val NightStart = intPreferencesKey("night_start_minute")
        val NightEnd = intPreferencesKey("night_end_minute")
        val FamilyCalendars = stringSetPreferencesKey("family_calendars")
        val BirthdayCalendars = stringSetPreferencesKey("birthday_calendars")
        val PostItLifetimeMinutes = longPreferencesKey("post_it_lifetime_minutes")
    }

    val settings: Flow<AppSettings> = store.data
        .map { prefs ->
            val defaults = NightSchedule()
            AppSettings(
                nightSchedule = NightSchedule(
                    start = prefs[Keys.NightStart]?.toLocalTime() ?: defaults.start,
                    end = prefs[Keys.NightEnd]?.toLocalTime() ?: defaults.end,
                ),
                familyCalendars = prefs[Keys.FamilyCalendars],
                birthdayCalendars = prefs[Keys.BirthdayCalendars],
                postItLifetime = prefs[Keys.PostItLifetimeMinutes]?.let { Duration.ofMinutes(it) }
                    ?: PostItRules.DEFAULT_LIFETIME,
            )
        }
        .distinctUntilChanged()

    suspend fun setNightSchedule(schedule: NightSchedule) {
        store.edit {
            it[Keys.NightStart] = schedule.start.toMinuteOfDay()
            it[Keys.NightEnd] = schedule.end.toMinuteOfDay()
        }
    }

    suspend fun setFamilyCalendars(names: Set<String>) {
        store.edit { it[Keys.FamilyCalendars] = names }
    }

    suspend fun setBirthdayCalendars(names: Set<String>) {
        store.edit { it[Keys.BirthdayCalendars] = names }
    }

    suspend fun setPostItLifetime(lifetime: Duration) {
        store.edit { it[Keys.PostItLifetimeMinutes] = lifetime.toMinutes() }
    }

    suspend fun clearCalendarSelection() {
        store.edit {
            it.remove(Keys.FamilyCalendars)
            it.remove(Keys.BirthdayCalendars)
        }
    }

    private fun Int.toLocalTime(): LocalTime = LocalTime.of(this / 60 % 24, this % 60)
    private fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute
}
