package com.varunaditya27.dapple.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.time.LocalTime

/** The colours a memory takes from the hour it was spoken: dawn, day, dusk, night. */
fun hourColors(hour: Int): Pair<Color, Color> = when (hour) {
    in 5..9 -> Palette.Peach to Palette.Butter
    in 10..15 -> Palette.Butter to Palette.Apricot
    in 16..19 -> Palette.Apricot to Palette.Poppy
    else -> Palette.Lilac to Color(0xFFB4A0D8)
}

/**
 * The top of every screen is tinted like the sky at the hour you open the app, and fades to plain paper.
 * Opening the app at 7 am and at 9 pm should feel slightly different.
 */
@Composable
fun DappleGround(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val base = MaterialTheme.colorScheme.background
    val sky = remember { hourColors(LocalTime.now().hour).first }
    val tint = sky.copy(alpha = if (dark) 0.16f else 0.5f)
    Box(
        modifier.background(base).cornerGlow(dark).background(Brush.verticalGradient(0f to tint, 0.45f to Color.Transparent)).grain(dark),
        content = { CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() } },
    )
}
