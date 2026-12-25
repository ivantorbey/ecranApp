package com.ivantorbey.ecran.kiosk

import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Window-level kiosk behaviour for the dashboard activity. */
object KioskWindow {

    /** Screen always on, shown above the lock screen, drawn edge to edge. */
    fun setUp(activity: Activity) {
        val window = activity.window
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            activity.setShowWhenLocked(true)
            activity.setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        hideSystemBars(activity)
    }

    /** Immersive mode: bars hidden, a swipe shows them briefly. */
    fun hideSystemBars(activity: Activity) {
        val window = activity.window
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    /** Minimum brightness at night, system brightness during the day. */
    fun setNightBrightness(activity: Activity, night: Boolean) {
        val window = activity.window
        val target = if (night) {
            NIGHT_BRIGHTNESS
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        val attributes = window.attributes
        if (attributes.screenBrightness != target) {
            attributes.screenBrightness = target
            window.attributes = attributes
        }
    }

    /** Asks once per launch to exempt the app from battery optimisation (Doze). */
    @SuppressLint("BatteryLife") // Kiosk app installed by APK, not distributed on the Play Store.
    fun requestBatteryExemption(activity: Activity) {
        val power = activity.getSystemService(PowerManager::class.java) ?: return
        if (power.isIgnoringBatteryOptimizations(activity.packageName)) return
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(Uri.parse("package:${activity.packageName}"))
        try {
            activity.startActivity(intent)
        } catch (_: RuntimeException) {
            // Some ROMs do not handle the request screen; the user can do it in the settings.
        }
    }

    /**
     * Asks a single time for "Display over other apps", once the battery request is settled.
     * Without it, Android refuses to bring the dashboard back when another screen covers it
     * (see [ScreenGuardService]).
     */
    fun requestOverlayPermissionOnce(activity: Activity) {
        if (Settings.canDrawOverlays(activity)) return
        // The settings would open unseen behind the lock screen.
        if (activity.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) return
        val power = activity.getSystemService(PowerManager::class.java) ?: return
        if (!power.isIgnoringBatteryOptimizations(activity.packageName)) return
        val prefs = activity.getSharedPreferences("kiosk", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_OVERLAY_ASKED, false)) return
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            .setData(Uri.parse("package:${activity.packageName}"))
        try {
            activity.startActivity(intent)
            prefs.edit().putBoolean(KEY_OVERLAY_ASKED, true).apply()
        } catch (_: RuntimeException) {
            // The user can still grant it in the settings.
        }
    }

    private const val KEY_OVERLAY_ASKED = "overlay_asked"
    private const val NIGHT_BRIGHTNESS = 0.01f
}
