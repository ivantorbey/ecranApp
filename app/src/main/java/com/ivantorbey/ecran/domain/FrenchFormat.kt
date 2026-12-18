package com.ivantorbey.ecran.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** French UI strings. Pure functions so they can be unit-tested. */
object FrenchFormat {
    private val french: Locale = Locale.FRENCH
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", french)
    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", french)
    private const val NBSP = ' '

    /** "21:05" */
    fun time(time: LocalTime): String = time.format(timeFormatter)

    fun time(dateTime: LocalDateTime): String = dateTime.format(timeFormatter)

    /** "Lundi 14 décembre" */
    fun date(date: LocalDate): String =
        date.format(dateFormatter).replaceFirstChar { it.titlecase(french) }

    /** "17h", "17h30" when not on the hour, "minuit" at 00:00. */
    fun hour(time: LocalTime): String = when {
        time == LocalTime.MIDNIGHT -> "minuit"
        time.minute == 0 -> "${time.hour}h"
        else -> "${time.hour}h%02d".format(time.minute)
    }

    /** "dans 5 min", "dans 1 h", "dans 1 h 05", "maintenant". */
    fun inMinutes(minutes: Long): String = when {
        minutes <= 0 -> "maintenant"
        minutes < 60 -> "dans $minutes${NBSP}min"
        minutes % 60 == 0L -> "dans ${minutes / 60}${NBSP}h"
        else -> "dans ${minutes / 60}${NBSP}h${NBSP}%02d".format(minutes % 60)
    }

    /** "16,2 °C" */
    fun temperature(celsius: Double): String =
        String.format(french, "%.1f", celsius) + "${NBSP}°C"

    /** "82 %" */
    fun percent(value: Int): String = "$value$NBSP%"

    /** "11°", "-2°" (rounded, typographic minus). */
    fun degrees(celsius: Double): String {
        val rounded = Math.round(celsius).toInt()
        return if (rounded < 0) "\u2212${-rounded}°" else "$rounded°"
    }

    /** Chip shown under the date. */
    fun rainChip(alert: RainAlert, now: LocalTime): String =
        if (alert.start.isAfter(now)) {
            "Pluie vers ${hour(alert.start)} · parapluie !"
        } else {
            "Pluie jusqu'à ${hour(alert.end)} · parapluie !"
        }

    /** Agenda row title for the rain block. */
    fun rainLine(alert: RainAlert): String = "Pluie jusqu'à ${hour(alert.end)}"

    fun trainStatus(status: TrainStatus): String = when (status) {
        TrainStatus.OnTime -> "à l'heure"
        is TrainStatus.Delayed -> "+${status.minutes}${NBSP}min"
        TrainStatus.Cancelled -> "supprimé"
        TrainStatus.Scheduled -> "prévu"
    }

    fun direction(direction: Direction): String = when (direction) {
        Direction.TowardsNice -> "vers Nice"
        Direction.TowardsCannes -> "vers Cannes"
    }
}
