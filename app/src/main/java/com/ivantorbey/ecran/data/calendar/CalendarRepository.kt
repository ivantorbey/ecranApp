package com.ivantorbey.ecran.data.calendar

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.ivantorbey.ecran.domain.AgendaEvent
import com.ivantorbey.ecran.domain.CalendarInfo
import com.ivantorbey.ecran.domain.CalendarInstance
import com.ivantorbey.ecran.domain.CalendarSelection
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.birthdayNames
import com.ivantorbey.ecran.domain.calendarPostIts
import com.ivantorbey.ecran.domain.resolveCalendars
import com.ivantorbey.ecran.domain.todayEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/** What the dashboard needs from the calendars for one day. */
data class CalendarSnapshot(
    val events: List<AgendaEvent> = emptyList(),
    val birthdays: List<String> = emptyList(),
    /** Messages of the post-it calendars (recent events; the shown one is chosen later). */
    val postIts: List<PostIt> = emptyList(),
    val permissionMissing: Boolean = false,
)

/**
 * Reads today's family events and birthdays through CalendarContract.
 * Reloads on calendar changes (ContentObserver), every 5 minutes, and on demand.
 */
class CalendarRepository(context: Context) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver
    private val refreshRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val permission = MutableStateFlow(hasPermission())

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /** Call after the permission was granted, or to force a reload. */
    fun refresh() {
        permission.value = hasPermission()
        refreshRequests.tryEmit(Unit)
    }

    /**
     * Today's snapshot, reloaded on every calendar change. The observer is registered again
     * once the permission is granted: one registered without it gets no notifications.
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    fun observe(
        date: LocalDate,
        selection: CalendarSelection,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Flow<CalendarSnapshot> = permission.flatMapLatest { granted ->
        if (!granted) {
            flowOf(CalendarSnapshot(permissionMissing = true))
        } else {
            merge(calendarChanges().debounce(500), ticker(REFRESH_MILLIS), refreshRequests)
                .onStart { emit(Unit) }
                .conflate()
                .map { load(date, selection, zone) }
        }
    }.flowOn(Dispatchers.IO)

    /** All calendars of the device, for the settings screen, sorted by account then name. */
    suspend fun calendars(): List<CalendarInfo> = withContext(Dispatchers.IO) {
        if (hasPermission()) {
            queryCalendars().sortedWith(compareBy({ it.accountName.lowercase() }, { it.name.lowercase() }))
        } else {
            emptyList()
        }
    }

    private fun load(date: LocalDate, selection: CalendarSelection, zone: ZoneId): CalendarSnapshot {
        if (!hasPermission()) return CalendarSnapshot(permissionMissing = true)
        return try {
            val resolved = resolveCalendars(queryCalendars(), selection)
            val instances = queryInstances(date, zone)
            CalendarSnapshot(
                events = todayEvents(instances, resolved.familyIds, date, zone),
                birthdays = birthdayNames(instances, resolved.birthdayIds, date),
                postIts = calendarPostIts(instances, resolved.postItIds, zone),
            )
        } catch (e: SecurityException) {
            CalendarSnapshot(permissionMissing = true)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Calendar query failed", e)
            CalendarSnapshot()
        }
    }

    private fun queryCalendars(): List<CalendarInfo> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.CALENDAR_COLOR,
        )
        val result = mutableListOf<CalendarInfo>()
        resolver.query(CalendarContract.Calendars.CONTENT_URI, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                result += CalendarInfo(
                    id = c.getLong(0),
                    name = c.getString(1).orEmpty(),
                    accountName = c.getString(2).orEmpty(),
                    visible = c.getInt(3) == 1,
                    color = c.getInt(4),
                )
            }
        }
        return result
    }

    /**
     * Instances around [date]: a day of margin after it catches all-day events stored in UTC;
     * a week before it covers post-its that are still displayed (lifetime up to 7 days).
     */
    private fun queryInstances(date: LocalDate, zone: ZoneId): List<CalendarInstance> {
        val begin = date.minusDays(8).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, begin)
            ContentUris.appendId(it, end)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances._ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.STATUS,
        )
        val result = mutableListOf<CalendarInstance>()
        resolver.query(uri, projection, null, null, CalendarContract.Instances.BEGIN)?.use { c ->
            while (c.moveToNext()) {
                result += CalendarInstance(
                    id = c.getLong(0),
                    calendarId = c.getLong(1),
                    title = c.getString(2).orEmpty(),
                    beginMillis = c.getLong(3),
                    endMillis = c.getLong(4),
                    allDay = c.getInt(5) == 1,
                    cancelled = !c.isNull(6) && c.getInt(6) == CalendarContract.Events.STATUS_CANCELED,
                )
            }
        }
        return result
    }

    private fun calendarChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        try {
            resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot observe calendars", e)
        }
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    private fun ticker(periodMillis: Long): Flow<Unit> = flow {
        while (true) {
            delay(periodMillis)
            emit(Unit)
        }
    }

    private companion object {
        const val TAG = "CalendarRepository"
        const val REFRESH_MILLIS = 5 * 60 * 1000L
    }
}
