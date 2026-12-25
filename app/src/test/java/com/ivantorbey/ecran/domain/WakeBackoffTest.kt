package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WakeBackoffTest {
    private val backoff = WakeBackoff()

    @Test
    fun `first wake-ups are quick then slow down`() {
        assertEquals(listOf(1_000L, 1_000L, 1_000L, 60_000L), listOf(0L, 5_000L, 10_000L, 15_000L).map(backoff::nextDelay))
    }

    @Test
    fun `quick again once the burst is over`() {
        listOf(0L, 5_000L, 10_000L, 15_000L).forEach(backoff::nextDelay)
        assertEquals(1_000L, backoff.nextDelay(75_000L))
    }

    @Test
    fun `isolated screen-offs are always quick`() {
        repeat(10) { assertEquals(1_000L, backoff.nextDelay(it * 60_000L)) }
    }
}
