package com.ivantorbey.ecran.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class LineState { Past, Ongoing, Next, Upcoming, AllDay }

/** A row of the "Aujourd'hui" list: a calendar event or the rain block. */
sealed interface AgendaLine {
    val start: LocalDateTime
    val state: LineState

    data class Event(
        val event: AgendaEvent,
        override val state: LineState,
        /** Minutes before the start, only set for the [LineState.Next] event. */
        val minutesUntil: Long? = null,
    ) : AgendaLine {
        override val start: LocalDateTime get() = event.start
    }

    data class Rain(
        val alert: RainAlert,
        override val start: LocalDateTime,
        override val state: LineState,
    ) : AgendaLine
}

/**
 * Builds the rows of the "Aujourd'hui" list.
 *
 * Events are sorted by start time (all-day events first); the rain block is inserted as a
 * row. The first timed event that has not started yet is the [LineState.Next] one. When there are more than
 * [maxLines] rows, the oldest past rows are dropped first, then the latest ones.
 */
fun buildAgendaLines(
    events: List<AgendaEvent>,
    rain: RainAlert?,
    now: LocalDateTime,
    maxLines: Int = 4,
): List<AgendaLine> {
    val sorted = events.sortedWith(compareBy({ !it.allDay }, { it.start }))
    val nextId = sorted.firstOrNull { !it.allDay && it.start > now }?.id

    val eventLines = sorted.map { event ->
        when {
            event.allDay -> AgendaLine.Event(event, LineState.AllDay)
            event.id == nextId -> AgendaLine.Event(
                event = event,
                state = LineState.Next,
                minutesUntil = minutesUntil(now, event.start),
            )
            !event.end.isAfter(now) -> AgendaLine.Event(event, LineState.Past)
            !event.start.isAfter(now) -> AgendaLine.Event(event, LineState.Ongoing)
            else -> AgendaLine.Event(event, LineState.Upcoming)
        }
    }

    val rainLine = rain?.let { alert ->
        val day: LocalDate = now.toLocalDate()
        val start = day.atTime(alert.start)
        val state = if (!start.isAfter(now)) LineState.Ongoing else LineState.Upcoming
        AgendaLine.Rain(alert, start, state)
    }

    val all = (eventLines + listOfNotNull(rainLine))
        .sortedWith(compareBy({ it.state != LineState.AllDay }, { it.start }))
    if (all.size <= maxLines) return all

    // Drop the oldest past rows first (wherever they sit in the list), then the latest rows.
    val excess = all.size - maxLines
    val droppedPast = all.filter { it.state == LineState.Past }
        .sortedBy { it.start }
        .take(excess)
        .toSet()
    return all.filterNot { it in droppedPast }.take(maxLines)
}

/** Whole minutes from [now] to [target], rounded up, never negative. */
fun minutesUntil(now: LocalDateTime, target: LocalDateTime): Long {
    val seconds = Duration.between(now, target).seconds
    if (seconds <= 0) return 0
    return (seconds + 59) / 60
}
