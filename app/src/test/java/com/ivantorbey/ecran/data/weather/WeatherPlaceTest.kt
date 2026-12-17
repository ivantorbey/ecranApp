package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.data.JsonFileStore
import com.ivantorbey.ecran.data.network.HttpClientFactory
import com.ivantorbey.ecran.domain.Place
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WeatherPlaceTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val annecy = Place("Annecy", 45.9, 6.12, "Haute-Savoie, France")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requested = mutableListOf<String?>()
    private var fail = false

    /** Answers 20° for Annecy and 10° anywhere else. */
    private val engine = MockEngine { request ->
        val latitude = request.url.parameters["latitude"]
        requested += latitude
        val celsius = if (latitude == "45.9") 20.0 else 10.0
        if (fail) respondError(HttpStatusCode.ServiceUnavailable)
        else respond(
            """{"hourly":{"time":[]},"current":{"temperature_2m":$celsius,"weather_code":0,"is_day":1}}""",
            HttpStatusCode.OK,
            json,
        )
    }
    private val api = OpenMeteoApi(HttpClientFactory.create(engine))

    @Test
    fun `changing the town fetches it at once`() = runTest {
        val place = MutableStateFlow(Place.GolfeJuan)
        val repository = WeatherRepository(api, place = place)
        assertEquals(10.0, repository.forecast.first { it != null }!!.current!!.temperature, 0.0)

        place.value = annecy
        val forecast = repository.forecast.first { it != null }!!
        assertEquals(annecy, forecast.place)
        assertEquals(20.0, forecast.current!!.temperature, 0.0)
        assertEquals(listOf<String?>("43.57", "45.9"), requested)
    }

    @Test
    fun `offline, the weather of the previous town is not shown for the new one`() = runTest {
        val repository = WeatherRepository(api)
        repository.refresh(Place.GolfeJuan)
        fail = true
        repository.refresh(annecy)
        val forecast = repository.current.value!!
        assertEquals(annecy, forecast.place)
        assertNull(forecast.current)
        assertTrue(forecast.isStale)
    }

    @Test
    fun `the town is kept in the offline cache, Golfe-Juan for older files`() = runTest {
        val file = File(temp.root, "weather.json")
        val store = JsonFileStore(file, WeatherCache.serializer())
        WeatherRepository(api, cache = store).refresh(annecy)
        assertEquals(annecy, store.read()!!.toDomain().place)

        file.writeText("""{"fetchedAt":0}""")
        assertEquals(Place.GolfeJuan, store.read()!!.toDomain().place)
    }

    @Test
    fun `town search reads names and details`() = runTest {
        var body = """{"results":[
            {"id":1,"name":"Annecy","latitude":45.9,"longitude":6.12,"country":"France",
             "admin1":"Auvergne-Rhône-Alpes","admin2":"Haute-Savoie"},
            {"id":2,"name":"Monaco","latitude":43.7,"longitude":7.4,"country":"Monaco"}]}"""
        val geocoding = GeocodingApi(HttpClientFactory.create(MockEngine { respond(body, HttpStatusCode.OK, json) }))
        val places = geocoding.search("a")
        assertEquals(annecy, places[0])
        assertEquals("Monaco", places[1].details)

        body = """{"generationtime_ms":0.2}"""
        assertTrue(geocoding.search("zzqqxx").isEmpty())
    }
}
