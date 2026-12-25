package com.ivantorbey.ecran.kiosk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ivantorbey.ecran.MainActivity

/**
 * Starts the dashboard after a reboot or an APK update.
 *
 * Since Android 10 the system blocks activity starts from the background. This works
 * when the app is the default launcher (HOME) — then Android opens it anyway — or, on
 * Android 10-14 only, when "Display over other apps" is granted. See README.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                ScreenGuardService.start(context)
                val launch = Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                try {
                    context.startActivity(launch)
                } catch (e: RuntimeException) {
                    Log.w("BootReceiver", "Could not start the dashboard", e)
                }
            }
        }
    }
}
