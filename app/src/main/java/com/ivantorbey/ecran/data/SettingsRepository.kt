package com.ivantorbey.ecran.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ivantorbey.ecran.domain.CalendarSelection
import com.ivantorbey.ecran.domain.NightSchedule
import com.ivantorbey.ecran.domain.Place
import com.ivantorbey.ecran.domain.PostItRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.LocalTime

/** Accent colours offered in the settings (ARGB). The first one is the default. */
val ACCENT_CHOICES: List<Int> = listOf(
    0xFFF2A65A.toInt(), // orange (default)
    0xFF7FB2E5.toInt(), // blue
    0xFF6FCF97.toInt(), // green
    0xFFE58FB2.toInt(), // pink
    0xFFB79CED.toInt(), // purple
    0xFFF2D16B.toInt(), // yellow
)

/** User settings, stored with DataStore. */
data class AppSettings(
    val nightSchedule: NightSchedule = NightSchedule(),
    val accentColor: Int = ACCENT_CHOICES.first(),
    val showVerse: Boolean = true,
    val showSeaTemperature: Boolean = true,
    val showPostIt: Boolean = true,
    /** Selected calendar display names; null = automatic choice (see resolveCalendars). */
    val familyCalendars: Set<String>? = null,
    val birthdayCalendars: Set<String>? = null,
    val postItCalendars: Set<String>? = null,
    /** How long a post-it stays on screen. */
    val postItLifetime: Duration = PostItRules.DEFAULT_LIFETIME,
    /** Town of the weather and rain blocks. */
    val weatherPlace: Place = Place.GolfeJuan,
) {
    val calendarSelection: CalendarSelection
        get() = CalendarSelection(familyCalendars, birthdayCalendars, postItCalendars)
}

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.settingsStore

    private object Keys {
        val NightStart = intPreferencesKey("night_start_minute")
        val NightEnd = intPreferencesKey("night_end_minute")
        val FamilyCalendars = stringSetPreferencesKey("family_calendars")
        val BirthdayCalendars = stringSetPreferencesKey("birthday_calendars")
        val PostItCalendars = stringSetPreferencesKey("post_it_calendars")
        val PostItLifetimeMinutes = longPreferencesKey("post_it_lifetime_minutes")
        val AccentColor = intPreferencesKey("accent_color")
        val ShowVerse = booleanPreferencesKey("show_verse")
        val ShowSea = booleanPreferencesKey("show_sea_temperature")
        val ShowPostIt = booleanPreferencesKey("show_post_it")
        /** A [Place] as JSON. */
        val WeatherPlace = stringPreferencesKey("weather_place")
    }

    val settings: Flow<AppSettings> = store.data
        .map { prefs ->
            val defaults = NightSchedule()
            AppSettings(
                nightSchedule = NightSchedule(
                    start = prefs[Keys.NightStart]?.toLocalTime() ?: defaults.start,
                    end = prefs[Keys.NightEnd]?.toLocalTime() ?: defaults.end,
                ),
                accentColor = prefs[Keys.AccentColor] ?: ACCENT_CHOICES.first(),
                showVerse = prefs[Keys.ShowVerse] ?: true,
                showSeaTemperature = prefs[Keys.ShowSea] ?: true,
                showPostIt = prefs[Keys.ShowPostIt] ?: true,
                familyCalendars = prefs[Keys.FamilyCalendars],
                birthdayCalendars = prefs[Keys.BirthdayCalendars],
                postItCalendars = prefs[Keys.PostItCalendars],
                postItLifetime = prefs[Keys.PostItLifetimeMinutes]?.let { Duration.ofMinutes(it) }
                    ?: PostItRules.DEFAULT_LIFETIME,
                weatherPlace = prefs[Keys.WeatherPlace]?.toPlace() ?: Place.GolfeJuan,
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

    suspend fun setAccentColor(argb: Int) {
        store.edit { it[Keys.AccentColor] = argb }
    }

    suspend fun setShowVerse(show: Boolean) {
        store.edit { it[Keys.ShowVerse] = show }
    }

    suspend fun setShowSeaTemperature(show: Boolean) {
        store.edit { it[Keys.ShowSea] = show }
    }

    suspend fun setShowPostIt(show: Boolean) {
        store.edit { it[Keys.ShowPostIt] = show }
    }

    suspend fun setPostItCalendars(names: Set<String>) {
        store.edit { it[Keys.PostItCalendars] = names }
    }

    suspend fun setPostItLifetime(lifetime: Duration) {
        store.edit { it[Keys.PostItLifetimeMinutes] = lifetime.toMinutes() }
    }

    suspend fun setWeatherPlace(place: Place) {
        store.edit { it[Keys.WeatherPlace] = Json.encodeToString(Place.serializer(), place) }
    }

    suspend fun clearCalendarSelection() {
        store.edit {
            it.remove(Keys.FamilyCalendars)
            it.remove(Keys.BirthdayCalendars)
            it.remove(Keys.PostItCalendars)
        }
    }

    private fun String.toPlace(): Place? =
        runCatching { Json.decodeFromString(Place.serializer(), this) }.getOrNull()

    private fun Int.toLocalTime(): LocalTime = LocalTime.of(this / 60 % 24, this % 60)
    private fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute
}
