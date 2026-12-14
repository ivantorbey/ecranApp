package com.ivantorbey.ecran.domain

import java.time.LocalDateTime

/** One hour of the Open-Meteo forecast. [time] is the start of the hour. */
data class HourlyRain(
    val time: LocalDateTime,
    val precipitationMm: Double?,
    val probabilityPercent: Int?,
)

const val RAIN_MIN_PRECIPITATION_MM = 0.2
const val RAIN_MIN_PROBABILITY_PERCENT = 60

/** An hour is rainy if precipitation ≥ 0.2 mm OR probability ≥ 60 %. */
fun HourlyRain.isRainy(): Boolean =
    (precipitationMm ?: 0.0) >= RAIN_MIN_PRECIPITATION_MM ||
        (probabilityPercent ?: 0) >= RAIN_MIN_PROBABILITY_PERCENT

/**
 * First block of consecutive rainy hours remaining today.
 *
 * Only hours of [now]'s day that have not ended yet are considered (the current hour
 * counts). The block's end is exclusive: rain at 17h and 18h gives 17:00 → 19:00.
 * Returns null when no rain is left today.
 */
fun findRainAlert(hours: List<HourlyRain>, now: LocalDateTime): RainAlert? {
    val today = now.toLocalDate()
    val remaining = hours
        .filter { it.time.toLocalDate() == today && it.time.plusHours(1).isAfter(now) }
        .sortedBy { it.time }

    val startIndex = remaining.indexOfFirst { it.isRainy() }
    if (startIndex < 0) return null

    var last = remaining[startIndex]
    for (i in startIndex + 1 until remaining.size) {
        val hour = remaining[i]
        if (!hour.isRainy() || hour.time != last.time.plusHours(1)) break
        last = hour
    }
    return RainAlert(
        start = remaining[startIndex].time.toLocalTime(),
        end = last.time.plusHours(1).toLocalTime(),
    )
}

/** Rain shown by the "Tester la pluie" button: the next two hours (or the current one late at night). */
fun demoRainAlert(now: LocalDateTime): RainAlert {
    val hour = now.toLocalTime().withMinute(0).withSecond(0).withNano(0)
    val start = if (now.hour <= 21) hour.plusHours(1) else hour
    val end = if (start.hour >= 22) java.time.LocalTime.MIDNIGHT else start.plusHours(2)
    return RainAlert(start, end)
}
