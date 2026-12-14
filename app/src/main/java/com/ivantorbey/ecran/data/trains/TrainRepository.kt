package com.ivantorbey.ecran.data.trains

import android.util.Log
import com.ivantorbey.ecran.domain.Direction
import com.ivantorbey.ecran.domain.RealtimeUpdate
import com.ivantorbey.ecran.domain.ScheduledDeparture
import com.ivantorbey.ecran.domain.TrainPolling
import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/** Everything known about the trains: timetable (daily) + real-time updates (every minute). */
data class TrainBoard(
    val scheduled: List<ScheduledDeparture> = emptyList(),
    val timetableLoaded: Boolean = false,
    val realtime: List<RealtimeUpdate> = emptyList(),
    val realtimeAt: Instant? = null,
    /** Last real-time refresh failed. */
    val isStale: Boolean = false,
)

/**
 * SNCF open data, no API key:
 * - GTFS timetable (transport.data.gouv.fr / opendatasoft), re-checked every few hours and
 *   downloaded only when it changed (ETag), reduced to the station's departures for 3 days;
 * - GTFS-RT trip updates (delays, cancellations), polled every 6 minutes while collected.
 */
class TrainRepository(
    private val client: HttpClient,
    private val directory: File,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val timetableUrl: String = TIMETABLE_URL,
    private val realtimeUrl: String = REALTIME_URL,
    private val parser: GtfsTimetableParser = GtfsTimetableParser(),
    private val realtimeParser: GtfsRealtimeParser = GtfsRealtimeParser(),
) {
    private val state = MutableStateFlow(TrainBoard())
    private val timetableLock = Mutex()
    private val zipFile get() = File(directory, "gtfs.zip")
    private val cacheFile get() = File(directory, "timetable.json")
    private val json = Json { ignoreUnknownKeys = true }

    val board: StateFlow<TrainBoard> = state

    /** Timetable kept up to date + real-time polling, while collected (06:00-23:00). */
    fun liveUpdates(): Flow<TrainBoard> = channelFlow {
        launch { state.collect { send(it) } }
        launch {
            while (true) {
                ensureTimetable()
                delay(TIMETABLE_CHECK.toMillis())
            }
        }
        while (true) {
            refreshRealtime()
            delay(REALTIME_PERIOD.toMillis())
        }
    }

    /** Last known data without real-time polling (outside 06:00-23:00). */
    fun cached(): Flow<TrainBoard> = channelFlow {
        launch { state.collect { send(it) } }
        ensureTimetable(allowNetwork = false)
    }

    // ------------------------------------------------------------------ Timetable

    private suspend fun ensureTimetable(allowNetwork: Boolean = true) = timetableLock.withLock {
        withContext(Dispatchers.IO) {
            val today = LocalDate.now(clock)
            val wantedDates = (0L..2L).map { today.plusDays(it) }.toSet()
            val cache = readCache()
            if (!state.value.timetableLoaded && cache != null) publish(cache)

            val coversDates = cache != null && cache.dates.toSet().containsAll(wantedDates.map { it.toString() })
            val checkedRecently = cache != null &&
                Duration.between(Instant.ofEpochMilli(cache.checkedAt), clock.instant()) < TIMETABLE_MAX_AGE
            if (coversDates && checkedRecently) return@withContext
            if (!allowNetwork) return@withContext

            try {
                val etag = download(cache?.etag.takeIf { zipFile.exists() })
                if (etag == null && coversDates && cache != null) {
                    // 304 Not Modified and still covering the next days.
                    writeCache(cache.copy(checkedAt = clock.millis()))
                    return@withContext
                }
                val started = System.nanoTime()
                val departures = parser.parse(zipFile, wantedDates)
                Log.i(TAG, "Timetable: ${departures.size} departures parsed in ${(System.nanoTime() - started) / 1_000_000} ms")
                val fresh = TimetableCache(
                    etag = etag ?: cache?.etag,
                    checkedAt = clock.millis(),
                    dates = wantedDates.map { it.toString() }.sorted(),
                    departures = departures.map { it.toDto() },
                )
                writeCache(fresh)
                publish(fresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Timetable refresh failed", e)
            }
        }
    }

    /** Downloads the GTFS zip unless unchanged. Returns the new ETag, or null when not modified. */
    private suspend fun download(knownEtag: String?): String? {
        val response = client.get(timetableUrl) {
            expectSuccess = false
            timeout { requestTimeoutMillis = 180_000 }
            if (knownEtag != null) header(HttpHeaders.IfNoneMatch, knownEtag)
        }
        if (response.status == HttpStatusCode.NotModified) return null
        if (!response.status.isSuccess()) error("GTFS download: HTTP ${response.status.value}")
        directory.mkdirs()
        val tmp = File(directory, "gtfs.zip.part")
        tmp.writeBytes(response.bodyAsBytes())
        tmp.renameTo(zipFile)
        return response.headers[HttpHeaders.ETag] ?: "downloaded-${clock.millis()}"
    }

    private fun publish(cache: TimetableCache) {
        val departures = cache.departures.mapNotNull { it.toDomain() }
        state.update { it.copy(scheduled = departures, timetableLoaded = true) }
    }

    private fun readCache(): TimetableCache? = try {
        if (cacheFile.exists()) json.decodeFromString<TimetableCache>(cacheFile.readText()) else null
    } catch (e: Exception) {
        Log.w(TAG, "Unreadable timetable cache", e)
        null
    }

    private fun writeCache(cache: TimetableCache) {
        directory.mkdirs()
        val tmp = File(directory, "timetable.json.part")
        tmp.writeText(json.encodeToString(TimetableCache.serializer(), cache))
        tmp.renameTo(cacheFile)
    }

    // ------------------------------------------------------------------ Real time

    /** Fetches GTFS-RT. Returns true on success. */
    suspend fun refreshRealtime(): Boolean = try {
        val bytes = client.get(realtimeUrl).bodyAsBytes()
        val updates = withContext(Dispatchers.Default) { realtimeParser.parse(bytes) }
        state.update { it.copy(realtime = updates, realtimeAt = clock.instant(), isStale = false) }
        Log.d(TAG, "GTFS-RT: ${updates.size} trains at the station")
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "GTFS-RT refresh failed", e)
        state.update { it.copy(isStale = true) }
        false
    }

    companion object {
        private const val TAG = "TrainRepository"
        const val TIMETABLE_URL = "https://eu.ftp.opendatasoft.com/sncf/plandata/Export_OpenData_SNCF_GTFS_NewTripId.zip"
        const val REALTIME_URL = "https://proxy.transport.data.gouv.fr/resource/sncf-gtfs-rt-trip-updates"
        val REALTIME_PERIOD: Duration = TrainPolling.PERIOD
        val TIMETABLE_CHECK: Duration = Duration.ofMinutes(30)
        val TIMETABLE_MAX_AGE: Duration = Duration.ofHours(6)
    }
}

@Serializable
internal data class TimetableCache(
    val etag: String? = null,
    val checkedAt: Long = 0,
    val dates: List<String> = emptyList(),
    val departures: List<DepartureDto> = emptyList(),
)

@Serializable
internal data class DepartureDto(
    val train: String,
    val date: String,
    val time: String,
    val destination: String,
    val towardsNice: Boolean,
) {
    fun toDomain(): ScheduledDeparture? = runCatching {
        ScheduledDeparture(
            trainNumber = train,
            serviceDate = LocalDate.parse(date),
            time = LocalDateTime.parse(time),
            destination = destination,
            direction = if (towardsNice) Direction.TowardsNice else Direction.TowardsCannes,
        )
    }.getOrNull()
}

internal fun ScheduledDeparture.toDto() = DepartureDto(
    train = trainNumber,
    date = serviceDate.toString(),
    time = time.toString(),
    destination = destination,
    towardsNice = direction == Direction.TowardsNice,
)
