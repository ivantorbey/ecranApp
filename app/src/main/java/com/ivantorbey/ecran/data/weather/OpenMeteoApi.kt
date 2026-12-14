package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.domain.HourlyRain
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

/** Golfe-Juan / Vallauris. */
object GolfeJuan {
    const val LATITUDE = 43.57
    const val LONGITUDE = 7.07
    const val TIMEZONE = "Europe/Paris"
}

/** Open-Meteo forecast API (free, no key). */
class OpenMeteoApi(
    private val client: HttpClient,
    private val baseUrl: String = "https://api.open-meteo.com/v1/forecast",
) {
    suspend fun hourlyRain(): List<HourlyRain> {
        val response: ForecastResponse = client.get(baseUrl) {
            parameter("latitude", GolfeJuan.LATITUDE)
            parameter("longitude", GolfeJuan.LONGITUDE)
            parameter("hourly", "precipitation,precipitation_probability")
            parameter("timezone", GolfeJuan.TIMEZONE)
            parameter("forecast_days", 1)
        }.body()
        return response.toHourlyRain()
    }
}

@Serializable
internal data class ForecastResponse(val hourly: Hourly) {
    @Serializable
    data class Hourly(
        val time: List<String>,
        val precipitation: List<Double?> = emptyList(),
        @SerialName("precipitation_probability")
        val precipitationProbability: List<Int?> = emptyList(),
    )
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
