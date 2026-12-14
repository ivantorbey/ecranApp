package com.ivantorbey.ecran.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Golfe-Juan–Vallauris station (UIC code). */
object GolfeJuanStation {
    const val UIC = "87757641"
    const val LONGITUDE = 7.073615
}

/** A theoretical departure from the station, from the GTFS timetable. */
data class ScheduledDeparture(
    val trainNumber: String,
    val serviceDate: LocalDate,
    val time: LocalDateTime,
    val destination: String,
    val direction: Direction,
)

/** Real-time information for one train on one service date (GTFS-RT). */
data class RealtimeUpdate(
    val trainNumber: String,
    val serviceDate: LocalDate,
    /** Expected departure from the station, when given. */
    val expectedDeparture: LocalDateTime? = null,
    /** Delay in seconds, used when no absolute time is given. */
    val delaySeconds: Int? = null,
    /** Whole train cancelled, or this station skipped. */
    val cancelled: Boolean = false,
)

private val eastKeywords = listOf("nice", "monaco", "menton", "vintimille", "ventimiglia", "villefranche", "beaulieu", "eze", "cap-d'ail", "antibes", "juan")
private val westKeywords = listOf("cannes", "grasse", "les arcs", "toulon", "marseille", "saint-raphael", "saint-raphaël", "frejus", "fréjus", "mandelieu", "theoule", "théoule", "la bocca")

/**
 * Direction of a train leaving Golfe-Juan, from its destination.
 * East (Nice, Monaco, Menton, Vintimille…) = towards Nice; west (Cannes, Grasse, Toulon…) =
 * towards Cannes. The destination longitude decides when known, the name otherwise.
 */
fun classifyDirection(destination: String, destinationLongitude: Double?): Direction? {
    if (destinationLongitude != null) {
        return if (destinationLongitude > GolfeJuanStation.LONGITUDE) Direction.TowardsNice else Direction.TowardsCannes
    }
    val name = destination.lowercase()
    return when {
        eastKeywords.any { it in name } -> Direction.TowardsNice
        westKeywords.any { it in name } -> Direction.TowardsCannes
        else -> null
    }
}

private val stationAliases = mapOf(
    "ventimiglia" to "Vintimille",
    "nice-ville" to "Nice",
    "nice ville" to "Nice",
)

/** "VENTIMIGLIA" → "Vintimille", "MARSEILLE ST CHARLES" → "Marseille St Charles". */
fun prettyStationName(raw: String): String {
    val trimmed = raw.trim()
    stationAliases[trimmed.lowercase()]?.let { return it }
    if (trimmed != trimmed.uppercase()) return trimmed
    return trimmed.lowercase().split(" ").joinToString(" ") { word ->
        word.split("-").joinToString("-") { part -> part.replaceFirstChar { it.titlecase() } }
    }
}

/** Real-time data is ignored when older than this (allows one missed refresh). */
val REALTIME_MAX_AGE: Duration = Duration.ofMinutes(15)

/** Real-time trains are polled every 6 minutes, from 06:00 to 23:00 only. */
object TrainPolling {
    val START: LocalTime = LocalTime.of(6, 0)
    val END: LocalTime = LocalTime.of(23, 0)
    val PERIOD: Duration = Duration.ofMinutes(6)

    fun isActive(time: LocalTime): Boolean = time >= START && time < END
}

/** Merges the timetable with real-time updates (matched by train number and service date). */
fun applyRealtime(
    scheduled: List<ScheduledDeparture>,
    updates: List<RealtimeUpdate>,
): List<Departure> {
    val byKey = updates.associateBy { it.trainNumber to it.serviceDate }
    return scheduled.map { departure ->
        val update = byKey[departure.trainNumber to departure.serviceDate]
        val realTime = when {
            update == null -> departure.time
            update.expectedDeparture != null -> update.expectedDeparture
            update.delaySeconds != null -> departure.time.plusSeconds(update.delaySeconds.toLong())
            else -> departure.time
        }
        Departure(
            direction = departure.direction,
            destination = departure.destination,
            baseTime = departure.time,
            // A train is never shown as leaving early.
            realTime = maxOf(realTime, departure.time),
            isCancelled = update?.cancelled == true,
            hasRealtime = update != null,
        )
    }
}

/**
 * The next departure in each direction: the first one, by scheduled time, that has not left
 * yet (expected time ≥ now). A cancelled train is shown until its scheduled time.
 */
fun nextDepartures(departures: List<Departure>, now: LocalDateTime): Pair<Departure?, Departure?> {
    val upcoming = departures
        .filter { (if (it.isCancelled) it.baseTime else it.realTime) >= now }
        .sortedBy { it.baseTime }
    return upcoming.firstOrNull { it.direction == Direction.TowardsNice } to
        upcoming.firstOrNull { it.direction == Direction.TowardsCannes }
}
