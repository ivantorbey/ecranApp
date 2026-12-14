package com.ivantorbey.ecran.data.trains

import com.google.transit.realtime.GtfsRealtime.FeedMessage
import com.google.transit.realtime.GtfsRealtime.TripDescriptor
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate
import com.ivantorbey.ecran.domain.GolfeJuanStation
import com.ivantorbey.ecran.domain.RealtimeUpdate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Reads the SNCF GTFS-RT trip updates and keeps those calling at the station.
 * SNCF trip ids look like "OCESA86076F": the train number is the digits.
 */
class GtfsRealtimeParser(
    private val stationUic: String = GolfeJuanStation.UIC,
    private val zone: ZoneId = ZoneId.of("Europe/Paris"),
) {
    fun parse(bytes: ByteArray): List<RealtimeUpdate> {
        val feed = FeedMessage.parseFrom(bytes)
        return feed.entityList.mapNotNull { entity ->
            if (!entity.hasTripUpdate()) return@mapNotNull null
            val tripUpdate = entity.tripUpdate
            val trip = tripUpdate.trip
            val trainNumber = trainNumber(trip.tripId) ?: return@mapNotNull null
            val serviceDate = runCatching { LocalDate.parse(trip.startDate, DateTimeFormatter.BASIC_ISO_DATE) }
                .getOrNull() ?: return@mapNotNull null
            val tripCancelled = trip.scheduleRelationship == TripDescriptor.ScheduleRelationship.CANCELED
            val stop = tripUpdate.stopTimeUpdateList.firstOrNull { it.stopId.contains(stationUic) }
            if (stop == null && !tripCancelled) return@mapNotNull null

            val event = stop?.let { if (it.hasDeparture()) it.departure else if (it.hasArrival()) it.arrival else null }
            RealtimeUpdate(
                trainNumber = trainNumber,
                serviceDate = serviceDate,
                expectedDeparture = event?.takeIf { it.hasTime() && it.time > 0 }
                    ?.let { LocalDateTime.ofInstant(Instant.ofEpochSecond(it.time), zone) },
                delaySeconds = event?.takeIf { it.hasDelay() }?.delay,
                cancelled = tripCancelled ||
                    stop?.scheduleRelationship == StopTimeUpdate.ScheduleRelationship.SKIPPED,
            )
        }
    }

    companion object {
        private val digits = Regex("""\d+""")

        fun trainNumber(tripId: String): String? = digits.find(tripId)?.value
    }
}
