package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryTest {
    @Test
    fun `percentage comes from level and scale`() {
        assertEquals(BatteryState(82, charging = false), BatteryState.fromBroadcast(82, 100, plugged = 0))
        assertEquals(50, BatteryState.fromBroadcast(128, 256, plugged = 0)?.percent)
        assertEquals(100, BatteryState.fromBroadcast(120, 100, plugged = 0)?.percent)
    }

    @Test
    fun `any power source means charging`() {
        assertTrue(BatteryState.fromBroadcast(40, 100, plugged = 1)!!.charging) // AC
        assertTrue(BatteryState.fromBroadcast(40, 100, plugged = 2)!!.charging) // USB
        assertFalse(BatteryState.fromBroadcast(40, 100, plugged = 0)!!.charging)
    }

    @Test
    fun `missing values give no battery`() {
        assertNull(BatteryState.fromBroadcast(-1, 100, plugged = 0))
        assertNull(BatteryState.fromBroadcast(50, 0, plugged = 0))
        assertNull(BatteryState.fromBroadcast(50, -1, plugged = 0))
    }

    @Test
    fun `low only when not charging`() {
        assertTrue(BatteryState(20, charging = false).isLow)
        assertFalse(BatteryState(21, charging = false).isLow)
        assertFalse(BatteryState(5, charging = true).isLow)
    }

    @Test
    fun `percent is formatted the French way`() {
        assertEquals("82\u00A0%", FrenchFormat.percent(82))
    }
}
