package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.data.JsonFileStore
import com.ivantorbey.ecran.data.network.HttpClientFactory
import com.ivantorbey.ecran.domain.CurrentWeather
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime

class OfflineCacheTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val forecastJson = """
        {"hourly":{"time":["2026-12-14T17:00"],"precipitation":[0.4],"precipitation_probability":[80]},
         "current":{"temperature_2m":11.4,"weather_code":3,"is_day":0},
         "daily":{"temperature_2m_max":[16.5],"temperature_2m_min":[8.7],"weather_code":[3]}}
    """.trimIndent()

    private fun engine(online: Boolean, body: String) = MockEngine {
        if (online) respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        else respondError(HttpStatusCode.ServiceUnavailable)
    }

    @Test
    fun `weather survives a restart without network`() = runTest {
        val file = File(temp.root, "weather.json")
        val online = WeatherRepository(
            OpenMeteoApi(HttpClientFactory.create(engine(true, forecastJson))),
            cache = JsonFileStore(file, WeatherCache.serializer()),
        )
        online.refresh()

        val restarted = WeatherRepository(
            OpenMeteoApi(HttpClientFactory.create(engine(false, ""))),
            cache = JsonFileStore(file, WeatherCache.serializer()),
        )
        val cached = restarted.current.value!!
        assertEquals(CurrentWeather(11.4, 3, isDay = false), cached.current)
        assertEquals(LocalDateTime.of(2026, 12, 14, 17, 0), cached.hours.single().time)
        restarted.refresh()
        assertEquals("kept and flagged stale", true, restarted.current.value!!.isStale)
    }

    @Test
    fun `sea temperature survives a restart without network`() = runTest {
        val file = File(temp.root, "sea.json")
        SeaTemperatureRepository(
            OpenMeteoMarineApi(HttpClientFactory.create(engine(true, """{"current":{"sea_surface_temperature":16.5}}"""))),
            cache = JsonFileStore(file, SeaTemperatureCache.serializer()),
        ).refresh()

        val restarted = SeaTemperatureRepository(
            OpenMeteoMarineApi(HttpClientFactory.create(engine(false, ""))),
            cache = JsonFileStore(file, SeaTemperatureCache.serializer()),
        )
        assertEquals(16.5, restarted.current.value!!.celsius, 0.0)
    }

    @Test
    fun `a corrupt cache file is ignored`() {
        val file = File(temp.root, "broken.json").apply { writeText("{not json") }
        assertNull(JsonFileStore(file, SeaTemperatureCache.serializer()).read())
    }
}
