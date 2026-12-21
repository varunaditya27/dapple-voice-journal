package com.varunaditya27.dapple.core.design.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.varunaditya27.dapple.core.design.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val RAYS = 12

/**
 * A sun that is never still: the corona breathes, twelve rays stretch out of step and turn slowly,
 * the core boils, and three sparks circle it. At night it becomes a moon with twinkling stars.
 * [flare] is a 0 to 1 burst for when it is touched.
 */
@Composable
fun LivingSun(night: Boolean, onLight: Boolean, flare: Float, modifier: Modifier = Modifier) {
    val still = rememberReducedMotion()
    val clock = rememberInfiniteTransition(label = "sun")
    val spin by clock.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "spin")
    val slow by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(3_600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "slow")
    val quick by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(2_300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "quick")
    val orbit by clock.animateFloat(0f, 360f, infiniteRepeatable(tween(7_000, easing = LinearEasing)), label = "orbit")
    val a = if (still) 0.5f else slow
    val b = if (still) 0.5f else quick
    Canvas(modifier) {
        val c = center
        val d = density
        if (night) moon(c, d, a, b, flare, onLight) else sun(c, d, if (still) 0f else spin, if (still) 0f else orbit, a, b, flare)
    }
}

private fun DrawScope.sun(c: Offset, d: Float, spin: Float, orbit: Float, a: Float, b: Float, flare: Float) {
    val corona = (34f + 4f * a + 20f * flare) * d
    drawCircle(Brush.radialGradient(listOf(Palette.Butter.copy(alpha = 0.65f + 0.3f * flare), Palette.Apricot.copy(alpha = 0.18f), Color.Transparent), c, corona), corona, c)
    rotate(spin, c) {
        for (i in 0 until RAYS) {
            val angle = i * 360f / RAYS
            val reach = (if (i % 2 == 0) 9f + 7f * a else 9f + 7f * b) + 14f * flare
            ray(c, angle, 14f * d, (14f + reach) * d, if (i % 2 == 0) 3.2f * d else 2.2f * d)
        }
    }
    val core = (11f + 0.7f * b + 3f * flare) * d
    drawCircle(
        Brush.radialGradient(0f to Color.White, 0.45f to Palette.Butter, 1f to Palette.Apricot, center = c - Offset(core * 0.22f, core * 0.22f), radius = core * 1.35f),
        core,
        c,
    )
    for (i in 0 until 3) {
        val rad = Math.toRadians((orbit + i * 120f).toDouble())
        val r = (23f + 3f * i) * d
        val p = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat())
        drawCircle(Color.White.copy(alpha = 0.55f + 0.4f * (if (i == 1) a else b)), (1.3f + 0.4f * i) * d, p)
    }
}

private fun DrawScope.ray(c: Offset, angleDeg: Float, from: Float, to: Float, halfWidth: Float) {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    val nx = -dy
    val ny = dx
    val path = Path().apply {
        moveTo(c.x + dx * from + nx * halfWidth, c.y + dy * from + ny * halfWidth)
        lineTo(c.x + dx * to, c.y + dy * to)
        lineTo(c.x + dx * from - nx * halfWidth, c.y + dy * from - ny * halfWidth)
        close()
    }
    drawPath(path, Brush.linearGradient(listOf(Palette.Butter.copy(alpha = 0.95f), Palette.Apricot.copy(alpha = 0f)), Offset(c.x + dx * from, c.y + dy * from), Offset(c.x + dx * to, c.y + dy * to)))
}

private val Moon = Color(0xFFF6F1FF)
private val MoonShade = Color(0xFF8D7BB8)
private val MoonNight = Color(0xFF574A7A)

/** How far through its month the moon is: 0 is new, 0.5 is full. Counted from the new moon of 6 Jan 2000. */
private fun moonPhase(): Float {
    val days = (System.currentTimeMillis() / 1000.0 - 947_182_440.0) / 86_400.0
    val month = 29.530588853
    return (((days % month) + month) % month / month).toFloat()
}

private val phaseNow by lazy { moonPhase() }

private data class Patch(val x: Float, val y: Float, val r: Float, val depth: Float)

private val maria = listOf(Patch(-0.28f, -0.32f, 0.36f, 0.34f), Patch(0.22f, -0.12f, 0.32f, 0.3f), Patch(-0.02f, 0.34f, 0.3f, 0.26f), Patch(0.5f, 0.22f, 0.18f, 0.24f), Patch(-0.5f, 0.12f, 0.17f, 0.22f))
private val craters = listOf(Patch(-0.55f, -0.45f, 0.1f, 0f), Patch(0.38f, -0.5f, 0.08f, 0f), Patch(0.1f, 0.05f, 0.12f, 0f), Patch(-0.3f, 0.58f, 0.09f, 0f), Patch(0.6f, 0.45f, 0.07f, 0f), Patch(-0.62f, 0.2f, 0.06f, 0f))

private fun DrawScope.moon(c: Offset, d: Float, a: Float, b: Float, flare: Float, onLight: Boolean) {
    val starColor = if (onLight) MoonShade else Color.White
    val r = (15f + 2f * flare) * d
    val phase = phaseNow
    val lit = (1f - cos(2f * PI.toFloat() * phase)) / 2f
    val halo = (30f + 3f * a + 14f * flare) * d
    drawCircle(Brush.radialGradient(listOf(Palette.Lilac.copy(alpha = (if (onLight) 0.55f else 0.4f) * (0.35f + 0.65f * lit)), Color.Transparent), c, halo), halo, c)
    // the unlit side, faintly there, like earthshine
    drawCircle(Brush.radialGradient(listOf(MoonNight.copy(alpha = 0.55f), MoonNight.copy(alpha = 0.85f)), c, r), r, c)
    val c2 = cos(2f * PI.toFloat() * phase)
    val rx = abs(c2) * r
    val shape = Path().apply {
        moveTo(0f, -r)
        arcTo(androidx.compose.ui.geometry.Rect(-r, -r, r, r), -90f, 180f, false)
        arcTo(androidx.compose.ui.geometry.Rect(-rx, -r, rx, r), 90f, if (c2 > 0f) -180f else 180f, false)
        close()
    }
    withTransform({
        translate(c.x, c.y)
        if (phase > 0.5f) scale(-1f, 1f, Offset.Zero)
    }) {
        clipPath(shape) {
            drawCircle(Brush.radialGradient(0f to Moon, 0.55f to Palette.Lilac, 1f to MoonShade, center = Offset(-r * 0.2f, -r * 0.2f), radius = r * 1.5f), r, Offset.Zero)
            val drift = (a - 0.5f) * 0.012f
            maria.forEach {
                val o = Offset((it.x + drift) * r, it.y * r)
                drawCircle(Brush.radialGradient(listOf(MoonShade.copy(alpha = it.depth), Color.Transparent), o, it.r * r), it.r * r, o)
            }
            craters.forEach {
                val o = Offset(it.x * r, it.y * r)
                val cr = it.r * r
                drawCircle(MoonShade.copy(alpha = 0.3f), cr, o)
                drawCircle(Color.White.copy(alpha = 0.75f), cr * 0.9f, o + Offset(cr * 0.28f, cr * 0.28f), style = androidx.compose.ui.graphics.drawscope.Stroke(cr * 0.28f))
                drawCircle(MoonShade.copy(alpha = 0.5f), cr * 0.9f, o - Offset(cr * 0.2f, cr * 0.2f), style = androidx.compose.ui.graphics.drawscope.Stroke(cr * 0.2f))
            }
            drawCircle(Brush.radialGradient(0.7f to Color.Transparent, 1f to MoonNight.copy(alpha = 0.55f), center = Offset.Zero, radius = r), r, Offset.Zero)
        }
    }
    val stars = listOf(Offset(-26f, -14f) to a, Offset(24f, -18f) to b, Offset(-18f, 20f) to b, Offset(28f, 14f) to a)
    stars.forEachIndexed { i, (at, phase) ->
        val p = c + Offset(at.x * d, at.y * d)
        val s = (1.2f + 0.9f * phase + 1.5f * flare) * d
        drawCircle(starColor.copy(alpha = 0.5f + 0.5f * phase), s, p)
        if (i % 2 == 0) {
            drawLine(starColor.copy(alpha = 0.5f * phase), p - Offset(s * 2.4f, 0f), p + Offset(s * 2.4f, 0f), d * 0.8f)
            drawLine(starColor.copy(alpha = 0.5f * phase), p - Offset(0f, s * 2.4f), p + Offset(0f, s * 2.4f), d * 0.8f)
        }
    }
}
