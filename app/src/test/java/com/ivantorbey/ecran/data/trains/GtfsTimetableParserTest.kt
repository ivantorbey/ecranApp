package com.ivantorbey.ecran.data.trains

import com.ivantorbey.ecran.domain.Direction
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class GtfsTimetableParserTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val monday = LocalDate.of(2026, 12, 14)
    private val gj = "StopPoint:OCETrain TER-87757641"

    private fun zip(files: Map<String, String>): File {
        val file = temp.newFile("gtfs.zip")
        ZipOutputStream(file.outputStream()).use { out ->
            files.forEach { (name, content) ->
                out.putNextEntry(ZipEntry(name))
                out.write(content.trimIndent().toByteArray())
                out.closeEntry()
            }
        }
        return file
    }

    private val sample = mapOf(
        // trips.txt first: the parser must not depend on the order inside the zip.
        "trips.txt" to """
            route_id,service_id,trip_id,trip_headsign,direction_id,block_id,shape_id
            R,S1,T_EAST,86001,0,,
            R,S1,T_WEST,86002,1,,
            R,S2,T_OTHER_DAY,86003,0,,
            R,S1,T_ENDS_HERE,86004,0,,
            R,S1,T_NO_PICKUP,86005,0,,
            R,S3,T_REMOVED,86006,0,,
        """,
        "stops.txt" to """
            stop_id,stop_name,stop_desc,stop_lat,stop_lon,zone_id,stop_url,location_type,parent_station
            StopArea:OCE87757641,Golfe Juan Vallauris,,43.56,7.0736,,,1,
            $gj,Golfe Juan Vallauris,,43.56,7.0736,,,0,StopArea:OCE87757641
            StopPoint:OCETrain TER-1,Cannes,,43.55,7.0194,,,0,
            StopPoint:OCETrain TER-2,VENTIMIGLIA,,43.79,7.6081,,,0,
            StopPoint:OCETrain TER-3,"Antibes, gare",,43.58,7.1191,,,0,
        """,
        "stop_times.txt" to """
            trip_id,arrival_time,departure_time,stop_id,stop_sequence,stop_headsign,pickup_type,drop_off_type,shape_dist_traveled
            T_EAST,08:00:00,08:00:00,StopPoint:OCETrain TER-1,1,,0,1,
            T_EAST,08:06:00,08:07:00,$gj,2,,0,0,
            T_EAST,08:11:00,08:11:00,StopPoint:OCETrain TER-3,3,,0,0,
            T_EAST,09:00:00,09:00:00,StopPoint:OCETrain TER-2,4,,1,0,
            T_WEST,24:05:00,24:06:00,$gj,1,,0,1,
            T_WEST,24:12:00,24:12:00,StopPoint:OCETrain TER-1,2,,1,0,
            T_OTHER_DAY,10:00:00,10:00:00,$gj,1,,0,1,
            T_OTHER_DAY,10:30:00,10:30:00,StopPoint:OCETrain TER-2,2,,1,0,
            T_ENDS_HERE,11:00:00,11:00:00,StopPoint:OCETrain TER-1,1,,0,1,
            T_ENDS_HERE,11:06:00,11:06:00,$gj,2,,1,0,
            T_NO_PICKUP,12:00:00,12:00:00,StopPoint:OCETrain TER-1,1,,0,1,
            T_NO_PICKUP,12:06:00,12:06:00,$gj,2,,1,0,
            T_NO_PICKUP,12:30:00,12:30:00,StopPoint:OCETrain TER-2,3,,1,0,
            T_REMOVED,13:00:00,13:00:00,$gj,1,,0,1,
            T_REMOVED,13:30:00,13:30:00,StopPoint:OCETrain TER-2,2,,1,0,
        """,
        "calendar.txt" to """
            service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date
            S3,1,1,1,1,1,1,1,20261201,20261231
        """,
        "calendar_dates.txt" to """
            service_id,date,exception_type
            S1,20261214,1
            S2,20261215,1
            S3,20261214,2
        """,
    )

    @Test
    fun `keeps departures of the station on the wanted dates`() {
        val departures = GtfsTimetableParser().parse(zip(sample), setOf(monday))

        assertEquals(listOf("86001", "86002"), departures.map { it.trainNumber })

        val east = departures[0]
        assertEquals(monday.atTime(8, 7), east.time)
        assertEquals("Vintimille", east.destination)
        assertEquals(Direction.TowardsNice, east.direction)

        val west = departures[1]
        assertEquals("after midnight", monday.plusDays(1).atTime(0, 6), west.time)
        assertEquals(monday, west.serviceDate)
        assertEquals("Cannes", west.destination)
        assertEquals(Direction.TowardsCannes, west.direction)
    }

    @Test
    fun `other dates come from calendar_dates`() {
        val departures = GtfsTimetableParser().parse(zip(sample), setOf(monday.plusDays(1)))
        assertEquals(listOf("86003", "86006"), departures.map { it.trainNumber })
    }

    @Test
    fun `quoted csv fields`() {
        assertEquals(listOf("a", "b, c", "d\"e"), splitCsvLine("a,\"b, c\",\"d\"\"e\""))
    }

    /** Run against the real SNCF file: GTFS_ZIP=/path/to/Export_OpenData_SNCF_GTFS_NewTripId.zip */
    @Test
    fun `real SNCF timetable (optional)`() {
        val path = System.getenv("GTFS_ZIP")
        assumeTrue(path != null && File(path).exists())
        val departures = GtfsTimetableParser().parse(File(path!!), setOf(monday))
        println("${departures.size} departures on $monday")
        departures.forEach { println("${it.time.toLocalTime()} ${it.trainNumber} ${it.destination} ${it.direction}") }
        assumeTrue(departures.isNotEmpty())
    }
}
