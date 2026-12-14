package com.ivantorbey.ecran

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.ivantorbey.ecran.kiosk.KioskWindow
import com.ivantorbey.ecran.ui.dashboard.DashboardRoute
import com.ivantorbey.ecran.ui.theme.EcranTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as EcranApp).container

    private val calendarPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) container.calendarRepository.refresh()
        // Then the second first-launch request.
        KioskWindow.requestBatteryExemption(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KioskWindow.setUp(this)
        if (savedInstanceState == null) {
            if (container.calendarRepository.hasPermission()) {
                KioskWindow.requestBatteryExemption(this)
            } else {
                calendarPermission.launch(Manifest.permission.READ_CALENDAR)
            }
        }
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

    override fun onResume() {
        super.onResume()
        // The permission may have been granted from the system settings meanwhile.
        container.calendarRepository.refresh()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Bars may come back after a dialog or a swipe: hide them again.
        if (hasFocus) KioskWindow.hideSystemBars(this)
    }
}
