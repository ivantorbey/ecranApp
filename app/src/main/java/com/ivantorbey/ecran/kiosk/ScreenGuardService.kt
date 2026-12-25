package com.ivantorbey.ecran.kiosk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ivantorbey.ecran.MainActivity
import com.ivantorbey.ecran.R
import com.ivantorbey.ecran.domain.WakeBackoff

/**
 * Turns the screen back on, with the dashboard, whenever the system switches it off.
 *
 * FLAG_KEEP_SCREEN_ON only prevents the inactivity timeout, and only while the dashboard is
 * visible. It does nothing when the device is locked on purpose, as Family Link does when
 * downtime starts. The device stays locked: the dashboard is only shown above the lock screen,
 * and if Family Link does not allow this app, the system still refuses to open it.
 */
class ScreenGuardService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val backoff = WakeBackoff()
    private val power by lazy { getSystemService(PowerManager::class.java) }

    /** Keeps the CPU running between the screen-off and the wake-up. */
    private val cpuLock by lazy {
        power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ecran:guard").apply { setReferenceCounted(false) }
    }

    @Suppress("DEPRECATION") // No replacement works from a service when the activity is stopped.
    private val screenLock by lazy {
        power.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "ecran:wake",
        ).apply { setReferenceCounted(false) }
    }

    private val wake = Runnable { wakeScreen() }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> scheduleWake(quickDelay())
                Intent.ACTION_SCREEN_ON -> cancelWake()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        // Started or restarted by the system while the screen was already off.
        if (!power.isInteractive) scheduleWake(quickDelay())
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        cancelWake()
        if (screenLock.isHeld) screenLock.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun quickDelay(): Long = backoff.nextDelay(SystemClock.elapsedRealtime())

    private fun scheduleWake(delay: Long) {
        cpuLock.acquire(delay + CPU_MARGIN_MILLIS)
        handler.removeCallbacks(wake)
        handler.postDelayed(wake, delay)
    }

    private fun cancelWake() {
        handler.removeCallbacks(wake)
        if (cpuLock.isHeld) cpuLock.release()
    }

    private fun wakeScreen() {
        if (power.isInteractive) return cancelWake()
        // Try again later if the screen does not come on (ACTION_SCREEN_ON cancels this).
        scheduleWake(RETRY_MILLIS)
        // Long enough for the dashboard to show up; its FLAG_KEEP_SCREEN_ON then takes over.
        screenLock.acquire(SCREEN_LOCK_MILLIS)
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not bring the dashboard back", e)
        }
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Écran toujours allumé", NotificationManager.IMPORTANCE_MIN),
        )
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("L'écran reste allumé")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "ScreenGuardService"
        private const val CHANNEL_ID = "screen_guard"
        private const val NOTIFICATION_ID = 1
        private const val SCREEN_LOCK_MILLIS = 10_000L
        private const val RETRY_MILLIS = 60_000L
        private const val CPU_MARGIN_MILLIS = 5_000L

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, ScreenGuardService::class.java))
            } catch (e: RuntimeException) {
                Log.w(TAG, "Could not start the screen guard", e)
            }
        }
    }
}
