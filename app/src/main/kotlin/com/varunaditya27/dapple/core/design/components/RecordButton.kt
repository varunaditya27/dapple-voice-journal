package com.varunaditya27.dapple.core.design.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.core.design.Palette

enum class RecordButtonMode { Idle, Recording, Busy }

/** The glyph is white as in the brand board; the state is also carried by its shape and by the label. */
@Composable
fun RecordButton(
    mode: RecordButtonMode,
    label: String,
    onClick: () -> Unit,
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
    Box(modifier.size(size * 1.2f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .scale(pulse * 1.08f)
                .clip(CircleShape)
                .background(Palette.Peach.copy(alpha = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) 0.2f else 0.55f)),
        )
        Box(
            Modifier
                .size(size * 0.84f)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Palette.Poppy, Color(0xFFE2644F))))
                .border(3.dp, Palette.Paper, CircleShape)
                .semantics {
                    contentDescription = label
                    role = Role.Button
                }
                .clickable(enabled = mode != RecordButtonMode.Busy, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            when (mode) {
                RecordButtonMode.Idle -> Icon(Icons.Filled.Mic, null, Modifier.size(size * 0.36f), tint = Color.White)
                RecordButtonMode.Recording -> Icon(Icons.Filled.Stop, null, Modifier.size(size * 0.36f), tint = Color.White)
                RecordButtonMode.Busy -> CircularProgressIndicator(Modifier.size(size * 0.3f), color = Color.White, strokeWidth = 3.dp)
            }
        }
    }
}
