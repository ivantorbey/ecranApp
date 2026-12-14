package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.data.network.HttpClientFactory
import com.ivantorbey.ecran.domain.CurrentWeather
import com.ivantorbey.ecran.domain.DailyWeather
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class WeatherRepositoryTest {
    private val sample = """
        {"latitude":43.57,"longitude":7.07,"timezone":"Europe/Paris",
         "hourly_units":{"time":"iso8601","precipitation":"mm","precipitation_probability":"%"},
         "hourly":{"time":["2026-12-14T16:00","2026-12-14T17:00","2026-12-14T18:00"],
                   "precipitation":[0.00,0.40,null],
                   "precipitation_probability":[10,80,65]},
         "current":{"time":"2026-12-14T16:00","interval":900,"temperature_2m":11.4,"weather_code":3,"is_day":0},
         "daily":{"time":["2026-12-14"],"temperature_2m_max":[16.5],"temperature_2m_min":[8.7],"weather_code":[61]}}
    """.trimIndent()

    private var fail = false
    private val engine = MockEngine { request ->
        assertEquals("api.open-meteo.com", request.url.host)
        assertEquals("precipitation,precipitation_probability", request.url.parameters["hourly"])
        if (fail) {
            respondError(HttpStatusCode.ServiceUnavailable)
        } else {
            respond(sample, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
    }
    private val repository = WeatherRepository(OpenMeteoApi(HttpClientFactory.create(engine)))

    @Test
    fun `parses the hourly forecast`() = runTest {
        assertTrue(repository.refresh())
        val hours = repository.current.value!!.hours
        assertEquals(3, hours.size)
        assertEquals(LocalDateTime.of(2026, 12, 14, 17, 0), hours[1].time)
        assertEquals(0.4, hours[1].precipitationMm!!, 0.0)
        assertEquals(80, hours[1].probabilityPercent)
        assertEquals(null, hours[2].precipitationMm)
        assertFalse(repository.current.value!!.isStale)
    }

    @Test
    fun `parses current weather and today's range`() = runTest {
        repository.refresh()
        val forecast = repository.current.value!!
        assertEquals(CurrentWeather(11.4, 3, isDay = false), forecast.current)
        assertEquals(DailyWeather(min = 8.7, max = 16.5, weatherCode = 61), forecast.daily)
    }

    @Test
    fun `keeps the last data and flags it stale when a refresh fails`() = runTest {
        repository.refresh()
        fail = true
        assertFalse(repository.refresh())
        val forecast = repository.current.value!!
        assertEquals(3, forecast.hours.size)
        assertTrue(forecast.isStale)
    }

    @Test
    fun `a first failed refresh is reported as stale with no hours`() = runTest {
        fail = true
        assertFalse(repository.refresh())
        val forecast = repository.current.value!!
        assertTrue(forecast.hours.isEmpty())
        assertTrue(forecast.isStale)
    }
}
