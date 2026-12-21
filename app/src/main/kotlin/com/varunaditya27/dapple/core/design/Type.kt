package com.varunaditya27.dapple.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.varunaditya27.dapple.R

private fun variable(resId: Int, weight: Int, style: FontStyle = FontStyle.Normal) = Font(
    resId = resId,
    weight = FontWeight(weight),
    style = style,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Lora = FontFamily(
    variable(R.font.lora, 500),
    variable(R.font.lora, 600),
    variable(R.font.lora, 700),
    variable(R.font.lora_italic, 400, FontStyle.Italic),
    variable(R.font.lora_italic, 500, FontStyle.Italic),
)

val Nunito = FontFamily(
    variable(R.font.nunito, 400),
    variable(R.font.nunito, 500),
    variable(R.font.nunito, 600),
    variable(R.font.nunito, 700),
)

val PlexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
)

val DappleTypography = Typography(
    displayLarge = TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp),
    headlineLarge = TextStyle(fontFamily = Lora, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = Lora, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Lora, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Lora, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
)

object DappleText {
    val Timer = TextStyle(
        fontFamily = PlexMono, fontWeight = FontWeight.Medium, fontSize = 56.sp, lineHeight = 64.sp,
        fontFeatureSettings = "tnum",
    )
    val Meta = TextStyle(
        fontFamily = PlexMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    )
    val Greeting = TextStyle(
        fontFamily = Lora, fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic, fontSize = 34.sp, lineHeight = 40.sp,
    )
    val Transcript = TextStyle(
        fontFamily = Lora, fontWeight = FontWeight.Normal, fontSize = 19.sp, lineHeight = 31.sp,
    )
    val Tagline = TextStyle(
        fontFamily = Lora, fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic, fontSize = 18.sp, lineHeight = 26.sp,
    )
}
