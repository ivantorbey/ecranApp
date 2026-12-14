package com.ivantorbey.ecran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import com.ivantorbey.ecran.kiosk.KioskWindow
import com.ivantorbey.ecran.ui.dashboard.DashboardRoute
import com.ivantorbey.ecran.ui.theme.EcranTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KioskWindow.setUp(this)
        if (savedInstanceState == null) KioskWindow.requestBatteryExemption(this)
        // Kiosk: back does nothing, the dashboard is the home screen.
        onBackPressedDispatcher.addCallback(this) { }
        setContent {
            EcranTheme {
                DashboardRoute(
                    onNightModeChanged = { night -> KioskWindow.setNightBrightness(this, night) },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Bars may come back after a dialog or a swipe: hide them again.
        if (hasFocus) KioskWindow.hideSystemBars(this)
    }
}
