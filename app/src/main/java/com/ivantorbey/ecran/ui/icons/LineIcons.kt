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

    val Cake: ImageVector by lazy {
        icon("cake") {
            moveTo(4f, 21f)
            horizontalLineTo(20f)
            moveTo(5f, 21f)
            verticalLineTo(13f)
            horizontalLineTo(19f)
            verticalLineTo(21f)
            moveTo(5f, 16.5f)
            curveTo(7f, 18f, 9f, 15f, 12f, 16.5f)
            curveTo(15f, 18f, 17f, 15f, 19f, 16.5f)
            moveTo(12f, 13f)
            verticalLineTo(9f)
            moveTo(12f, 4f)
            curveTo(13.2f, 5.4f, 13.2f, 6.8f, 12f, 7f)
            curveTo(10.8f, 6.8f, 10.8f, 5.4f, 12f, 4f)
            close()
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
}
