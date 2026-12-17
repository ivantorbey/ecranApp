package com.ivantorbey.ecran.data.weather

import android.util.Log
import com.ivantorbey.ecran.data.JsonFileStore
import com.ivantorbey.ecran.domain.CurrentWeather
import com.ivantorbey.ecran.domain.DailyWeather
import com.ivantorbey.ecran.domain.HourlyRain
import com.ivantorbey.ecran.domain.Place
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import kotlinx.serialization.Serializable

/** Last known Open-Meteo forecast. [isStale] is true when the last refresh failed. */
data class WeatherForecast(
    val hours: List<HourlyRain>,
    val current: CurrentWeather?,
    val daily: DailyWeather?,
    val fetchedAt: Instant,
    val isStale: Boolean = false,
    val place: Place = Place.GolfeJuan,
)

/**
 * Keeps the weather (rain hours, current weather, today's min/max) fresh while someone
 * collects [forecast]:
 * refresh every 30 min, retry after 5 min on failure, keep the last data meanwhile.
 * When the chosen [place] changes, the new town is fetched at once and the old data is dropped.
 */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val clock: Clock = Clock.systemUTC(),
    private val refreshInterval: Duration = Duration.ofMinutes(30),
    private val retryInterval: Duration = Duration.ofMinutes(5),
    /** Offline cache: the last good forecast survives a restart without network. */
    private val cache: JsonFileStore<WeatherCache>? = null,
    private val place: Flow<Place> = flowOf(Place.GolfeJuan),
) {
    private val state = MutableStateFlow<WeatherForecast?>(cache?.read()?.toDomain())
    private val refreshLock = Mutex()

    val current: StateFlow<WeatherForecast?> = state

    @OptIn(ExperimentalCoroutinesApi::class)
    val forecast: Flow<WeatherForecast?> = place.distinctUntilChanged().flatMapLatest { place ->
        channelFlow {
            // Never show the weather of the previous town.
            launch { state.collect { send(it?.takeIf { f -> f.place == place }) } }
            while (true) {
                delay(refreshIfDue(place).toMillis())
            }
        }
    }

    /** Fetches when the data is older than the refresh interval; returns the wait before the next check. */
    private suspend fun refreshIfDue(place: Place): Duration = refreshLock.withLock {
        val last = state.value
        val now = clock.instant()
        if (last != null && last.place == place && !last.isStale) {
            val age = Duration.between(last.fetchedAt, now)
            if (age < refreshInterval) return refreshInterval - age
        }
        return if (refresh(place)) refreshInterval else retryInterval
    }

    /** Forces a fetch. Returns true on success. */
    suspend fun refresh(place: Place = Place.GolfeJuan): Boolean = try {
        val forecast = api.forecast(place)
        val fresh = WeatherForecast(forecast.hours, forecast.current, forecast.daily, clock.instant(), place = place)
        state.value = fresh
        cache?.write(WeatherCache.from(fresh))
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Open-Meteo refresh failed", e)
        // No data yet: an empty, stale forecast still lets the UI show "offline".
        val last = state.value?.takeIf { it.place == place }
            ?: WeatherForecast(emptyList(), null, null, Instant.EPOCH, place = place)
        state.value = last.copy(isStale = true)
        false
    }

    private companion object {
        const val TAG = "WeatherRepository"
    }
}

@Serializable
data class WeatherCache(
    val fetchedAt: Long,
    val hours: List<Hour> = emptyList(),
    val current: CurrentWeather? = null,
    val daily: DailyWeather? = null,
    /** Absent from the files written before the town could be chosen. */
    val place: Place = Place.GolfeJuan,
) {
    @Serializable
    data class Hour(val time: String, val mm: Double? = null, val pct: Int? = null)

    fun toDomain() = WeatherForecast(
        hours = hours.mapNotNull { h ->
            runCatching { HourlyRain(LocalDateTime.parse(h.time), h.mm, h.pct) }.getOrNull()
        },
        current = current,
        daily = daily,
        fetchedAt = Instant.ofEpochMilli(fetchedAt),
        place = place,
    )

    companion object {
        fun from(forecast: WeatherForecast) = WeatherCache(
            fetchedAt = forecast.fetchedAt.toEpochMilli(),
            hours = forecast.hours.map { Hour(it.time.toString(), it.precipitationMm, it.probabilityPercent) },
            current = forecast.current,
            daily = forecast.daily,
            place = forecast.place,
        )
    }
}
