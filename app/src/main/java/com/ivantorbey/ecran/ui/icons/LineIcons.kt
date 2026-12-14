package com.ivantorbey.ecran.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Thin-stroke icons on a 24×24 grid. Tint them with Icon(tint = …). */
object LineIcons {

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        ).build()

    val Umbrella: ImageVector by lazy {
        icon("umbrella") {
            // Canopy
            moveTo(3f, 12f)
            arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 21f, y1 = 12f)
            close()
            // Handle
            moveTo(12f, 12f)
            verticalLineTo(18.5f)
            arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8f, y1 = 18.5f)
            moveTo(12f, 3f)
            verticalLineTo(2f)
        }
    }

    val Train: ImageVector by lazy {
        icon("train") {
            moveTo(8f, 3f)
            horizontalLineTo(16f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19f, y1 = 6f)
            verticalLineTo(14f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 16f, y1 = 17f)
            horizontalLineTo(8f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 5f, y1 = 14f)
            verticalLineTo(6f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8f, y1 = 3f)
            close()
            moveTo(5f, 10f)
            horizontalLineTo(19f)
            moveTo(8.5f, 13.5f)
            lineTo(8.6f, 13.5f)
            moveTo(15.5f, 13.5f)
            lineTo(15.4f, 13.5f)
            moveTo(9f, 17f)
            lineTo(7f, 21f)
            moveTo(15f, 17f)
            lineTo(17f, 21f)
        }
    }

    val Wave: ImageVector by lazy {
        icon("wave") {
            moveTo(2f, 9f)
            curveTo(4.5f, 6.5f, 7f, 6.5f, 9.5f, 9f)
            curveTo(12f, 11.5f, 14.5f, 11.5f, 17f, 9f)
            curveTo(18.7f, 7.3f, 20.3f, 6.9f, 22f, 7.8f)
            moveTo(2f, 15f)
            curveTo(4.5f, 12.5f, 7f, 12.5f, 9.5f, 15f)
            curveTo(12f, 17.5f, 14.5f, 17.5f, 17f, 15f)
            curveTo(18.7f, 13.3f, 20.3f, 12.9f, 22f, 13.8f)
        }
    }

    val Calendar: ImageVector by lazy {
        icon("calendar") {
            moveTo(5f, 5f)
            horizontalLineTo(19f)
            verticalLineTo(20f)
            horizontalLineTo(5f)
            close()
            moveTo(5f, 9.5f)
            horizontalLineTo(19f)
            moveTo(9f, 3f)
            verticalLineTo(6.5f)
            moveTo(15f, 3f)
            verticalLineTo(6.5f)
        }
    }

    val CloudOff: ImageVector by lazy {
        icon("cloud_off") {
            moveTo(7f, 18f)
            horizontalLineTo(17.5f)
            moveTo(20.5f, 15.5f)
            arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 17f, y1 = 10f)
            arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 9.2f, y1 = 7f)
            moveTo(6.3f, 10.1f)
            arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 7f, y1 = 18f)
            moveTo(3f, 3f)
            lineTo(21f, 21f)
        }
    }

    // ------------------------------------------------------------ Weather

    private fun PathBuilder.cloud(dx: Float = 0f, dy: Float = 0f) {
        // Flat-bottomed cloud, ~4..20 x 8..18
        moveTo(7f + dx, 18f + dy)
        horizontalLineTo(17f + dx)
        arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 17f + dx, y1 = 11f + dy)
        arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 7.6f + dx, y1 = 9.6f + dy)
        arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 7f + dx, y1 = 18f + dy)
        close()
    }

    val Sun: ImageVector by lazy {
        icon("sun") {
            moveTo(12f, 8f)
            arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 11.99f, y1 = 8f)
            close()
            // Rays
            moveTo(12f, 2.5f); verticalLineTo(4.5f)
            moveTo(12f, 19.5f); verticalLineTo(21.5f)
            moveTo(2.5f, 12f); horizontalLineTo(4.5f)
            moveTo(19.5f, 12f); horizontalLineTo(21.5f)
            moveTo(5.3f, 5.3f); lineTo(6.7f, 6.7f)
            moveTo(17.3f, 17.3f); lineTo(18.7f, 18.7f)
            moveTo(5.3f, 18.7f); lineTo(6.7f, 17.3f)
            moveTo(17.3f, 6.7f); lineTo(18.7f, 5.3f)
        }
    }

    val Moon: ImageVector by lazy {
        icon("moon") {
            moveTo(20f, 14.5f)
            arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 9.5f, y1 = 4f)
            arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 20f, y1 = 14.5f)
            close()
        }
    }

    val CloudSun: ImageVector by lazy {
        icon("cloud_sun") {
            // Sun peeking behind the cloud (top-left)
            moveTo(5.2f, 9.2f)
            arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 11.6f, y1 = 7.2f)
            moveTo(8.5f, 1.8f); verticalLineTo(3.2f)
            moveTo(2.6f, 7.5f); horizontalLineTo(4f)
            moveTo(4.4f, 3.4f); lineTo(5.4f, 4.4f)
            moveTo(12.6f, 3.4f); lineTo(11.6f, 4.4f)
            cloud(dx = 1f, dy = 2f)
        }
    }

    val Cloud: ImageVector by lazy { icon("cloud") { cloud(dy = 1f) } }

    val CloudRain: ImageVector by lazy {
        icon("cloud_rain") {
            cloud(dy = -3f)
            moveTo(8f, 18f); lineTo(7f, 21f)
            moveTo(12f, 18f); lineTo(11f, 21f)
            moveTo(16f, 18f); lineTo(15f, 21f)
        }
    }

    val CloudSnow: ImageVector by lazy {
        icon("cloud_snow") {
            cloud(dy = -3f)
            moveTo(8f, 19f); lineTo(8.1f, 19f)
            moveTo(12f, 21f); lineTo(12.1f, 21f)
            moveTo(16f, 19f); lineTo(16.1f, 19f)
        }
    }

    val CloudStorm: ImageVector by lazy {
        icon("cloud_storm") {
            cloud(dy = -3f)
            moveTo(12.5f, 16f)
            lineTo(10.5f, 19f)
            horizontalLineTo(13.5f)
            lineTo(11.5f, 22f)
        }
    }

    val Fog: ImageVector by lazy {
        icon("fog") {
            moveTo(4f, 8f); horizontalLineTo(20f)
            moveTo(6f, 12f); horizontalLineTo(18f)
            moveTo(4f, 16f); horizontalLineTo(20f)
        }
    }

    // ------------------------------------------------------------ UI

    val Close: ImageVector by lazy {
        icon("close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    /** A single birthday candle with its flame. */
    val Candle: ImageVector by lazy {
        icon("candle") {
            // Candle body
            moveTo(9.5f, 11f)
            horizontalLineTo(14.5f)
            verticalLineTo(21f)
            horizontalLineTo(9.5f)
            close()
            // Stripes
            moveTo(9.5f, 14.5f); lineTo(14.5f, 13f)
            moveTo(9.5f, 18f); lineTo(14.5f, 16.5f)
            // Wick
            moveTo(12f, 11f); verticalLineTo(9f)
            // Flame
            moveTo(12f, 2.5f)
            curveTo(14f, 4.8f, 14f, 7.2f, 12f, 7.5f)
            curveTo(10f, 7.2f, 10f, 4.8f, 12f, 2.5f)
            close()
        }
    }
}
