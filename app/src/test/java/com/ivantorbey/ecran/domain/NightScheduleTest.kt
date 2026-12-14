package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class NightScheduleTest {
    private fun t(h: Int, m: Int = 0) = LocalTime.of(h, m)

    @Test
    fun `default schedule crosses midnight`() {
        val schedule = NightSchedule() // 23:00 -> 06:30
        assertFalse(schedule.isNight(t(22, 59)))
        assertTrue(schedule.isNight(t(23, 0)))
        assertTrue(schedule.isNight(t(0, 0)))
        assertTrue(schedule.isNight(t(3, 15)))
        assertTrue(schedule.isNight(t(6, 29)))
        assertFalse(schedule.isNight(t(6, 30)))
        assertFalse(schedule.isNight(t(12, 0)))
    }

    @Test
    fun `schedule within the same day`() {
        val schedule = NightSchedule(start = t(0, 30), end = t(7, 0))
        assertFalse(schedule.isNight(t(23, 59)))
        assertFalse(schedule.isNight(t(0, 29)))
        assertTrue(schedule.isNight(t(0, 30)))
        assertTrue(schedule.isNight(t(6, 59)))
        assertFalse(schedule.isNight(t(7, 0)))
    }

    @Test
    fun `equal start and end disables night mode`() {
        val schedule = NightSchedule(start = t(23), end = t(23))
        assertFalse(schedule.isNight(t(23)))
        assertFalse(schedule.isNight(t(3)))
    }

    @Test
    fun `clock shift is stable for 10 minutes then moves`() {
        val base = LocalDateTime.of(2026, 12, 15, 2, 10)
        val shift = nightClockShift(base)
        assertEquals(shift, nightClockShift(base.plusMinutes(9)))
        assertNotEquals(shift, nightClockShift(base.plusMinutes(10)))
    }

    @Test
    fun `clock shift stays within the amplitude`() {
        var time = LocalDateTime.of(2026, 12, 15, 23, 0)
        repeat(50) {
            val shift = nightClockShift(time, amplitude = 0.6f)
            assertTrue(shift.x in -0.6f..0.6f && shift.y in -0.6f..0.6f)
            time = time.plusMinutes(10)
        }
    }
}
