package com.ivantorbey.ecran.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherTest {
    @Test
    fun `WMO codes map to weather kinds`() {
        assertEquals(WeatherKind.Clear, weatherKind(0))
        assertEquals(WeatherKind.PartlyCloudy, weatherKind(2))
        assertEquals(WeatherKind.Cloudy, weatherKind(3))
        assertEquals(WeatherKind.Fog, weatherKind(45))
        assertEquals(WeatherKind.Drizzle, weatherKind(53))
        assertEquals(WeatherKind.Rain, weatherKind(63))
        assertEquals(WeatherKind.Snow, weatherKind(73))
        assertEquals(WeatherKind.Showers, weatherKind(81))
        assertEquals(WeatherKind.Snow, weatherKind(85))
        assertEquals(WeatherKind.Storm, weatherKind(95))
        assertEquals(WeatherKind.Cloudy, weatherKind(-1))
    }

    @Test
    fun `labels are in French and depend on day or night for clear sky`() {
        assertEquals("Ensoleillé", WeatherKind.Clear.label(isDay = true))
        assertEquals("Ciel dégagé", WeatherKind.Clear.label(isDay = false))
        assertEquals("Nuageux", WeatherKind.Cloudy.label())
    }

    @Test
    fun `degrees are rounded with a typographic minus`() {
        assertEquals("11°", FrenchFormat.degrees(11.4))
        assertEquals("17°", FrenchFormat.degrees(16.5))
        assertEquals("−2°", FrenchFormat.degrees(-2.3))
        assertEquals("0°", FrenchFormat.degrees(-0.2))
    }
}
