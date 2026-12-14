package com.ivantorbey.ecran.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ivantorbey.ecran.R

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: FontWeight, style: FontStyle = FontStyle.Normal) =
    Font(res, weight, style, variationSettings = FontVariation.Settings(weight, style))

/** Digits: clock, times, temperatures. */
val SpaceGrotesk = FontFamily(
    variable(R.font.space_grotesk, FontWeight.Light),
    variable(R.font.space_grotesk, FontWeight.Normal),
    variable(R.font.space_grotesk, FontWeight.Medium),
    variable(R.font.space_grotesk, FontWeight.SemiBold),
)

/** Text. */
val Inter = FontFamily(
    variable(R.font.inter, FontWeight.Normal),
    variable(R.font.inter, FontWeight.Medium),
    variable(R.font.inter, FontWeight.SemiBold),
    variable(R.font.inter_italic, FontWeight.Light, FontStyle.Italic),
    variable(R.font.inter_italic, FontWeight.Normal, FontStyle.Italic),
)
