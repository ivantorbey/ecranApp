package com.ivantorbey.ecran.data

import com.ivantorbey.ecran.domain.DashboardData
import kotlinx.coroutines.flow.Flow

/** Source of everything shown on the dashboard. Real sources will replace the fake one step by step. */
interface DashboardRepository {
    val data: Flow<DashboardData>
}
