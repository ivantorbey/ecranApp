package com.ivantorbey.ecran.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivantorbey.ecran.EcranApp
import com.ivantorbey.ecran.data.DashboardRepository
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.data.calendar.CalendarSnapshot
import com.ivantorbey.ecran.data.weather.WeatherRepository
import com.ivantorbey.ecran.domain.DashboardData
import com.ivantorbey.ecran.domain.TodayWeather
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
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class DashboardUiState(
    /** Current time, truncated to the minute. */
    val now: LocalDateTime,
    val data: DashboardData,
    val isNight: Boolean = false,
)

class DashboardViewModel(
    repository: DashboardRepository,
    settingsRepository: SettingsRepository,
    weatherRepository: WeatherRepository,
    calendarRepository: CalendarRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val ticks: SharedFlow<LocalDateTime> =
        minuteTicks().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Re-queried when the day or the chosen calendars change. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val calendar: Flow<CalendarSnapshot> =
        combine(ticks.map { it.toLocalDate() }, settingsRepository.settings) { date, settings ->
            Triple(date, settings.familyCalendars, settings.birthdayCalendars)
        }
            .distinctUntilChanged()
            .flatMapLatest { (date, family, birthday) -> calendarRepository.observe(date, family, birthday) }

    val uiState: StateFlow<DashboardUiState> =
        combine(
            ticks,
            repository.data,
            settingsRepository.settings,
            weatherRepository.forecast,
            calendar,
        ) { now, data, settings, weather, calendar ->
            DashboardUiState(
                now = now,
                data = data.copy(
                    agenda = calendar.events,
                    birthdays = calendar.birthdays,
                    calendarAccessMissing = calendar.permissionMissing,
                    // Recomputed every minute: a rain block that is over disappears right away.
                    rain = weather?.let { findRainAlert(it.hours, now) },
                    weather = weather
                        ?.takeIf { it.current != null || it.daily != null }
                        ?.let { TodayWeather(it.current, it.daily) },
                    isOffline = data.isOffline || weather?.isStale == true,
                ),
                isNight = settings.nightSchedule.isNight(now.toLocalTime()),
            )
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = DashboardUiState(currentMinute(), DashboardData()),
            )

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
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EcranApp
                DashboardViewModel(
                    repository = app.container.dashboardRepository,
                    settingsRepository = app.container.settingsRepository,
                    weatherRepository = app.container.weatherRepository,
                    calendarRepository = app.container.calendarRepository,
                )
            }
        }
    }
}
