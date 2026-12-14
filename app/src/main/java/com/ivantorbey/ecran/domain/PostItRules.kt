package com.ivantorbey.ecran.domain

import java.time.Duration
import java.time.Instant

/** Family post-it: one short message, shown until it expires or is cleared. */
object PostItRules {
    const val MAX_LENGTH = 80
    val DEFAULT_LIFETIME: Duration = Duration.ofHours(24)

    /** Durations offered in the settings. */
    val LIFETIME_CHOICES: List<Duration> = listOf(
        Duration.ofHours(12),
        Duration.ofHours(24),
        Duration.ofHours(48),
        Duration.ofDays(7),
    )

    /** Trims, collapses line breaks and caps the length. */
    fun normalize(message: String): String =
        message.replace(Regex("""\s+"""), " ").trim().take(MAX_LENGTH)

    fun expiresAt(postIt: PostIt, lifetime: Duration): Instant = postIt.createdAt.plus(lifetime)

    /**
     * The single post-it to show: among the local message and the calendar ones, the most
     * recent that has started and not expired.
     */
    fun current(local: PostIt?, fromCalendar: List<PostIt>, lifetime: Duration, now: Instant): PostIt? =
        (listOfNotNull(local) + fromCalendar)
            .filter { !it.createdAt.isAfter(now) }
            .mapNotNull { visible(it, lifetime, now) }
            .maxByOrNull { it.createdAt }

    /** The post-it to show at [now], or null (none, empty or expired). */
    fun visible(postIt: PostIt?, lifetime: Duration, now: Instant): PostIt? =
        postIt?.takeIf { it.message.isNotBlank() && now.isBefore(expiresAt(it, lifetime)) }
}
