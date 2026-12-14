package com.ivantorbey.ecran

import android.content.Context
import com.ivantorbey.ecran.data.DashboardRepository
import com.ivantorbey.ecran.data.FakeDashboardRepository
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.data.network.HttpClientFactory
import com.ivantorbey.ecran.data.postit.PostItRepository
import com.ivantorbey.ecran.data.trains.TrainRepository
import com.ivantorbey.ecran.data.verse.VerseRepository
import com.ivantorbey.ecran.data.weather.OpenMeteoApi
import com.ivantorbey.ecran.data.weather.OpenMeteoMarineApi
import com.ivantorbey.ecran.data.weather.SeaTemperatureRepository
import com.ivantorbey.ecran.data.weather.WeatherRepository
import io.ktor.client.HttpClient
import java.io.File

/** Manual dependency injection: one instance per process, owned by [EcranApp]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val dashboardRepository: DashboardRepository by lazy { FakeDashboardRepository() }
    val calendarRepository: CalendarRepository by lazy { CalendarRepository(appContext) }

    private val httpClient: HttpClient by lazy { HttpClientFactory.create() }
    val weatherRepository: WeatherRepository by lazy { WeatherRepository(OpenMeteoApi(httpClient)) }
    val seaTemperatureRepository: SeaTemperatureRepository by lazy {
        SeaTemperatureRepository(OpenMeteoMarineApi(httpClient))
    }
    val verseRepository: VerseRepository by lazy { VerseRepository(appContext.assets) }
    val postItRepository: PostItRepository by lazy { PostItRepository(appContext) }
    val trainRepository: TrainRepository by lazy {
        TrainRepository(httpClient, File(appContext.filesDir, "trains"))
    }
}
