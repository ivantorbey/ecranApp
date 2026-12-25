package com.ivantorbey.ecran.domain

/**
 * Delay before turning the screen back on. Quick at first; after [maxQuickWakes] within
 * [windowMillis], waits [slowMillis] so that the app never fights the system in a tight
 * on/off loop (e.g. when the device is locked again right after each wake-up).
 */
class WakeBackoff(
    private val quickMillis: Long = 1_000,
    private val slowMillis: Long = 60_000,
    private val windowMillis: Long = 60_000,
    private val maxQuickWakes: Int = 3,
) {
    private val quickWakes = ArrayDeque<Long>()

    /** [now] comes from a monotonic clock, in milliseconds. */
    fun nextDelay(now: Long): Long {
        while (quickWakes.isNotEmpty() && now - quickWakes.first() >= windowMillis) quickWakes.removeFirst()
        if (quickWakes.size >= maxQuickWakes) return slowMillis
        quickWakes.addLast(now)
        return quickMillis
    }
}
