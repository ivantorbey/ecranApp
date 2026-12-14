package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TrainsTest {
    private val day = LocalDate.of(2026, 12, 14)
    private fun at(h: Int, m: Int) = day.atTime(h, m)

    private fun scheduled(train: String, h: Int, m: Int, direction: Direction, destination: String = "X") =
        ScheduledDeparture(train, day, at(h, m), destination, direction)

    // ------------------------------------------------------------ Direction

    @Test
    fun `destinations east of Golfe-Juan go towards Nice`() {
        assertEquals(Direction.TowardsNice, classifyDirection("Vintimille", 7.61))
        assertEquals(Direction.TowardsNice, classifyDirection("Menton", 7.49))
        assertEquals(Direction.TowardsNice, classifyDirection("Nice", 7.26))
        assertEquals(Direction.TowardsNice, classifyDirection("Monaco", 7.42))
    }

    @Test
    fun `destinations west of Golfe-Juan go towards Cannes`() {
        assertEquals(Direction.TowardsCannes, classifyDirection("Cannes", 7.02))
        assertEquals(Direction.TowardsCannes, classifyDirection("Grasse", 6.92))
        assertEquals(Direction.TowardsCannes, classifyDirection("Les Arcs", 6.48))
        assertEquals(Direction.TowardsCannes, classifyDirection("Marseille St Charles", 5.38))
    }

    @Test
    fun `without coordinates the name decides`() {
        assertEquals(Direction.TowardsNice, classifyDirection("VENTIMIGLIA", null))
        assertEquals(Direction.TowardsNice, classifyDirection("Monaco-Monte-Carlo", null))
        assertEquals(Direction.TowardsCannes, classifyDirection("Toulon", null))
        assertEquals(Direction.TowardsCannes, classifyDirection("Grasse", null))
        assertNull(classifyDirection("Paris Gare de Lyon", null))
    }

    @Test
    fun `station names are cleaned up`() {
        assertEquals("Vintimille", prettyStationName("VENTIMIGLIA"))
        assertEquals("Nice", prettyStationName("Nice-Ville"))
        assertEquals("Marseille St-Charles", prettyStationName("MARSEILLE ST-CHARLES"))
        assertEquals("Grasse", prettyStationName("Grasse"))
    }

    // ------------------------------------------------------------ Real time

    @Test
    fun `no real-time data means theoretical time`() {
        val departure = applyRealtime(listOf(scheduled("86076", 22, 13, Direction.TowardsNice)), emptyList()).single()
        assertEquals(TrainStatus.Scheduled, departure.status)
        assertEquals(departure.baseTime, departure.realTime)
    }

    @Test
    fun `delay from the expected time`() {
        val update = RealtimeUpdate("86076", day, expectedDeparture = at(22, 18))
        val departure = applyRealtime(listOf(scheduled("86076", 22, 13, Direction.TowardsNice)), listOf(update)).single()
        assertEquals(TrainStatus.Delayed(5), departure.status)
        assertEquals(at(22, 18), departure.realTime)
    }

    @Test
    fun `delay in seconds when no absolute time is given`() {
        val update = RealtimeUpdate("86076", day, delaySeconds = 180)
        val departure = applyRealtime(listOf(scheduled("86076", 22, 13, Direction.TowardsNice)), listOf(update)).single()
        assertEquals(TrainStatus.Delayed(3), departure.status)
    }

    @Test
    fun `on time when real time matches the timetable`() {
        val update = RealtimeUpdate("86076", day, expectedDeparture = at(22, 13))
        val departure = applyRealtime(listOf(scheduled("86076", 22, 13, Direction.TowardsNice)), listOf(update)).single()
        assertEquals(TrainStatus.OnTime, departure.status)
    }

    @Test
    fun `cancelled train`() {
        val update = RealtimeUpdate("86076", day, cancelled = true)
        val departure = applyRealtime(listOf(scheduled("86076", 22, 13, Direction.TowardsNice)), listOf(update)).single()
        assertEquals(TrainStatus.Cancelled, departure.status)
    }

    @Test
    fun `updates are matched by train number and date`() {
        val update = RealtimeUpdate("86076", day.plusDays(1), delaySeconds = 600)
        val departure = applyRealtime(listOf(scheduled("86076", 22, 13, Direction.TowardsNice)), listOf(update)).single()
        assertFalse(departure.hasRealtime)
    }

    // ------------------------------------------------------------ Next departures

    @Test
    fun `next train in each direction`() {
        val departures = applyRealtime(
            listOf(
                scheduled("1", 8, 0, Direction.TowardsNice),
                scheduled("2", 8, 10, Direction.TowardsCannes),
                scheduled("3", 8, 20, Direction.TowardsNice),
                scheduled("4", 8, 40, Direction.TowardsCannes),
            ),
            emptyList(),
        )
        val (nice, cannes) = nextDepartures(departures, at(8, 5))
        assertEquals(at(8, 20), nice?.baseTime)
        assertEquals(at(8, 10), cannes?.baseTime)
    }

    @Test
    fun `a delayed train is still shown until it actually leaves`() {
        val departures = applyRealtime(
            listOf(scheduled("1", 8, 0, Direction.TowardsNice), scheduled("3", 8, 20, Direction.TowardsNice)),
            listOf(RealtimeUpdate("1", day, expectedDeparture = at(8, 9))),
        )
        assertEquals("delayed train first", at(8, 0), nextDepartures(departures, at(8, 5)).first?.baseTime)
        assertEquals(at(8, 20), nextDepartures(departures, at(8, 10)).first?.baseTime)
    }

    @Test
    fun `a cancelled train is shown until its scheduled time`() {
        val departures = applyRealtime(
            listOf(scheduled("1", 8, 0, Direction.TowardsCannes), scheduled("2", 8, 30, Direction.TowardsCannes)),
            listOf(RealtimeUpdate("1", day, cancelled = true)),
        )
        assertTrue(nextDepartures(departures, at(7, 55)).second!!.isCancelled)
        assertEquals(at(8, 30), nextDepartures(departures, at(8, 1)).second?.baseTime)
    }

    @Test
    fun `no train left in a direction`() {
        val departures = applyRealtime(listOf(scheduled("1", 8, 0, Direction.TowardsNice)), emptyList())
        assertEquals(null to null, nextDepartures(departures, at(9, 0)))
    }

    @Test
    fun `gtfs times after midnight belong to the next day`() {
        val time: LocalDateTime? = com.ivantorbey.ecran.data.trains.GtfsTimetableParser.gtfsTime(day, "24:10:00")
        assertEquals(day.plusDays(1).atTime(0, 10), time)
    }

    @Test
    fun `real-time trains are polled from 06h00 to 23h00 only`() {
        assertFalse(TrainPolling.isActive(java.time.LocalTime.of(5, 59)))
        assertTrue(TrainPolling.isActive(java.time.LocalTime.of(6, 0)))
        assertTrue(TrainPolling.isActive(java.time.LocalTime.of(14, 0)))
        assertTrue(TrainPolling.isActive(java.time.LocalTime.of(22, 59)))
        assertFalse(TrainPolling.isActive(java.time.LocalTime.of(23, 0)))
        assertFalse(TrainPolling.isActive(java.time.LocalTime.of(2, 0)))
        assertEquals(java.time.Duration.ofMinutes(6), TrainPolling.PERIOD)
    }
}
