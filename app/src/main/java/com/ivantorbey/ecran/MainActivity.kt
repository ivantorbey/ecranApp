package com.ivantorbey.ecran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ivantorbey.ecran.ui.dashboard.DashboardRoute
import com.ivantorbey.ecran.ui.theme.EcranTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EcranTheme {
                DashboardRoute()
            }
        }
    }
}
