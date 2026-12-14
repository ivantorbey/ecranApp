package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VerseOfDayTest {
    private val chooser = VerseOfDay(count = 1633)
    private val day = LocalDate.of(2026, 12, 14)

    @Test
    fun `the verse is stable during the day`() {
        assertEquals(chooser.indexFor(day), chooser.indexFor(day))
        assertEquals(chooser.indexFor(day), VerseOfDay(count = 1633).indexFor(day))
    }

    @Test
    fun `the verse changes the next day`() {
        var date = day
        repeat(3 * 365) {
            assertNotEquals("$date", chooser.indexFor(date), chooser.indexFor(date.plusDays(1)))
            date = date.plusDays(1)
        }
    }

    @Test
    fun `no verse comes back before all were shown`() {
        val small = VerseOfDay(count = 50)
        val seen = (0L until 50L).map { small.indexFor(day.plusDays(it)) }.toSet()
        assertEquals(50, seen.size)
        assertTrue(seen.all { it in 0 until 50 })
        assertEquals(small.indexFor(day), small.indexFor(day.plusDays(50)))
    }

    @Test
    fun `dates before 1970 work too`() {
        assertTrue(chooser.indexFor(LocalDate.of(1960, 1, 1)) in 0 until 1633)
    }
}
