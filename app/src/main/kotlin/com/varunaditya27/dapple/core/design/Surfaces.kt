package com.varunaditya27.dapple.core.design

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.luminance

/** Light catches the top edge and the lower edge warms up, so a card reads as paper with depth, not a flat fill. */
@Composable
fun Modifier.sheen(): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val brush = remember(dark) {
        if (dark) {
            Brush.verticalGradient(0f to Color.White.copy(alpha = 0.06f), 0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.16f))
        } else {
            Brush.verticalGradient(0f to Color.White.copy(alpha = 0.7f), 0.55f to Color.Transparent, 1f to Palette.Peach.copy(alpha = 0.24f))
        }
    }
    return background(brush)
}

/** A second, warm glow from the lower corner, so the ground is lit from two places instead of one flat wash. */
fun Modifier.cornerGlow(dark: Boolean): Modifier = drawBehind {
    val glow = if (dark) Palette.Poppy.copy(alpha = 0.07f) else Palette.Peach.copy(alpha = 0.4f)
    drawRect(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(size.width, size.height * 0.88f), radius = size.width * 1.1f))
}

private val noiseShader: Shader by lazy {
    val side = 128
    val random = java.util.Random(7)
    val pixels = IntArray(side * side) { val v = random.nextInt(256); (0xFF shl 24) or (v shl 16) or (v shl 8) or v }
    val bitmap = Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
    BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
}

/** Fine grain breaks up gradient banding and gives the ground a printed-paper feel. */
fun Modifier.grain(dark: Boolean): Modifier = drawBehind {
    drawRect(ShaderBrush(noiseShader), alpha = if (dark) 0.05f else 0.09f, blendMode = if (dark) BlendMode.Overlay else BlendMode.Softlight)
}

/** A button with a lit top edge, matching the rest of the surfaces. */
@Composable
fun DappleButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val ink = MaterialTheme.colorScheme.primary
    val lit = remember(ink) { androidx.compose.ui.graphics.lerp(ink, Color.White, 0.14f) }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = if (enabled) modifier.background(Brush.verticalGradient(listOf(lit, ink)), CircleShape) else modifier,
        colors = ButtonDefaults.buttonColors(containerColor = if (enabled) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        content = content,
    )
}
