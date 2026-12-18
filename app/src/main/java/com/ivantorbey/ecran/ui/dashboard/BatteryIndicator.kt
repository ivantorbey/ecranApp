package com.ivantorbey.ecran.ui.dashboard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ivantorbey.ecran.domain.BatteryState
import com.ivantorbey.ecran.domain.FrenchFormat
import com.ivantorbey.ecran.ui.theme.BaseText
import com.ivantorbey.ecran.ui.theme.EcranColors

/** Phone battery, kept up to date by Android's sticky ACTION_BATTERY_CHANGED broadcast. */
@Composable
fun rememberBatteryState(): BatteryState? {
    val context = LocalContext.current
    var state by remember { mutableStateOf<BatteryState?>(null) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                state = intent.toBatteryState()
            }
        }
        // Sticky broadcast: the current value comes back right away.
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        sticky?.toBatteryState()?.let { state = it }
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

private fun Intent.toBatteryState(): BatteryState? = BatteryState.fromBroadcast(
    level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
    scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1),
    plugged = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0),
)

/** Light footer indicator: a thin battery outline and the percentage, green when charging, red when low. */
@Composable
fun BatteryIndicator(battery: BatteryState, modifier: Modifier = Modifier) {
    val fill = when {
        battery.isLow -> EcranColors.Cancelled
        battery.charging -> EcranColors.OnTime
        else -> EcranColors.TextMuted
    }
    val textColor = if (battery.isLow) EcranColors.Cancelled else EcranColors.TextMuted
    Row(modifier.alpha(0.8f), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 22.dp, height = 11.dp)) {
            val stroke = 1.2.dp.toPx()
            val tip = 2.dp.toPx()
            val body = Size(size.width - tip - stroke, size.height - stroke)
            val origin = Offset(stroke / 2, stroke / 2)
            drawRoundRect(
                color = EcranColors.TextMuted,
                topLeft = origin,
                size = body,
                cornerRadius = CornerRadius(2.dp.toPx()),
                style = Stroke(stroke),
            )
            // Terminal.
            drawRoundRect(
                color = EcranColors.TextMuted,
                topLeft = Offset(origin.x + body.width + stroke / 2, size.height * 0.3f),
                size = Size(tip, size.height * 0.4f),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
            // Charge level.
            val inset = stroke + 1.dp.toPx()
            val inner = Size(body.width - 2 * inset + stroke, body.height - 2 * inset + stroke)
            drawRoundRect(
                color = fill,
                topLeft = Offset(inset, inset),
                size = inner.copy(width = inner.width * battery.percent / 100f),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(FrenchFormat.percent(battery.percent), style = BaseText.copy(fontSize = 13.sp, color = textColor))
    }
}
