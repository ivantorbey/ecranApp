package com.ivantorbey.ecran.data.weather

import com.ivantorbey.ecran.domain.Place
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable

/** Open-Meteo geocoding (free, no key): finds towns by name, anywhere in the world. */
class GeocodingApi(
    private val client: HttpClient,
    private val baseUrl: String = "https://geocoding-api.open-meteo.com/v1/search",
) {
    /** Best matches first; empty when nothing matches. */
    suspend fun search(name: String): List<Place> {
        val response: GeocodingResponse = client.get(baseUrl) {
            parameter("name", name)
            parameter("count", MAX_RESULTS)
            parameter("language", "fr")
            parameter("format", "json")
        }.body()
        return response.results.map { it.toDomain() }
    }

    private companion object {
        const val MAX_RESULTS = 6
    }
}

/** "results" is absent when nothing matches. */
@Serializable
internal data class GeocodingResponse(val results: List<Result> = emptyList()) {
    @Serializable
    data class Result(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val country: String? = null,
        val admin1: String? = null,
        val admin2: String? = null,
    ) {
        fun toDomain() = Place(
            name = name,
            latitude = latitude,
            longitude = longitude,
            details = listOfNotNull(admin2 ?: admin1, country).joinToString(", "),
        )
    }
}
