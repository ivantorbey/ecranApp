package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class PostItRulesTest {
    private val written = Instant.parse("2026-12-14T18:00:00Z")
    private val postIt = PostIt("Penser à sortir les poubelles", written)
    private val day = Duration.ofHours(24)

    @Test
    fun `shown until it expires`() {
        assertNotNull(PostItRules.visible(postIt, day, written))
        assertNotNull(PostItRules.visible(postIt, day, written.plus(Duration.ofHours(23)).plusSeconds(3599)))
        assertNull(PostItRules.visible(postIt, day, written.plus(day)))
    }

    @Test
    fun `the lifetime is configurable`() {
        val twoDays = Duration.ofHours(48)
        assertNotNull(PostItRules.visible(postIt, twoDays, written.plus(Duration.ofHours(30))))
        assertNull(PostItRules.visible(postIt, Duration.ofHours(12), written.plus(Duration.ofHours(13))))
        assertEquals(written.plus(twoDays), PostItRules.expiresAt(postIt, twoDays))
    }

    @Test
    fun `no post-it or an empty one shows nothing`() {
        assertNull(PostItRules.visible(null, day, written))
        assertNull(PostItRules.visible(postIt.copy(message = "  "), day, written))
    }

    @Test
    fun `messages are trimmed, kept on one line and capped at 80 characters`() {
        assertEquals("Courses : pain, lait", PostItRules.normalize("  Courses :\npain,   lait  "))
        val long = "a".repeat(120)
        assertEquals(PostItRules.MAX_LENGTH, PostItRules.normalize(long).length)
        assertEquals("", PostItRules.normalize("   "))
    }

    @Test
    fun `the most recent started post-it wins, local or from the calendar`() {
        val calendarOlder = PostIt("Agenda d'hier soir", written.minus(Duration.ofHours(2)))
        val calendarNewer = PostIt("Agenda récent", written.plus(Duration.ofHours(1)))
        val future = PostIt("Pas encore", written.plus(Duration.ofHours(5)))
        val now = written.plus(Duration.ofHours(2))

        assertEquals(calendarNewer, PostItRules.current(postIt, listOf(calendarOlder, calendarNewer, future), day, now))
        assertEquals(postIt, PostItRules.current(postIt, listOf(calendarOlder, future), day, now))
        assertEquals(calendarOlder, PostItRules.current(null, listOf(calendarOlder), day, now))
        assertNull(PostItRules.current(null, listOf(future), day, now))
    }

    @Test
    fun `an expired local message lets a calendar post-it show`() {
        val calendar = PostIt("Agenda", written.plus(Duration.ofHours(1)))
        val now = written.plus(Duration.ofMinutes(24 * 60 + 30))
        assertEquals(calendar, PostItRules.current(postIt, listOf(calendar), day, now))
    }
}
