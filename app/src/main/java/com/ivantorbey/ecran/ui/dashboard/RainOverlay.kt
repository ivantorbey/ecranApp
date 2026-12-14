package com.ivantorbey.ecran.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

private class Drop(
    val x: Float,      // 0..1 of width
    val phase: Float,  // 0..1 starting offset
    val speed: Float,  // screen heights per second
    val length: Float, // dp
)

/**
 * Fine, discreet raindrops drawn behind the content.
 * Cheap on CPU: a few dozen lines, about 25 frames per second, and only the draw
 * phase runs on each frame (no recomposition).
 */
@Composable
fun RainOverlay(
    color: Color,
    modifier: Modifier = Modifier,
    dropCount: Int = 46,
    alpha: Float = 0.4f,
) {
    val drops = remember(dropCount) {
        val random = Random(7)
        List(dropCount) {
            Drop(
                x = random.nextFloat(),
                phase = random.nextFloat(),
                speed = 0.35f + random.nextFloat() * 0.25f,
                length = 10f + random.nextFloat() * 14f,
            )
        }
    }
    var timeMillis by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = System.nanoTime()
        while (true) {
            timeMillis = (System.nanoTime() - start) / 1_000_000
            delay(40)
        }
    }

    Canvas(modifier) {
        val seconds = timeMillis / 1000f
        val slant = 3.dp.toPx()
        val stroke = 1.dp.toPx()
        val dropColor = color.copy(alpha = alpha)
        for (drop in drops) {
            val progress = (drop.phase + seconds * drop.speed) % 1f
            val len = drop.length.dp.toPx()
            val y = progress * (size.height + len) - len
            val x = drop.x * size.width
            drawLine(
                color = dropColor,
                start = Offset(x, y),
                end = Offset(x - slant, y + len),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}
