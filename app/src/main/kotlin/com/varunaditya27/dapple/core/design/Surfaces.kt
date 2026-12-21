package com.varunaditya27.dapple.core.design

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.getValue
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.dp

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

/** A choice chip: the chosen one glows butter to apricot, the others are paper with a lit top edge. */
@Composable
fun DappleChip(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null, label: @Composable () -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    val ink = if (selected) Palette.Cocoa else MaterialTheme.colorScheme.onSurfaceVariant
    val fill = if (selected) Modifier.background(Brush.verticalGradient(listOf(Palette.Butter, Palette.Apricot.copy(alpha = 0.8f)))) else Modifier.sheen()
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = shape,
        color = if (selected) Color.Transparent else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant),
    ) {
        androidx.compose.foundation.layout.Row(
            fill.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
                leading?.invoke()
                androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.labelLarge, label)
            }
        }
    }
}

/** An on/off switch with a lit track and a thumb that slides. */
@Composable
fun DappleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.primary
    val lit = remember(ink) { androidx.compose.ui.graphics.lerp(ink, Color.White, 0.18f) }
    val offset by androidx.compose.animation.core.animateDpAsState(if (checked) 22.dp else 0.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "thumb")
    val track = if (checked) Modifier.background(Brush.verticalGradient(listOf(lit, ink))) else Modifier.background(MaterialTheme.colorScheme.surfaceVariant).sheen()
    androidx.compose.foundation.layout.Box(
        modifier
            .minimumInteractiveComponentSize()
            .toggleable(checked, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onCheckedChange)
            .size(52.dp, 32.dp)
            .clip(CircleShape)
            .then(track)
            .border(2.dp, if (checked) Color.Transparent else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = androidx.compose.ui.Alignment.CenterStart,
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .padding(start = 4.dp)
                .offset(x = offset)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFFFEADB))), CircleShape),
        )
    }
}
