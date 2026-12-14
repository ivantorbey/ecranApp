package com.ivantorbey.ecran.ui.dashboard

import com.ivantorbey.ecran.domain.AgendaEvent
import com.ivantorbey.ecran.domain.CurrentWeather
import com.ivantorbey.ecran.domain.DailyWeather
import com.ivantorbey.ecran.domain.DashboardData
import com.ivantorbey.ecran.domain.Departure
import com.ivantorbey.ecran.domain.Direction
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.RainAlert
import com.ivantorbey.ecran.domain.TodayWeather
import com.ivantorbey.ecran.domain.Verse
import java.time.Instant
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Sample data for the Compose previews, built around [now] so every visual state is visible. */
internal object PreviewData {
    fun fakeData(now: LocalDateTime): DashboardData {
        val minute = now.truncatedTo(ChronoUnit.MINUTES)
        val nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        val rainStart = nextHour.plusHours(1).toLocalTime()
        return DashboardData(
            agenda = listOf(
                AgendaEvent(1, "École – Léa", minute.minusHours(3), minute.minusHours(2)),
                AgendaEvent(2, "Dentiste Tom", minute.plusMinutes(25), minute.plusMinutes(70)),
                AgendaEvent(3, "Courses", minute.plusHours(2), minute.plusHours(3)),
            ),
            rain = RainAlert(start = rainStart, end = rainStart.plusHours(2)),
            birthdays = listOf("Anniversaire de Mamie"),
            trainTowardsNice = Departure(
                direction = Direction.TowardsNice,
                destination = "Vintimille",
                baseTime = minute.plusMinutes(7),
                realTime = minute.plusMinutes(7),
            ),
            trainTowardsCannes = Departure(
                direction = Direction.TowardsCannes,
                destination = "Grasse",
                baseTime = minute.plusMinutes(12),
                realTime = minute.plusMinutes(16),
            ),
            weather = TodayWeather(
                current = CurrentWeather(temperature = 14.3, weatherCode = 2, isDay = true),
                daily = DailyWeather(min = 8.7, max = 16.5, weatherCode = 2),
            ),
            seaTemperature = 16.2,
            verse = Verse(
                text = "C'est ici la journée que l'Éternel a faite : " +
                    "qu'elle soit pour nous un sujet d'allégresse et de joie !",
                reference = "Ps 118.24",
            ),
            postIt = PostIt("Penser à sortir les poubelles ce soir", Instant.now()),
            isOffline = false,
        )
    }
}
