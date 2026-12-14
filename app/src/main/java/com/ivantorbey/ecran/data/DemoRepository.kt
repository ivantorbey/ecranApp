package com.ivantorbey.ecran.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** What the "test" buttons of the settings turn on, and until when. */
data class DemoState(
    val rainUntil: Instant? = null,
    val birthdayUntil: Instant? = null,
) {
    fun rainActive(now: Instant) = rainUntil?.isAfter(now) == true
    fun birthdayActive(now: Instant) = birthdayUntil?.isAfter(now) == true
}

/** "Tester la pluie" / "Tester un anniversaire": fake data shown for a few minutes, in memory only. */
class DemoRepository(private val clock: Clock = Clock.systemUTC()) {
    private val state = MutableStateFlow(DemoState())
    val demo: StateFlow<DemoState> = state

    fun showRain() = state.update { it.copy(rainUntil = clock.instant().plus(DURATION)) }
    fun showBirthday() = state.update { it.copy(birthdayUntil = clock.instant().plus(DURATION)) }
    fun stop() = state.update { DemoState() }

    companion object {
        val DURATION: Duration = Duration.ofMinutes(5)
        const val BIRTHDAY_TITLE = "Test anniversaire"
    }
}
