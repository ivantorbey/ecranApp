package com.ivantorbey.ecran.data.weather

import android.util.Log
import com.ivantorbey.ecran.data.JsonFileStore
import com.ivantorbey.ecran.domain.Place
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Open-Meteo Marine (free, no key): sea surface temperature of the nearest sea cell. */
class OpenMeteoMarineApi(
    private val client: HttpClient,
    private val baseUrl: String = "https://marine-api.open-meteo.com/v1/marine",
) {
    /** °C, or null when the model has no value. */
    suspend fun seaSurfaceTemperature(): Double? {
        val response: MarineResponse = client.get(baseUrl) {
            parameter("latitude", Place.GolfeJuan.latitude)
            parameter("longitude", Place.GolfeJuan.longitude)
            parameter("current", "sea_surface_temperature")
            parameter("timezone", SCREEN_TIMEZONE)
        }.body()
        return response.current?.seaSurfaceTemperature
    }
}

@Serializable
internal data class MarineResponse(val current: Current? = null) {
    @Serializable
    data class Current(
        @SerialName("sea_surface_temperature") val seaSurfaceTemperature: Double? = null,
    )
}

data class SeaTemperature(val celsius: Double, val fetchedAt: Instant)

@Serializable
data class SeaTemperatureCache(val celsius: Double, val fetchedAt: Long) {
    fun toDomain() = SeaTemperature(celsius, Instant.ofEpochMilli(fetchedAt))
}

/**
 * Sea temperature at Golfe-Juan, refreshed every 4 hours (30 min after a failure) while
 * collected. The last value is kept when a refresh fails; null means nothing to show.
 */
class SeaTemperatureRepository(
    private val api: OpenMeteoMarineApi,
    private val clock: Clock = Clock.systemUTC(),
    private val refreshInterval: Duration = Duration.ofHours(4),
    private val retryInterval: Duration = Duration.ofMinutes(30),
    /** Older values are not shown. */
    private val maxAge: Duration = Duration.ofHours(24),
    /** Offline cache: the last value survives a restart without network. */
    private val cache: JsonFileStore<SeaTemperatureCache>? = null,
) {
    private val state = MutableStateFlow(cache?.read()?.toDomain())

    val current: StateFlow<SeaTemperature?> = state

    val temperature: Flow<SeaTemperature?> = channelFlow {
        launch { state.collect { send(it?.takeIf { v -> Duration.between(v.fetchedAt, clock.instant()) < maxAge }) } }
        while (true) {
            val last = state.value
            val age = last?.let { Duration.between(it.fetchedAt, clock.instant()) }
            if (age != null && age < refreshInterval) {
                delay((refreshInterval - age).toMillis())
                continue
            }
            delay((if (refresh()) refreshInterval else retryInterval).toMillis())
        }
    }

    /** Returns true on success (a value, or a definite "no value"). */
    suspend fun refresh(): Boolean = try {
        val celsius = api.seaSurfaceTemperature()
        state.value = celsius?.let { SeaTemperature(it, clock.instant()) }
        state.value?.let { cache?.write(SeaTemperatureCache(it.celsius, it.fetchedAt.toEpochMilli())) }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Sea temperature refresh failed", e)
        false
    }

    private companion object {
        const val TAG = "SeaTemperature"
    }
}
