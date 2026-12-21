package com.varunaditya27.dapple.core.design.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.core.design.flies

enum class RecordButtonMode { Idle, Recording, Busy }

/** The glyph is white as in the brand board; the state is also carried by its shape and by the label. */
@Composable
fun RecordButton(
    mode: RecordButtonMode,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
) {
    val pulse = if (mode == RecordButtonMode.Recording && !rememberReducedMotion()) {
        val transition = rememberInfiniteTransition(label = "pulse")
        val scale by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "pulse-scale",
        )
        scale
    } else {
        1f
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val idleClock = rememberInfiniteTransition(label = "idle")
    val still = rememberReducedMotion()
    val ripple by idleClock.animateFloat(0f, 1f, infiniteRepeatable(tween(3400, easing = LinearEasing)), label = "ripple")
    val breath by idleClock.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath")
    val idle = mode == RecordButtonMode.Idle && !still
    Box(modifier.size(size * 1.2f), contentAlignment = Alignment.Center) {
        if (idle) {
            for (offset in listOf(0f, 0.5f)) {
                val p = (ripple + offset) % 1f
                Box(
                    Modifier
                        .size(size * 0.93f)
                        .graphicsLayer { scaleX = 1f + 0.42f * p; scaleY = 1f + 0.42f * p; alpha = 0.5f * (1f - p) }
                        .border(2.dp, Palette.Flame, CircleShape),
                )
            }
        }
        if (mode == RecordButtonMode.Recording) {
            Box(
                Modifier
                    .size(size)
                    .scale(pulse * 1.08f)
                    .clip(CircleShape)
                    .background(Color(0xFFFB9B73).copy(alpha = 0.18f))
                    .border(3.dp, Color(0xFFFB9B73).copy(alpha = if (dark) 0.6f else 0.9f), CircleShape),
            )
        }
        Box(
            Modifier
                .flies("record-disc")
                .size(size * 0.93f)
                .graphicsLayer { if (idle) { scaleX = 1f + 0.03f * breath; scaleY = 1f + 0.03f * breath } }
                .shadow(14.dp, CircleShape, ambientColor = Palette.Flame, spotColor = Palette.Flame)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Palette.Flame, Palette.FlameDeep)))
                .border(3.dp, Palette.Paper, CircleShape)
                .semantics {
                    contentDescription = label
                    if (onClick != null) role = Role.Button
                }
                .pressable(enabled = onClick != null && mode != RecordButtonMode.Busy, role = null, onClick = { onClick?.invoke() }),
            contentAlignment = Alignment.Center,
        ) {
            when (mode) {
                RecordButtonMode.Idle -> Icon(Icons.Filled.Mic, null, Modifier.size(size * 0.38f), tint = Color.White)
                RecordButtonMode.Recording -> WaveGlyph(Modifier.size(size * 0.4f))
                RecordButtonMode.Busy -> Icon(Icons.Filled.Mic, null, Modifier.size(size * 0.38f).graphicsLayer { alpha = 0.55f + 0.45f * breath }, tint = Color.White)
            }
        }
    }
}

/** The brand board's recording glyph: seven white bars, tallest in the middle. */
@Composable
private fun WaveGlyph(modifier: Modifier) {
    Canvas(modifier) {
        val heights = floatArrayOf(0.3f, 0.55f, 0.8f, 1f, 0.8f, 0.55f, 0.3f)
        val slot = size.width / heights.size
        val bar = slot * 0.64f
        heights.forEachIndexed { i, h ->
            drawRoundRect(
                Color.White,
                Offset(i * slot + (slot - bar) / 2, size.height * (1 - h) / 2),
                Size(bar, size.height * h),
                CornerRadius(bar / 2),
            )
        }
    }
}
