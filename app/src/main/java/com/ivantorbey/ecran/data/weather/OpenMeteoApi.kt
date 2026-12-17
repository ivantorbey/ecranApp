package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.domain.CurrentWeather
import com.ivantorbey.ecran.domain.DailyWeather
import com.ivantorbey.ecran.domain.HourlyRain
import com.ivantorbey.ecran.domain.Place
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

/**
 * Timezone of the screen, used whatever the town: rain hours are compared with the clock
 * on the wall, so they must not be in the local time of a distant town.
 */
internal const val SCREEN_TIMEZONE = "Europe/Paris"

/** What one Open-Meteo call returns for today. */
data class OpenMeteoForecast(
    val hours: List<HourlyRain>,
    val current: CurrentWeather?,
    val daily: DailyWeather?,
)

/** Open-Meteo forecast API (free, no key). One call gives rain hours, current weather and today's min/max. */
class OpenMeteoApi(
    private val client: HttpClient,
    private val baseUrl: String = "https://api.open-meteo.com/v1/forecast",
) {
    suspend fun forecast(place: Place): OpenMeteoForecast {
        val response: ForecastResponse = client.get(baseUrl) {
            parameter("latitude", place.latitude)
            parameter("longitude", place.longitude)
            parameter("hourly", "precipitation,precipitation_probability")
            parameter("current", "temperature_2m,weather_code,is_day")
            parameter("daily", "temperature_2m_max,temperature_2m_min,weather_code")
            parameter("timezone", SCREEN_TIMEZONE)
            parameter("forecast_days", 1)
        }.body()
        return OpenMeteoForecast(
            hours = response.toHourlyRain(),
            current = response.current?.toDomain(),
            daily = response.daily?.toDomain(),
        )
    }
}

@Serializable
internal data class ForecastResponse(
    val hourly: Hourly,
    val current: Current? = null,
    val daily: Daily? = null,
) {
    @Serializable
    data class Hourly(
        val time: List<String>,
        val precipitation: List<Double?> = emptyList(),
        @SerialName("precipitation_probability")
        val precipitationProbability: List<Int?> = emptyList(),
    )

    @Serializable
    data class Current(
        @SerialName("temperature_2m") val temperature: Double? = null,
        @SerialName("weather_code") val weatherCode: Int? = null,
        @SerialName("is_day") val isDay: Int? = null,
    ) {
        fun toDomain(): CurrentWeather? {
            if (temperature == null || weatherCode == null) return null
            return CurrentWeather(temperature, weatherCode, isDay != 0)
        }
    }

    @Serializable
    data class Daily(
        @SerialName("temperature_2m_max") val max: List<Double?> = emptyList(),
        @SerialName("temperature_2m_min") val min: List<Double?> = emptyList(),
        @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    ) {
        fun toDomain(): DailyWeather? {
            val max = max.firstOrNull() ?: return null
            val min = min.firstOrNull() ?: return null
            return DailyWeather(min = min, max = max, weatherCode = weatherCode.firstOrNull() ?: 3)
        }
    }
}

/** Times are local ("2026-12-14T17:00") because the request sets the timezone. */
internal fun ForecastResponse.toHourlyRain(): List<HourlyRain> =
    hourly.time.mapIndexed { i, time ->
        HourlyRain(
            time = LocalDateTime.parse(time),
            precipitationMm = hourly.precipitation.getOrNull(i),
            probabilityPercent = hourly.precipitationProbability.getOrNull(i),
        )
    }
