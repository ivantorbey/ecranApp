package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.data.network.HttpClientFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeaTemperatureRepositoryTest {
    private var body = """
        {"latitude":43.541664,"longitude":7.1250153,"timezone":"Europe/Paris",
         "current":{"time":"2026-12-14T22:45","interval":900,"sea_surface_temperature":16.5}}
    """.trimIndent()
    private var fail = false

    private val engine = MockEngine { request ->
        assertEquals("marine-api.open-meteo.com", request.url.host)
        assertEquals("sea_surface_temperature", request.url.parameters["current"])
        if (fail) respondError(HttpStatusCode.InternalServerError)
        else respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    }
    private val repository = SeaTemperatureRepository(OpenMeteoMarineApi(HttpClientFactory.create(engine)))

    @Test
    fun `reads the sea surface temperature`() = runTest {
        assertTrue(repository.refresh())
        assertEquals(16.5, repository.current.value!!.celsius, 0.0)
    }

    @Test
    fun `no value means nothing to show`() = runTest {
        body = """{"current":{"time":"2026-12-14T22:45","sea_surface_temperature":null}}"""
        assertTrue(repository.refresh())
        assertNull(repository.current.value)
    }

    @Test
    fun `a failed refresh keeps the last value`() = runTest {
        repository.refresh()
        fail = true
        assertFalse(repository.refresh())
        assertEquals(16.5, repository.current.value!!.celsius, 0.0)
    }
}
