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
}
