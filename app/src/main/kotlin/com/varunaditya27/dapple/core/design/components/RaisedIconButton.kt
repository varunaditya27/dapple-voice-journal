package com.varunaditya27.dapple.core.design.components

import androidx.compose.foundation.layout.fillMaxSize
import com.varunaditya27.dapple.core.design.sheen
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.core.design.Palette

/** A soft cream button with a coral glyph, used for the secondary controls beside the record button. */
@Composable
fun RaisedIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 56.dp,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) MaterialTheme.colorScheme.surface else Palette.CreamControl,
        shadowElevation = 4.dp,
        modifier = modifier.size(size),
    ) {
        Box(Modifier.fillMaxSize().sheen(), contentAlignment = Alignment.Center) {
            Crossfade(icon, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "icon") { shown ->
                Icon(
                    shown,
                    contentDescription,
                    Modifier.size(size * 0.6f),
                    tint = if (enabled) Palette.FlameDeep else Palette.FlameDeep.copy(alpha = 0.38f),
                )
            }
        }
    }
}
