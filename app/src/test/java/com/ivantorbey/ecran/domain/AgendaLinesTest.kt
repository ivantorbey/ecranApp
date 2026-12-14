package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class AgendaLinesTest {
    private val day = LocalDateTime.of(2026, 12, 14, 0, 0)
    private fun at(h: Int, m: Int = 0) = day.withHour(h).withMinute(m)
    private fun event(id: Long, startH: Int, endH: Int) = AgendaEvent(id, "E$id", at(startH), at(endH))

    @Test
    fun `states are past, ongoing, next and upcoming`() {
        val now = at(10, 30)
        val lines = buildAgendaLines(
            listOf(event(1, 8, 9), event(2, 10, 11), event(3, 12, 13), event(4, 15, 16)),
            rain = null,
            now = now,
        ).filterIsInstance<AgendaLine.Event>()

        assertEquals(
            listOf(LineState.Past, LineState.Ongoing, LineState.Next, LineState.Upcoming),
            lines.map { it.state },
        )
        assertEquals(90L, lines[2].minutesUntil)
        assertNull(lines[3].minutesUntil)
    }

    @Test
    fun `rain is inserted in chronological order`() {
        val lines = buildAgendaLines(
            listOf(event(1, 9, 10), event(2, 18, 19)),
            rain = RainAlert(LocalTime.of(17, 0), LocalTime.of(19, 0)),
            now = at(8),
        )
        assertTrue(lines[1] is AgendaLine.Rain)
        assertEquals(3, lines.size)
    }

    @Test
    fun `oldest past rows are dropped first when over the limit`() {
        val events = listOf(event(1, 7, 8), event(2, 8, 9), event(3, 9, 10), event(4, 12, 13), event(5, 14, 15))
        val lines = buildAgendaLines(events, rain = null, now = at(11), maxLines = 4)
        assertEquals(listOf(2L, 3L, 4L, 5L), lines.map { (it as AgendaLine.Event).event.id })
    }

    @Test
    fun `latest rows are dropped when upcoming rows alone exceed the limit`() {
        val events = (1L..6L).map { event(it, 10 + it.toInt(), 11 + it.toInt()) }
        val lines = buildAgendaLines(events, rain = null, now = at(9), maxLines = 4)
        assertEquals(listOf(1L, 2L, 3L, 4L), lines.map { (it as AgendaLine.Event).event.id })
    }

    @Test
    fun `minutesUntil rounds up and never goes negative`() {
        assertEquals(1L, minutesUntil(at(10), at(10).plusSeconds(10)))
        assertEquals(0L, minutesUntil(at(10), at(9)))
    }

    @Test
    fun `all-day events come first and are never the next event`() {
        val allDay = AgendaEvent(9, "Vacances", day, day.plusDays(1), allDay = true)
        val lines = buildAgendaLines(listOf(event(1, 12, 13), allDay), rain = null, now = at(10))
            .filterIsInstance<AgendaLine.Event>()
        assertEquals(listOf(9L, 1L), lines.map { it.event.id })
        assertEquals(listOf(LineState.AllDay, LineState.Next), lines.map { it.state })
    }

    @Test
    fun `past rows are dropped before an all-day row`() {
        val allDay = AgendaEvent(9, "Vacances", day, day.plusDays(1), allDay = true)
        val events = listOf(allDay, event(1, 8, 9), event(2, 12, 13), event(3, 14, 15), event(4, 16, 17))
        val lines = buildAgendaLines(events, rain = null, now = at(10), maxLines = 4)
        assertEquals(listOf(9L, 2L, 3L, 4L), lines.map { (it as AgendaLine.Event).event.id })
    }
}
