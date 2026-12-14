package com.ivantorbey.ecran.domain

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * Night mode window, e.g. 23:00 → 06:30. [start] is inclusive, [end] exclusive.
 * The window may cross midnight. When start == end, night mode is disabled.
 */
data class NightSchedule(
    val start: LocalTime = LocalTime.of(23, 0),
    val end: LocalTime = LocalTime.of(6, 30),
) {
    fun isNight(time: LocalTime): Boolean = when {
        start == end -> false
        start < end -> time >= start && time < end
        else -> time >= start || time < end
    }
}

/** Position of the night clock, as alignment biases in [-1, 1]. */
data class ClockShift(val x: Float, val y: Float)

/**
 * Anti burn-in shift for the OLED night clock: a new pseudo-random position every
 * [periodMinutes] minutes, stable within a period.
 */
fun nightClockShift(now: LocalDateTime, periodMinutes: Int = 10, amplitude: Float = 0.6f): ClockShift {
    val epochMinute = now.toEpochSecond(ZoneOffset.UTC) / 60
    val random = Random(epochMinute / periodMinutes)
    return ClockShift(
        x = (random.nextFloat() * 2f - 1f) * amplitude,
        y = (random.nextFloat() * 2f - 1f) * amplitude,
    )
}
