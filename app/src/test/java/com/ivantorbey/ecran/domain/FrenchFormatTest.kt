package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FrenchFormatTest {
    private val nbsp = ' '

    @Test
    fun date() {
        assertEquals("Lundi 14 décembre", FrenchFormat.date(LocalDate.of(2026, 12, 14)))
    }

    @Test
    fun inMinutes() {
        assertEquals("maintenant", FrenchFormat.inMinutes(0))
        assertEquals("dans 7${nbsp}min", FrenchFormat.inMinutes(7))
        assertEquals("dans 2${nbsp}h", FrenchFormat.inMinutes(120))
        assertEquals("dans 1${nbsp}h${nbsp}05", FrenchFormat.inMinutes(65))
    }

    @Test
    fun temperature() {
        assertEquals("16,2${nbsp}°C", FrenchFormat.temperature(16.24))
    }

    @Test
    fun rainChip() {
        val alert = RainAlert(LocalTime.of(17, 0), LocalTime.of(19, 0))
        assertEquals("Pluie vers 17h · parapluie !", FrenchFormat.rainChip(alert, LocalTime.of(9, 0)))
        assertEquals("Pluie jusqu'à 19h · parapluie !", FrenchFormat.rainChip(alert, LocalTime.of(17, 30)))
    }

    @Test
    fun hour() {
        assertEquals("17h", FrenchFormat.hour(LocalTime.of(17, 0)))
        assertEquals("7h30", FrenchFormat.hour(LocalTime.of(7, 30)))
        assertEquals("minuit", FrenchFormat.hour(LocalTime.MIDNIGHT))
    }

    @Test
    fun trainStatus() {
        assertEquals("à l'heure", FrenchFormat.trainStatus(TrainStatus.OnTime))
        assertEquals("+4${nbsp}min", FrenchFormat.trainStatus(TrainStatus.Delayed(4)))
        assertEquals("supprimé", FrenchFormat.trainStatus(TrainStatus.Cancelled))
    }
}
