package com.ivantorbey.ecran.data.trains

import com.ivantorbey.ecran.domain.GolfeJuanStation
import com.ivantorbey.ecran.domain.ScheduledDeparture
import com.ivantorbey.ecran.domain.classifyDirection
import com.ivantorbey.ecran.domain.prettyStationName
import java.io.BufferedReader
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipFile

/**
 * Extracts the departures of one station from the SNCF GTFS timetable (zip, ~5 MB packed,
 * ~60 MB of stop_times). Everything is streamed; only the trips calling at the station are kept.
 */
class GtfsTimetableParser(private val stationUic: String = GolfeJuanStation.UIC) {

    private class TripAtStation(
        val departureTime: String,
        val lastStopId: String,
    )

    fun parse(zip: File, dates: Set<LocalDate>): List<ScheduledDeparture> = ZipFile(zip).use { file ->
        fun reader(name: String): BufferedReader? =
            file.getEntry(name)?.let { file.getInputStream(it).bufferedReader(Charsets.UTF_8) }

        // stops.txt: names and longitudes; the station's own stop ids.
        val stops = HashMap<String, Pair<String, Double?>>()
        val stationStopIds = HashSet<String>()
        reader("stops.txt")?.use { r ->
            readCsv(r) { row ->
                val id = row["stop_id"] ?: return@readCsv
                stops[id] = (row["stop_name"].orEmpty()) to row["stop_lon"]?.toDoubleOrNull()
                if (id.endsWith(stationUic) || id.endsWith("-$stationUic")) stationStopIds += id
            }
        }

        // stop_times.txt: trips calling at the station (with pickup) and their last stop.
        val tripsAtStation = HashMap<String, TripAtStation>()
        reader("stop_times.txt")?.use { r ->
            var currentTrip: String? = null
            var stationDeparture: String? = null
            var lastStop: String? = null
            var lastSequence = -1
            fun flush() {
                val trip = currentTrip ?: return
                val departure = stationDeparture ?: return
                val last = lastStop ?: return
                if (last !in stationStopIds) tripsAtStation[trip] = TripAtStation(departure, last)
            }
            readCsv(r) { row ->
                val trip = row["trip_id"] ?: return@readCsv
                if (trip != currentTrip) {
                    flush()
                    currentTrip = trip
                    stationDeparture = null
                    lastStop = null
                    lastSequence = -1
                }
                val stopId = row["stop_id"].orEmpty()
                val sequence = row["stop_sequence"]?.toIntOrNull() ?: 0
                if (stopId in stationStopIds && row["pickup_type"] != "1") {
                    stationDeparture = row["departure_time"]
                }
                if (sequence > lastSequence) {
                    lastSequence = sequence
                    lastStop = stopId
                }
            }
            flush()
        }

        // trips.txt: service id and train number of the kept trips.
        data class TripInfo(val serviceId: String, val trainNumber: String)
        val tripInfo = HashMap<String, TripInfo>()
        reader("trips.txt")?.use { r ->
            readCsv(r) { row ->
                val trip = row["trip_id"] ?: return@readCsv
                if (trip !in tripsAtStation) return@readCsv
                tripInfo[trip] = TripInfo(row["service_id"].orEmpty(), row["trip_headsign"].orEmpty())
            }
        }

        // calendar_dates.txt (and calendar.txt if present): which services run on the wanted dates.
        val wanted = dates.associateBy { it.format(BASIC_DATE) }
        val neededServices = tripInfo.values.mapTo(HashSet()) { it.serviceId }
        val serviceDates = HashMap<String, MutableSet<LocalDate>>()
        reader("calendar.txt")?.use { r ->
            readCsv(r) { row ->
                val service = row["service_id"] ?: return@readCsv
                if (service !in neededServices) return@readCsv
                val start = row["start_date"] ?: return@readCsv
                val end = row["end_date"] ?: return@readCsv
                for ((key, date) in wanted) {
                    if (key < start || key > end) continue
                    val day = DAY_COLUMNS[date.dayOfWeek.value - 1]
                    if (row[day] == "1") serviceDates.getOrPut(service) { HashSet() } += date
                }
            }
        }
        reader("calendar_dates.txt")?.use { r ->
            readCsv(r) { row ->
                val service = row["service_id"] ?: return@readCsv
                if (service !in neededServices) return@readCsv
                val date = wanted[row["date"]] ?: return@readCsv
                when (row["exception_type"]) {
                    "1" -> serviceDates.getOrPut(service) { HashSet() } += date
                    "2" -> serviceDates[service]?.remove(date)
                }
            }
        }

        tripsAtStation.flatMap { (tripId, atStation) ->
            val info = tripInfo[tripId] ?: return@flatMap emptyList()
            val runsOn = serviceDates[info.serviceId] ?: return@flatMap emptyList()
            val (rawName, longitude) = stops[atStation.lastStopId] ?: ("" to null)
            val destination = prettyStationName(rawName)
            val direction = classifyDirection(destination, longitude) ?: return@flatMap emptyList()
            runsOn.mapNotNull { date ->
                ScheduledDeparture(
                    trainNumber = info.trainNumber,
                    serviceDate = date,
                    time = gtfsTime(date, atStation.departureTime) ?: return@mapNotNull null,
                    destination = destination,
                    direction = direction,
                )
            }
        }.sortedBy { it.time }
    }

    companion object {
        private val BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE
        private val DAY_COLUMNS = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")

        /** GTFS times may go past 24:00 ("25:10:00" = 01:10 the next day). */
        fun gtfsTime(serviceDate: LocalDate, time: String): LocalDateTime? {
            val parts = time.trim().split(":")
            if (parts.size < 2) return null
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val s = parts.getOrNull(2)?.toIntOrNull() ?: 0
            return serviceDate.atStartOfDay().plusSeconds(h * 3600L + m * 60L + s)
        }
    }
}

/** Minimal CSV reader: header row gives the column names; quoted fields are supported. */
internal inline fun readCsv(reader: BufferedReader, onRow: (CsvRow) -> Unit) {
    val header = reader.readLine()?.removePrefix("﻿")?.let(::splitCsvLine) ?: return
    val index = header.withIndex().associate { (i, name) -> name.trim() to i }
    val row = CsvRow(index)
    while (true) {
        val line = reader.readLine() ?: break
        if (line.isEmpty()) continue
        row.values = splitCsvLine(line)
        onRow(row)
    }
}

/** One CSV row, read by column name. Reused for every line to avoid allocations. */
internal class CsvRow(private val index: Map<String, Int>) {
    var values: List<String> = emptyList()
    operator fun get(column: String): String? = index[column]?.let { values.getOrNull(it) }
}

internal fun splitCsvLine(line: String): List<String> {
    if ('"' !in line) return line.split(',')
    val fields = ArrayList<String>()
    val current = StringBuilder()
    var quoted = false
    var i = 0
    while (i < line.length) {
        val c = line[i]
        when {
            quoted && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { current.append('"'); i++ }
            c == '"' -> quoted = !quoted
            c == ',' && !quoted -> { fields += current.toString(); current.clear() }
            else -> current.append(c)
        }
        i++
    }
    fields += current.toString()
    return fields
}
