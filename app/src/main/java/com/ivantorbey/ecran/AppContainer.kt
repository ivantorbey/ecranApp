package com.ivantorbey.ecran

import android.content.Context
import com.ivantorbey.ecran.data.DashboardRepository
import com.ivantorbey.ecran.data.FakeDashboardRepository

/** Manual dependency injection: one instance per process, owned by [EcranApp]. */
class AppContainer(@Suppress("unused") private val context: Context) {
    val dashboardRepository: DashboardRepository by lazy { FakeDashboardRepository() }
}
