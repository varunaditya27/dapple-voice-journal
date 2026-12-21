package com.varunaditya27.dapple.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.domain.model.ThemeMode

// In light mode the accent is the darker CoralInk: plain Coral is only 2.2:1 on Vanilla, too weak for text buttons.
// The record button, waveform and play button use Palette.Coral directly.
private val LightColors = lightColorScheme(
    primary = Palette.CoralInk,
    onPrimary = Palette.Paper,
    primaryContainer = Palette.Peach,
    onPrimaryContainer = Palette.Cocoa,
    secondary = Palette.Butter,
    onSecondary = Palette.Cocoa,
    secondaryContainer = Palette.Butter,
    onSecondaryContainer = Palette.Cocoa,
    tertiary = Palette.Sage,
    onTertiary = Palette.Cocoa,
    tertiaryContainer = Palette.Sage,
    onTertiaryContainer = Palette.Cocoa,
    background = Palette.Vanilla,
    onBackground = Palette.Cocoa,
    surface = Palette.Paper,
    onSurface = Palette.Cocoa,
    surfaceVariant = Palette.Vanilla,
    onSurfaceVariant = Palette.CocoaSoft,
    surfaceContainerLowest = Palette.Paper,
    surfaceContainerLow = Palette.Paper,
    surfaceContainer = Palette.Paper,
    surfaceContainerHigh = Color(0xFFFFEADB),
    surfaceContainerHighest = Color(0xFFFFE2D1),
    outline = Palette.CocoaSoft,
    outlineVariant = Palette.Hairline,
    error = Palette.CoralInk,
    onError = Palette.Paper,
    errorContainer = Palette.Peach,
    onErrorContainer = Palette.Cocoa,
    inverseSurface = Palette.Cocoa,
    inverseOnSurface = Palette.Paper,
    inversePrimary = Palette.Peach,
)

private val DarkColors = darkColorScheme(
    primary = Palette.Coral,
    onPrimary = Palette.NightBase,
    primaryContainer = Palette.NightRaised,
    onPrimaryContainer = Palette.Peach,
    secondary = Palette.Butter,
    onSecondary = Palette.NightBase,
    secondaryContainer = Palette.NightRaised,
    onSecondaryContainer = Palette.Butter,
    tertiary = Palette.Sage,
    onTertiary = Palette.NightBase,
    background = Palette.NightBase,
    onBackground = Palette.NightText,
    surface = Palette.NightSurface,
    onSurface = Palette.NightText,
    surfaceVariant = Palette.NightRaised,
    onSurfaceVariant = Palette.NightTextSoft,
    surfaceContainerLowest = Palette.NightBase,
    surfaceContainerLow = Palette.NightSurface,
    surfaceContainer = Palette.NightSurface,
    surfaceContainerHigh = Palette.NightRaised,
    surfaceContainerHighest = Palette.NightRaised,
    outline = Palette.NightTextSoft,
    outlineVariant = Palette.NightHairline,
    error = Palette.Coral,
    onError = Palette.NightBase,
    inverseSurface = Palette.NightText,
    inverseOnSurface = Palette.NightBase,
    inversePrimary = Palette.CoralInk,
)

private val DappleShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(36.dp),
)

@Composable
fun DappleTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = DappleTypography,
        shapes = DappleShapes,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
