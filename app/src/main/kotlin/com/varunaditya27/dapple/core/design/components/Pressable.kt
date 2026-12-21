package com.varunaditya27.dapple.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Pressing sinks and springs back past the rest size, so a tap feels like pushing something soft. */
@Composable
fun Modifier.squish(source: InteractionSource, down: Float = 0.88f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) down else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "squish")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun Modifier.pressable(enabled: Boolean = true, role: Role? = Role.Button, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return this
        .squish(source)
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

/** Things arrive one after another: they rise, grow and settle with a little overshoot. */
@Composable
fun Modifier.appear(index: Int = 0): Modifier {
    val still = rememberReducedMotion()
    val progress = remember { Animatable(if (still) 1f else 0.3f) }
    LaunchedEffect(Unit) {
        if (!still) {
            delay(minOf(index, 7) * 35L)
            progress.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 260f))
        }
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 28.dp.toPx()
        val s = 0.94f + 0.06f * p
        scaleX = s
        scaleY = s
    }
}

/** An icon button that squishes when pressed. */
@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    androidx.compose.material3.IconButton(onClick, modifier.squish(source), enabled, interactionSource = source, content = content)
}

/** A text button that squishes when pressed. */
@Composable
fun TextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    androidx.compose.material3.TextButton(onClick, modifier.squish(source, 0.92f), enabled, interactionSource = source, content = content)
}
