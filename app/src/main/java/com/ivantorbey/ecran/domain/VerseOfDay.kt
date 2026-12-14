package com.ivantorbey.ecran.domain

import java.time.LocalDate
import kotlin.random.Random

/**
 * Verse of the day: the verses are shuffled once in a fixed order (constant seed), then day N
 * of the calendar takes element N of that order. The choice is therefore stable during the day,
 * always different the next day, and no verse comes back before all the others were shown.
 */
class VerseOfDay(private val count: Int, seed: Int = SEED) {
    private val order: IntArray = IntArray(count) { it }.also { it.shuffle(Random(seed)) }

    fun indexFor(date: LocalDate): Int {
        require(count > 0) { "No verse" }
        return order[Math.floorMod(date.toEpochDay(), count.toLong()).toInt()]
    }

    companion object {
        const val SEED = 1910
    }
}
