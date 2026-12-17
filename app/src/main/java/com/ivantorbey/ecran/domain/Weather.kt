package com.ivantorbey.ecran.domain

import kotlinx.serialization.Serializable

@Serializable
data class CurrentWeather(
    val temperature: Double,
    val weatherCode: Int,
    val isDay: Boolean,
)

@Serializable
data class DailyWeather(
    val min: Double,
    val max: Double,
    val weatherCode: Int,
)

/** Weather block of the dashboard. */
data class TodayWeather(
    val current: CurrentWeather?,
    val daily: DailyWeather?,
    /** Town name, null at home (Golfe-Juan): nothing to point out. */
    val placeName: String? = null,
)

enum class WeatherKind { Clear, PartlyCloudy, Cloudy, Fog, Drizzle, Rain, Showers, Snow, Storm }

/** WMO weather interpretation codes, as used by Open-Meteo. */
fun weatherKind(code: Int): WeatherKind = when (code) {
    0 -> WeatherKind.Clear
    1, 2 -> WeatherKind.PartlyCloudy
    3 -> WeatherKind.Cloudy
    45, 48 -> WeatherKind.Fog
    in 51..57 -> WeatherKind.Drizzle
    in 61..67 -> WeatherKind.Rain
    in 80..82 -> WeatherKind.Showers
    in 71..77, 85, 86 -> WeatherKind.Snow
    in 95..99 -> WeatherKind.Storm
    else -> WeatherKind.Cloudy
}

/** Short French label. */
fun WeatherKind.label(isDay: Boolean = true): String = when (this) {
    WeatherKind.Clear -> if (isDay) "Ensoleillé" else "Ciel dégagé"
    WeatherKind.PartlyCloudy -> "Éclaircies"
    WeatherKind.Cloudy -> "Nuageux"
    WeatherKind.Fog -> "Brouillard"
    WeatherKind.Drizzle -> "Bruine"
    WeatherKind.Rain -> "Pluie"
    WeatherKind.Showers -> "Averses"
    WeatherKind.Snow -> "Neige"
    WeatherKind.Storm -> "Orage"
}
