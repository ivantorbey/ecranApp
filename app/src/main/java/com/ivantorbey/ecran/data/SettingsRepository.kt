package com.ivantorbey.ecran.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ivantorbey.ecran.domain.NightSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalTime

/** User settings. More fields join this class with the settings screen (step 9). */
data class AppSettings(
    val nightSchedule: NightSchedule = NightSchedule(),
    /** Calendar display names; null = automatic choice (see resolveCalendars). */
    val familyCalendarName: String? = null,
    val birthdayCalendarName: String? = null,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.settingsStore

    private object Keys {
        val NightStart = intPreferencesKey("night_start_minute")
        val NightEnd = intPreferencesKey("night_end_minute")
        val FamilyCalendar = stringPreferencesKey("family_calendar_name")
        val BirthdayCalendar = stringPreferencesKey("birthday_calendar_name")
    }

    val settings: Flow<AppSettings> = store.data
        .map { prefs ->
            val defaults = NightSchedule()
            AppSettings(
                nightSchedule = NightSchedule(
                    start = prefs[Keys.NightStart]?.toLocalTime() ?: defaults.start,
                    end = prefs[Keys.NightEnd]?.toLocalTime() ?: defaults.end,
                ),
                familyCalendarName = prefs[Keys.FamilyCalendar],
                birthdayCalendarName = prefs[Keys.BirthdayCalendar],
            )
        }
        .distinctUntilChanged()

    suspend fun setNightSchedule(schedule: NightSchedule) {
        store.edit {
            it[Keys.NightStart] = schedule.start.toMinuteOfDay()
            it[Keys.NightEnd] = schedule.end.toMinuteOfDay()
        }
    }

    suspend fun setCalendars(familyName: String?, birthdayName: String?) {
        store.edit {
            if (familyName.isNullOrBlank()) it.remove(Keys.FamilyCalendar) else it[Keys.FamilyCalendar] = familyName
            if (birthdayName.isNullOrBlank()) it.remove(Keys.BirthdayCalendar) else it[Keys.BirthdayCalendar] = birthdayName
        }
    }

    private fun Int.toLocalTime(): LocalTime = LocalTime.of(this / 60 % 24, this % 60)
    private fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute
}
