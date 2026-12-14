package com.ivantorbey.ecran.data.weather

import android.util.Log
import com.ivantorbey.ecran.data.JsonFileStore
import com.ivantorbey.ecran.domain.CurrentWeather
import com.ivantorbey.ecran.domain.DailyWeather
import com.ivantorbey.ecran.domain.HourlyRain
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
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
)

/**
 * Keeps the weather (rain hours, current weather, today's min/max) fresh while someone
 * collects [forecast]:
 * refresh every 30 min, retry after 5 min on failure, keep the last data meanwhile.
 */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val clock: Clock = Clock.systemUTC(),
    private val refreshInterval: Duration = Duration.ofMinutes(30),
    private val retryInterval: Duration = Duration.ofMinutes(5),
    /** Offline cache: the last good forecast survives a restart without network. */
    private val cache: JsonFileStore<WeatherCache>? = null,
) {
    private val state = MutableStateFlow<WeatherForecast?>(cache?.read()?.toDomain())
    private val refreshLock = Mutex()

    val current: StateFlow<WeatherForecast?> = state

    val forecast: Flow<WeatherForecast?> = channelFlow {
        launch { state.collect { send(it) } }
        while (true) {
            delay(refreshIfDue().toMillis())
        }
    }

    /** Fetches when the data is older than the refresh interval; returns the wait before the next check. */
    private suspend fun refreshIfDue(): Duration = refreshLock.withLock {
        val last = state.value
        val now = clock.instant()
        if (last != null && !last.isStale) {
            val age = Duration.between(last.fetchedAt, now)
            if (age < refreshInterval) return refreshInterval - age
        }
        return if (refresh()) refreshInterval else retryInterval
    }

    /** Forces a fetch. Returns true on success. */
    suspend fun refresh(): Boolean = try {
        val forecast = api.forecast()
        val fresh = WeatherForecast(forecast.hours, forecast.current, forecast.daily, clock.instant())
        state.value = fresh
        cache?.write(WeatherCache.from(fresh))
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Open-Meteo refresh failed", e)
        // No data yet: an empty, stale forecast still lets the UI show "offline".
        state.value = (state.value ?: WeatherForecast(emptyList(), null, null, Instant.EPOCH)).copy(isStale = true)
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
    )

    companion object {
        fun from(forecast: WeatherForecast) = WeatherCache(
            fetchedAt = forecast.fetchedAt.toEpochMilli(),
            hours = forecast.hours.map { Hour(it.time.toString(), it.precipitationMm, it.probabilityPercent) },
            current = forecast.current,
            daily = forecast.daily,
        )
    }
}
