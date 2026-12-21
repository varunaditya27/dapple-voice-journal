package com.varunaditya27.dapple.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Bars are real microphone levels, oldest on the left. Square root lifts quiet speech into view. */
@Composable
fun Waveform(levels: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        if (levels.isEmpty()) return@Canvas
        val slot = size.width / levels.size
        val bar = slot * 0.5f
        val minHeight = 6.dp.toPx()
        levels.forEachIndexed { i, level ->
            val h = max(minHeight, sqrt(level.coerceIn(0f, 1f)) * size.height)
            drawRoundRect(
                color = color.copy(alpha = 0.4f + 0.6f * sin(PI.toFloat() * (i + 0.5f) / levels.size)),
                topLeft = Offset(i * slot + (slot - bar) / 2, (size.height - h) / 2),
                size = Size(bar, h),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}
