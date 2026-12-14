package com.ivantorbey.ecran.data.trains

import com.google.transit.realtime.GtfsRealtime.FeedEntity
import com.google.transit.realtime.GtfsRealtime.FeedHeader
import com.google.transit.realtime.GtfsRealtime.FeedMessage
import com.google.transit.realtime.GtfsRealtime.TripDescriptor
import com.google.transit.realtime.GtfsRealtime.TripUpdate
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeEvent
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate
import com.ivantorbey.ecran.domain.RealtimeUpdate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GtfsRealtimeParserTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val day = LocalDate.of(2026, 12, 14)
    private fun epoch(h: Int, m: Int) = day.atTime(h, m).atZone(paris).toEpochSecond()

    private fun entity(
        tripId: String,
        stopId: String,
        departure: StopTimeEvent? = null,
        tripRelationship: TripDescriptor.ScheduleRelationship = TripDescriptor.ScheduleRelationship.SCHEDULED,
        stopRelationship: StopTimeUpdate.ScheduleRelationship = StopTimeUpdate.ScheduleRelationship.SCHEDULED,
    ): FeedEntity {
        val stop = StopTimeUpdate.newBuilder().setStopId(stopId).setScheduleRelationship(stopRelationship)
        departure?.let { stop.setDeparture(it) }
        return FeedEntity.newBuilder()
            .setId(tripId)
            .setTripUpdate(
                TripUpdate.newBuilder()
                    .setTrip(
                        TripDescriptor.newBuilder()
                            .setTripId(tripId)
                            .setStartDate("20261214")
                            .setScheduleRelationship(tripRelationship),
                    )
                    .addStopTimeUpdate(stop),
            )
            .build()
    }

    private fun feed(vararg entities: FeedEntity): ByteArray = FeedMessage.newBuilder()
        .setHeader(FeedHeader.newBuilder().setGtfsRealtimeVersion("2.0"))
        .addAllEntity(entities.toList())
        .build()
        .toByteArray()

    @Test
    fun `keeps trains calling at Golfe-Juan with their expected time`() {
        val bytes = feed(
            entity("OCESA86076F", "StopArea:OCE87757641", StopTimeEvent.newBuilder().setDelay(0).setTime(epoch(22, 23)).build()),
            entity("OCESA99999F", "StopArea:OCE87751008", StopTimeEvent.newBuilder().setTime(epoch(22, 30)).build()),
        )
        assertEquals(
            listOf(RealtimeUpdate("86076", day, expectedDeparture = day.atTime(22, 23), delaySeconds = 0)),
            GtfsRealtimeParser().parse(bytes),
        )
    }

    @Test
    fun `cancelled trips and skipped stops`() {
        val bytes = feed(
            entity("OCESA86001F", "StopArea:OCE87757641", tripRelationship = TripDescriptor.ScheduleRelationship.CANCELED),
            entity("OCESA86002F", "StopArea:OCE87757641", stopRelationship = StopTimeUpdate.ScheduleRelationship.SKIPPED),
        )
        val updates = GtfsRealtimeParser().parse(bytes)
        assertEquals(listOf("86001", "86002"), updates.map { it.trainNumber })
        assertEquals(listOf(true, true), updates.map { it.cancelled })
    }

    @Test
    fun `train number from SNCF trip id`() {
        assertEquals("86076", GtfsRealtimeParser.trainNumber("OCESA86076F"))
        assertEquals("881103", GtfsRealtimeParser.trainNumber("OCESN881103F"))
    }
}
