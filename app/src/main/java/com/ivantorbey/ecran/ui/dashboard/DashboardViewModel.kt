package com.ivantorbey.ecran.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivantorbey.ecran.EcranApp
import com.ivantorbey.ecran.data.DemoRepository
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.data.calendar.CalendarSnapshot
import com.ivantorbey.ecran.data.trains.TrainBoard
import com.ivantorbey.ecran.data.trains.TrainRepository
import com.ivantorbey.ecran.data.postit.PostItRepository
import com.ivantorbey.ecran.data.verse.VerseRepository
import com.ivantorbey.ecran.data.weather.SeaTemperature
import com.ivantorbey.ecran.data.weather.SeaTemperatureRepository
import com.ivantorbey.ecran.data.weather.WeatherForecast
import com.ivantorbey.ecran.data.weather.WeatherRepository
import com.ivantorbey.ecran.domain.Departure
import com.ivantorbey.ecran.domain.REALTIME_MAX_AGE
import com.ivantorbey.ecran.domain.Place
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.PostItRules
import com.ivantorbey.ecran.domain.TrainPolling
import com.ivantorbey.ecran.domain.Verse
import com.ivantorbey.ecran.domain.applyRealtime
import com.ivantorbey.ecran.domain.nextDepartures
import com.ivantorbey.ecran.domain.DashboardData
import com.ivantorbey.ecran.domain.TodayWeather
import com.ivantorbey.ecran.domain.demoRainAlert
import com.ivantorbey.ecran.domain.findRainAlert
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class DashboardUiState(
    /** Current time, truncated to the minute. */
    val now: LocalDateTime,
    val data: DashboardData,
    val isNight: Boolean = false,
)

class DashboardViewModel(
    settingsRepository: SettingsRepository,
    weatherRepository: WeatherRepository,
    calendarRepository: CalendarRepository,
    trainRepository: TrainRepository,
    seaTemperatureRepository: SeaTemperatureRepository,
    verseRepository: VerseRepository,
    postItRepository: PostItRepository,
    demoRepository: DemoRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val ticks: SharedFlow<LocalDateTime> =
        minuteTicks().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Re-queried when the day or the chosen calendars change. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val calendar: Flow<CalendarSnapshot> =
        combine(ticks.map { it.toLocalDate() }, settingsRepository.settings) { date, settings ->
            date to settings.calendarSelection
        }
            .distinctUntilChanged()
            .flatMapLatest { (date, selection) -> calendarRepository.observe(date, selection) }

    /** Real-time trains are polled every 6 minutes, from 06:00 to 23:00 only. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val trains: Flow<TrainBoard> =
        ticks.map { TrainPolling.isActive(it.toLocalTime()) }
            .distinctUntilChanged()
            .flatMapLatest { active -> if (active) trainRepository.liveUpdates() else trainRepository.cached() }

    private data class Sources(
        val weather: WeatherForecast?,
        val calendar: CalendarSnapshot,
        val trains: TrainBoard,
        val extras: Extras,
    )

    private data class Extras(
        val sea: SeaTemperature?,
        val verse: Verse?,
        val postIt: PostIt?,
    )

    /** Verse of the day, picked again when the date changes. */
    private val verse: Flow<Verse?> =
        ticks.map { it.toLocalDate() }.distinctUntilChanged().map { verseRepository.verseFor(it) }

    private val sources: Flow<Sources> =
        combine(
            weatherRepository.forecast,
            calendar,
            trains,
            combine(seaTemperatureRepository.temperature, verse, postItRepository.postIt, ::Extras),
            ::Sources,
        )

    val uiState: StateFlow<DashboardUiState> =
        combine(
            ticks,
            settingsRepository.settings,
            sources,
            demoRepository.demo,
        ) { now, settings, (weather, calendar, trains, extras), demo ->
            val (sea, verse, postIt) = extras
            val (towardsNice, towardsCannes) = nextTrains(trains, now)
            val instant = clock.instant()
            // Weather kept from the disk cache is shown for a few hours only.
            val weatherIsRecent = weather != null && Duration.between(weather.fetchedAt, instant) < WEATHER_MAX_AGE
            DashboardUiState(
                now = now,
                data = DashboardData(
                    agenda = calendar.events,
                    birthdays = calendar.birthdays +
                        listOfNotNull(DemoRepository.BIRTHDAY_TITLE.takeIf { demo.birthdayActive(instant) }),
                    calendarAccessMissing = calendar.permissionMissing,
                    // Recomputed every minute: a rain block that is over disappears right away.
                    rain = if (demo.rainActive(instant)) demoRainAlert(now) else weather?.let { findRainAlert(it.hours, now) },
                    weather = weather
                        ?.takeIf { weatherIsRecent && (it.current != null || it.daily != null) }
                        ?.let { TodayWeather(it.current, it.daily, it.place.name.takeIf { _ -> it.place != Place.GolfeJuan }) },
                    // Hidden when unavailable or turned off.
                    seaTemperature = sea?.celsius?.takeIf { settings.showSeaTemperature },
                    verse = verse?.takeIf { settings.showVerse },
                    // Re-evaluated every minute: an expired post-it disappears by itself.
                    postIt = PostItRules.current(postIt, calendar.postIts, settings.postItLifetime, instant)
                        ?.takeIf { settings.showPostIt },
                    trainTowardsNice = towardsNice,
                    trainTowardsCannes = towardsCannes,
                    trainsLoading = !trains.timetableLoaded,
                    isOffline = weather?.isStale == true || trains.isStale,
                ),
                isNight = settings.nightSchedule.isNight(now.toLocalTime()),
            )
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = DashboardUiState(currentMinute(), DashboardData()),
            )

    /** Next train each way; stale real-time data is ignored. */
    private fun nextTrains(board: TrainBoard, now: LocalDateTime): Pair<Departure?, Departure?> {
        val fresh = board.realtimeAt?.let { Duration.between(it, clock.instant()) < REALTIME_MAX_AGE } == true
        val departures = applyRealtime(board.scheduled, if (fresh) board.realtime else emptyList())
        return nextDepartures(departures, now)
    }

    /** Emits the current minute right away, then at each minute change. */
    private fun minuteTicks(): Flow<LocalDateTime> = flow {
        while (true) {
            emit(currentMinute())
            val millis = clock.millis()
            delay(60_000 - millis % 60_000 + 20)
        }
    }

    private fun currentMinute(): LocalDateTime =
        LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES)

    companion object {
        /** Current weather from the disk cache is not shown when older than this. */
        val WEATHER_MAX_AGE: Duration = Duration.ofHours(3)

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EcranApp
                DashboardViewModel(
                    settingsRepository = app.container.settingsRepository,
                    weatherRepository = app.container.weatherRepository,
                    calendarRepository = app.container.calendarRepository,
                    trainRepository = app.container.trainRepository,
                    seaTemperatureRepository = app.container.seaTemperatureRepository,
                    verseRepository = app.container.verseRepository,
                    postItRepository = app.container.postItRepository,
                    demoRepository = app.container.demoRepository,
                )
            }
        }
    }
}
