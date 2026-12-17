package com.ivantorbey.ecran

import android.content.Context
import com.ivantorbey.ecran.data.DemoRepository
import com.ivantorbey.ecran.data.JsonFileStore
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.data.network.HttpClientFactory
import com.ivantorbey.ecran.data.postit.PostItRepository
import com.ivantorbey.ecran.data.trains.TrainRepository
import com.ivantorbey.ecran.data.verse.VerseRepository
import com.ivantorbey.ecran.data.weather.GeocodingApi
import com.ivantorbey.ecran.data.weather.OpenMeteoApi
import com.ivantorbey.ecran.data.weather.OpenMeteoMarineApi
import com.ivantorbey.ecran.data.weather.SeaTemperatureCache
import com.ivantorbey.ecran.data.weather.SeaTemperatureRepository
import com.ivantorbey.ecran.data.weather.WeatherCache
import com.ivantorbey.ecran.data.weather.WeatherRepository
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.map
import java.io.File

/** Manual dependency injection: one instance per process, owned by [EcranApp]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val demoRepository: DemoRepository by lazy { DemoRepository() }
    val calendarRepository: CalendarRepository by lazy { CalendarRepository(appContext) }

    private val httpClient: HttpClient by lazy { HttpClientFactory.create() }
    private val cacheDir: File get() = File(appContext.filesDir, "cache")

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            api = OpenMeteoApi(httpClient),
            cache = JsonFileStore(File(cacheDir, "weather.json"), WeatherCache.serializer()),
            place = settingsRepository.settings.map { it.weatherPlace },
        )
    }
    val geocodingApi: GeocodingApi by lazy { GeocodingApi(httpClient) }
    val seaTemperatureRepository: SeaTemperatureRepository by lazy {
        SeaTemperatureRepository(
            api = OpenMeteoMarineApi(httpClient),
            cache = JsonFileStore(File(cacheDir, "sea.json"), SeaTemperatureCache.serializer()),
        )
    }
    val verseRepository: VerseRepository by lazy { VerseRepository(appContext.assets) }
    val postItRepository: PostItRepository by lazy { PostItRepository(appContext) }
    val trainRepository: TrainRepository by lazy {
        TrainRepository(httpClient, File(appContext.filesDir, "trains"))
    }
}
