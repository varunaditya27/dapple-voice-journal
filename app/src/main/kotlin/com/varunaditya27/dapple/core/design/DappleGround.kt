package com.varunaditya27.dapple.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import kotlin.random.Random

/** The colours a memory takes from the hour it was spoken: dawn, day, dusk, night. */
fun hourColors(hour: Int): Pair<Color, Color> = when (hour) {
    in 5..9 -> Palette.Peach to Palette.Butter
    in 10..15 -> Palette.Butter to Palette.Apricot
    in 16..19 -> Palette.Apricot to Palette.Poppy
    else -> Palette.Lilac to Color(0xFFB4A0D8)
}

private class Dapple(val x: Float, val y: Float, val radius: Float, val squash: Float, val angle: Float, val strength: Float)

/**
 * Light through leaves: a warm wash with soft, uneven patches of sun, fixed in place behind every screen.
 * The patches are faint on purpose; nothing is ever drawn on top of text.
 */
@Composable
fun DappleGround(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val patches = remember {
        val random = Random(41)
        List(15) {
            Dapple(
                x = random.nextFloat(), y = random.nextFloat(),
                radius = 50f + random.nextFloat() * 90f, squash = 0.45f + random.nextFloat() * 0.35f,
                angle = random.nextFloat() * 180f, strength = 0.5f + random.nextFloat() * 0.5f,
            )
        }
    }
    val wash = if (dark) listOf(Palette.NightBase, Palette.NightSurface) else listOf(Palette.Vanilla, Color(0xFFFFEBD2))
    val light = if (dark) Color(0xFFFFB35C).copy(alpha = 0.07f) else Palette.Butter.copy(alpha = 0.2f)
    Box(
        modifier
            .background(Brush.verticalGradient(wash))
            .drawBehind {
                val unit = size.minDimension / 400f
                patches.forEach { p ->
                    val centre = Offset(p.x * size.width, p.y * size.height)
                    val r = p.radius * unit * 2f
                    withTransform({
                        translate(centre.x, centre.y)
                        rotate(p.angle, Offset.Zero)
                        scale(1f, p.squash, Offset.Zero)
                    }) {
                        drawCircle(Brush.radialGradient(listOf(light.copy(alpha = light.alpha * p.strength), Color.Transparent), Offset.Zero, r), r, Offset.Zero)
                    }
                }
            },
        content = { CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() } },
    )
}
