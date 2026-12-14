package com.ivantorbey.ecran

import android.content.Context
import com.ivantorbey.ecran.data.DashboardRepository
import com.ivantorbey.ecran.data.FakeDashboardRepository
import com.ivantorbey.ecran.data.SettingsRepository

/** Manual dependency injection: one instance per process, owned by [EcranApp]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val dashboardRepository: DashboardRepository by lazy { FakeDashboardRepository() }
}
