package com.ivantorbey.ecran.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class LineState { Past, Ongoing, Next, Upcoming }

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
 * Events are sorted by start time; the rain block is inserted as a row. The first event
 * that has not started yet is the [LineState.Next] one. When there are more than
 * [maxLines] rows, the oldest past rows are dropped first, then the latest ones.
 */
fun buildAgendaLines(
    events: List<AgendaEvent>,
    rain: RainAlert?,
    now: LocalDateTime,
    maxLines: Int = 4,
): List<AgendaLine> {
    val sorted = events.sortedBy { it.start }
    val nextId = sorted.firstOrNull { it.start > now }?.id

    val eventLines = sorted.map { event ->
        when {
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

    val all = (eventLines + listOfNotNull(rainLine)).sortedBy { it.start }
    if (all.size <= maxLines) return all

    val pastCount = all.count { it.state == LineState.Past }
    val dropPast = minOf(pastCount, all.size - maxLines)
    return all.drop(dropPast).take(maxLines)
}

/** Whole minutes from [now] to [target], rounded up, never negative. */
fun minutesUntil(now: LocalDateTime, target: LocalDateTime): Long {
    val seconds = Duration.between(now, target).seconds
    if (seconds <= 0) return 0
    return (seconds + 59) / 60
}
