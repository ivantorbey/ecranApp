package com.ivantorbey.ecran.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/** Accent colour, configurable in the settings later on. */
val LocalAccent = staticCompositionLocalOf { EcranColors.DefaultAccent }

@Composable
fun EcranTheme(
    accent: Color = EcranColors.DefaultAccent,
    content: @Composable () -> Unit,
) {
    val colors = darkColorScheme(
        primary = accent,
        background = EcranColors.Background,
        surface = EcranColors.Surface,
        onBackground = EcranColors.TextPrimary,
        onSurface = EcranColors.TextPrimary,
    )
    val base = Typography()
    val typography = Typography(
        bodyLarge = base.bodyLarge.copy(fontFamily = Inter),
        bodyMedium = base.bodyMedium.copy(fontFamily = Inter),
        labelSmall = base.labelSmall.copy(fontFamily = Inter),
    )
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

/** Default text style for the dashboard. */
val BaseText = TextStyle(fontFamily = Inter, color = EcranColors.TextPrimary)
