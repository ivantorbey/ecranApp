package com.ivantorbey.ecran.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

/** One event of the family calendar for today. */
data class AgendaEvent(
    val id: Long,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val allDay: Boolean = false,
)

/**
 * First block of consecutive rainy hours remaining today.
 * [end] is exclusive: rain at 17h and 18h gives start = 17:00, end = 19:00.
 */
data class RainAlert(
    val start: LocalTime,
    val end: LocalTime,
)

enum class Direction { TowardsNice, TowardsCannes }

/** A train leaving Golfe-Juan–Vallauris. */
data class Departure(
    val direction: Direction,
    val destination: String,
    /** Scheduled departure time. */
    val baseTime: LocalDateTime,
    /** Real-time departure time (equals [baseTime] when on time). */
    val realTime: LocalDateTime,
    val isCancelled: Boolean = false,
    /** False when no real-time data covers this train (more than ~1 h ahead): theoretical time. */
    val hasRealtime: Boolean = true,
) {
    val delayMinutes: Long get() = Duration.between(baseTime, realTime).toMinutes()

    val status: TrainStatus
        get() = when {
            isCancelled -> TrainStatus.Cancelled
            !hasRealtime -> TrainStatus.Scheduled
            delayMinutes > 0 -> TrainStatus.Delayed(delayMinutes)
            else -> TrainStatus.OnTime
        }
}

sealed interface TrainStatus {
    data object OnTime : TrainStatus
    data class Delayed(val minutes: Long) : TrainStatus
    data object Cancelled : TrainStatus
    /** Timetable only, no real-time information yet. */
    data object Scheduled : TrainStatus
}

data class Verse(
    val text: String,
    /** e.g. "Ps 118.24" */
    val reference: String,
    val translation: String = "Segond 1910",
)

data class PostIt(
    val message: String,
    val createdAt: Instant,
)

/** Everything the dashboard shows, independent of the current minute. */
data class DashboardData(
    val agenda: List<AgendaEvent> = emptyList(),
    val rain: RainAlert? = null,
    val birthdays: List<String> = emptyList(),
    val trainTowardsNice: Departure? = null,
    val trainTowardsCannes: Departure? = null,
    /** Train timetable not downloaded yet. */
    val trainsLoading: Boolean = false,
    val weather: TodayWeather? = null,
    val seaTemperature: Double? = null,
    val verse: Verse? = null,
    val postIt: PostIt? = null,
    /** READ_CALENDAR not granted: the agenda cannot be shown. */
    val calendarAccessMissing: Boolean = false,
    /** True when at least one source failed and cached data is shown. */
    val isOffline: Boolean = false,
)
