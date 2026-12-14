package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class CalendarRulesTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 12, 14)

    private val calendars = listOf(
        CalendarInfo(1, "Famille", "a@gmail.com", visible = true),
        CalendarInfo(2, "Anniversaires", "a@gmail.com", visible = true),
        CalendarInfo(3, "Travail", "a@gmail.com", visible = true),
        CalendarInfo(4, "Caché", "a@gmail.com", visible = false),
    )

    private fun millis(dateTime: LocalDateTime, zone: ZoneId = paris) =
        dateTime.atZone(zone).toInstant().toEpochMilli()

    private fun timed(id: Long, cal: Long, title: String, start: LocalDateTime, end: LocalDateTime) =
        CalendarInstance(id, cal, title, millis(start), millis(end), allDay = false)

    /** All-day instances are stored from midnight UTC to midnight UTC. */
    private fun allDay(id: Long, cal: Long, title: String, date: LocalDate) = CalendarInstance(
        id, cal, title,
        millis(date.atStartOfDay(), ZoneOffset.UTC),
        millis(date.plusDays(1).atStartOfDay(), ZoneOffset.UTC),
        allDay = true,
    )

    @Test
    fun `calendars are picked by configured names, ignoring case and spaces`() {
        val resolved = resolveCalendars(calendars, familyNames = setOf(" famille "), birthdayNames = setOf("ANNIVERSAIRES"))
        assertEquals(setOf(1L), resolved.familyIds)
        assertEquals(setOf(2L), resolved.birthdayIds)
    }

    @Test
    fun `several calendars can be selected, hidden ones included`() {
        val resolved = resolveCalendars(calendars, familyNames = setOf("Famille", "Caché"), birthdayNames = null)
        assertEquals(setOf(1L, 4L), resolved.familyIds)
    }

    @Test
    fun `an empty selection selects nothing`() {
        val resolved = resolveCalendars(calendars, familyNames = emptySet(), birthdayNames = emptySet())
        assertTrue(resolved.familyIds.isEmpty())
        assertTrue(resolved.birthdayIds.isEmpty())
    }

    @Test
    fun `without configuration, birthdays by keyword and family = other visible calendars`() {
        val resolved = resolveCalendars(calendars, familyNames = null, birthdayNames = null)
        assertEquals(setOf(2L), resolved.birthdayIds)
        assertEquals(setOf(1L, 3L), resolved.familyIds)
    }

    @Test
    fun `today events keep timed events of the day and the right all-day ones`() {
        val instances = listOf(
            timed(10, 1, "Dentiste", today.atTime(17, 0), today.atTime(18, 0)),
            timed(11, 1, "Hier", today.minusDays(1).atTime(17, 0), today.minusDays(1).atTime(18, 0)),
            timed(12, 1, "Nuit", today.minusDays(1).atTime(23, 0), today.atTime(1, 0)),
            allDay(13, 1, "Vacances", today),
            allDay(14, 1, "Demain", today.plusDays(1)),
            timed(15, 3, "Autre agenda", today.atTime(9, 0), today.atTime(10, 0)),
            timed(16, 1, "Annulé", today.atTime(9, 0), today.atTime(10, 0)).copy(cancelled = true),
        )
        val events = todayEvents(instances, setOf(1L), today, paris)
        assertEquals(listOf("Nuit", "Vacances", "Dentiste"), events.map { it.title })
        assertTrue(events.single { it.title == "Vacances" }.allDay)
        assertEquals(today.atTime(17, 0), events.single { it.title == "Dentiste" }.start)
    }

    @Test
    fun `birthdays are the all-day event titles of the birthday calendar, as written`() {
        val instances = listOf(
            allDay(20, 2, "Léa", today),
            allDay(21, 2, "Anniversaire de Tom", today),
            allDay(22, 2, "Anniversaire d'Inès", today),
            allDay(23, 2, "Mamie", today.plusDays(1)),
            allDay(24, 1, "Vacances", today),
            timed(25, 2, "Fête", today.atTime(18, 0), today.atTime(20, 0)),
        )
        assertEquals(
            listOf("Léa", "Anniversaire de Tom", "Anniversaire d'Inès"),
            birthdayNames(instances, setOf(2L), today),
        )
    }
}
