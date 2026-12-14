package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class RainDetectionTest {
    private val day = LocalDateTime.of(2026, 12, 14, 0, 0)
    private fun at(h: Int, m: Int = 0) = day.withHour(h).withMinute(m)

    /** 24 hours of forecast; [rainyHours] get 1 mm, the others 0 mm / 0 %. */
    private fun forecast(vararg rainyHours: Int) = (0..23).map { h ->
        HourlyRain(day.withHour(h), if (h in rainyHours) 1.0 else 0.0, 0)
    }

    private fun alert(startH: Int, endH: Int) = RainAlert(LocalTime.of(startH, 0), LocalTime.of(endH % 24, 0))

    @Test
    fun `no rain gives no alert`() {
        assertNull(findRainAlert(forecast(), at(8)))
    }

    @Test
    fun `rain that is over gives no alert`() {
        assertNull(findRainAlert(forecast(6, 7, 8), at(9, 0)))
    }

    @Test
    fun `upcoming block of consecutive hours`() {
        assertEquals(alert(17, 19), findRainAlert(forecast(17, 18), at(9)))
    }

    @Test
    fun `only the first remaining block is reported`() {
        assertEquals(alert(11, 13), findRainAlert(forecast(11, 12, 16, 17, 18), at(9)))
    }

    @Test
    fun `a past block is skipped for the next one`() {
        assertEquals(alert(16, 19), findRainAlert(forecast(6, 7, 16, 17, 18), at(10)))
    }

    @Test
    fun `current hour counts while it is not over`() {
        assertEquals(alert(14, 16), findRainAlert(forecast(12, 13, 14, 15), at(14, 40)))
    }

    @Test
    fun `block running until midnight ends at 00h00`() {
        assertEquals(alert(22, 24), findRainAlert(forecast(22, 23), at(20)))
    }

    @Test
    fun `hours of another day are ignored`() {
        val yesterday = forecast(17, 18).map { it.copy(time = it.time.minusDays(1)) }
        assertNull(findRainAlert(yesterday, at(9)))
    }

    @Test
    fun `thresholds on precipitation and probability`() {
        fun hour(mm: Double?, pct: Int?) = HourlyRain(at(12), mm, pct)
        assertEquals(false, hour(0.19, 59).isRainy())
        assertEquals(true, hour(0.2, 0).isRainy())
        assertEquals(true, hour(0.0, 60).isRainy())
        assertEquals(false, hour(null, null).isRainy())
    }

    @Test
    fun `probability alone can trigger the alert`() {
        val hours = (0..23).map { h -> HourlyRain(day.withHour(h), 0.0, if (h == 15) 70 else 10) }
        assertEquals(alert(15, 16), findRainAlert(hours, at(9)))
    }

    @Test
    fun `test rain covers the next two hours`() {
        assertEquals(alert(15, 17), demoRainAlert(at(14, 20)))
        assertEquals("late evening: current hour until midnight", alert(22, 24), demoRainAlert(at(22, 40)))
    }
}
