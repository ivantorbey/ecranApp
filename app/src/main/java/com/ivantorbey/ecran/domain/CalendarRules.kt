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
    val postItIds: Set<Long> = emptySet(),
)

/** Calendars chosen for each role, by display name; null = automatic, empty = none. */
data class CalendarSelection(
    val family: Set<String>? = null,
    val birthdays: Set<String>? = null,
    val postIt: Set<String>? = null,
)

private val birthdayKeywords = listOf("anniversaire", "birthday")
private val postItKeywords = listOf("post-it", "postit", "post it")

/**
 * Picks the Family, Birthdays and Post-it calendars by name (case and surrounding spaces
 * ignored). Several calendars can be selected for each role.
 *
 * A null selection means "automatic": birthdays = calendars whose name contains
 * "anniversaire" or "birthday"; post-it = names containing "post-it"; family = every visible
 * calendar that is neither. An empty selection means "none".
 */
fun resolveCalendars(calendars: List<CalendarInfo>, selection: CalendarSelection): ResolvedCalendars {
    fun Set<String>.matches(calendar: CalendarInfo) =
        any { calendar.name.trim().equals(it.trim(), ignoreCase = true) }

    fun pick(names: Set<String>?, keywords: List<String>): Set<Long> =
        if (names != null) {
            calendars.filter { names.matches(it) }
        } else {
            calendars.filter { c -> keywords.any { c.name.contains(it, ignoreCase = true) } }
        }.mapTo(HashSet()) { it.id }

    val birthdayIds = pick(selection.birthdays, birthdayKeywords)
    val postItIds = pick(selection.postIt, postItKeywords)
    val familyIds = if (selection.family != null) {
        calendars.filter { selection.family.matches(it) }
    } else {
        calendars.filter { it.visible && it.id !in birthdayIds && it.id !in postItIds }
    }.mapTo(HashSet()) { it.id }

    return ResolvedCalendars(familyIds, birthdayIds, postItIds)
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

/**
 * Birthdays of [date]: titles of the all-day events of the birthday calendars, as written.
 */
fun birthdayNames(
    instances: List<CalendarInstance>,
    calendarIds: Set<Long>,
    date: LocalDate,
): List<String> = instances
    .filter { it.calendarId in calendarIds && it.allDay && !it.cancelled && it.allDayDate() == date }
    .map { it.title.trim() }
    .filter { it.isNotEmpty() }
    .distinct()

/**
 * Post-it messages from the post-it calendars: the title of each event, dated from the event
 * start (local midnight for all-day events). Which one is shown, and for how long, is decided
 * by [PostItRules.current].
 */
fun calendarPostIts(
    instances: List<CalendarInstance>,
    calendarIds: Set<Long>,
    zone: ZoneId,
): List<PostIt> = instances
    .filter { it.calendarId in calendarIds && !it.cancelled && it.title.isNotBlank() }
    .map { instance ->
        val start = if (instance.allDay) instance.allDayDate().atStartOfDay(zone).toInstant() else Instant.ofEpochMilli(instance.beginMillis)
        PostIt(PostItRules.normalize(instance.title), start)
    }
    .distinct()
