package com.ivantorbey.ecran.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** A calendar of the device (CalendarContract.Calendars). */
data class CalendarInfo(
    val id: Long,
    val name: String,
    val accountName: String,
    val visible: Boolean,
    /** ARGB colour of the calendar. */
    val color: Int = 0,
)

/** An occurrence of an event (CalendarContract.Instances). Times in epoch millis. */
data class CalendarInstance(
    val id: Long,
    val calendarId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val cancelled: Boolean = false,
)

data class ResolvedCalendars(
    val familyIds: Set<Long>,
    val birthdayIds: Set<Long>,
)

private val birthdayKeywords = listOf("anniversaire", "birthday")

/**
 * Picks the Family and Birthdays calendars by name (case and surrounding spaces ignored).
 * Several calendars can be selected for each role.
 *
 * A null selection means "automatic": birthdays = calendars whose name contains
 * "anniversaire" or "birthday"; family = every visible calendar that is not a birthday one.
 * An empty selection means "none".
 */
fun resolveCalendars(
    calendars: List<CalendarInfo>,
    familyNames: Set<String>?,
    birthdayNames: Set<String>?,
): ResolvedCalendars {
    fun Set<String>.matches(calendar: CalendarInfo) =
        any { calendar.name.trim().equals(it.trim(), ignoreCase = true) }

    val birthdayIds = if (birthdayNames != null) {
        calendars.filter { birthdayNames.matches(it) }
    } else {
        calendars.filter { c -> birthdayKeywords.any { c.name.contains(it, ignoreCase = true) } }
    }.map { it.id }.toSet()

    val familyIds = if (familyNames != null) {
        calendars.filter { familyNames.matches(it) }
    } else {
        calendars.filter { it.visible && it.id !in birthdayIds }
    }.map { it.id }.toSet()

    return ResolvedCalendars(familyIds, birthdayIds)
}

/** Day of an all-day instance: CalendarContract stores them at midnight UTC. */
private fun CalendarInstance.allDayDate(): LocalDate =
    Instant.ofEpochMilli(beginMillis).atOffset(ZoneOffset.UTC).toLocalDate()

private fun Long.toLocalDateTime(zone: ZoneId): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)

/** Events of [calendarIds] that take place on [date]: all-day ones of that day, timed ones overlapping it. */
fun todayEvents(
    instances: List<CalendarInstance>,
    calendarIds: Set<Long>,
    date: LocalDate,
    zone: ZoneId,
): List<AgendaEvent> {
    val dayStart = date.atStartOfDay()
    val dayEnd = date.plusDays(1).atStartOfDay()
    return instances
        .filter { it.calendarId in calendarIds && !it.cancelled }
        .mapNotNull { instance ->
            if (instance.allDay) {
                if (instance.allDayDate() != date) return@mapNotNull null
                AgendaEvent(instance.id, instance.title.trim(), dayStart, dayEnd, allDay = true)
            } else {
                val start = instance.beginMillis.toLocalDateTime(zone)
                val end = instance.endMillis.toLocalDateTime(zone)
                if (!start.isBefore(dayEnd) || !end.isAfter(dayStart)) return@mapNotNull null
                AgendaEvent(instance.id, instance.title.trim(), start, end)
            }
        }
        .distinctBy { it.id }
        .sortedBy { it.start }
}

private val birthdayPrefix = Regex("""^(anniversaire\s+(de\s+|d['’]\s*)|birthday\s+of\s+)""", RegexOption.IGNORE_CASE)

/**
 * First names celebrated on [date]: titles of the all-day events of the birthday calendars.
 * "Anniversaire de Léa" is shortened to "Léa".
 */
fun birthdayNames(
    instances: List<CalendarInstance>,
    calendarIds: Set<Long>,
    date: LocalDate,
): List<String> = instances
    .filter { it.calendarId in calendarIds && it.allDay && !it.cancelled && it.allDayDate() == date }
    .map { it.title.trim().replace(birthdayPrefix, "").trim() }
    .filter { it.isNotEmpty() }
    .distinct()
